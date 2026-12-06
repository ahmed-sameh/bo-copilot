package com.bo.copilot.service;

import com.bo.copilot.client.KnowledgeClient;
import com.bo.copilot.config.CopilotProperties;
import com.bo.copilot.dto.AskRequest;
import com.bo.copilot.dto.Citation;
import com.bo.copilot.dto.CopilotResponse;
import com.bo.copilot.dto.RequestDraft;
import com.bo.copilot.dto.SearchHit;
import com.bo.copilot.entity.CopilotRun;
import com.bo.copilot.llm.LlmClient;
import com.bo.copilot.llm.LlmReply;
import com.bo.copilot.llm.Prompts;
import com.bo.copilot.repository.CopilotRunRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.TreeSet;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * The copilot (RAG = Retrieval Augmented Generation) in 4 steps:
 *
 *   1. RETRIEVE  ask knowledge-service for the passages closest to the question
 *   2. CHECK     nothing close enough found -> refuse, do not ask the model
 *   3. GENERATE  put the passages + question in a prompt and ask the model
 *   4. CITE      keep only the [n] marks that point to a real passage and build the citations
 *
 * /assist does the same and can also prepare a service-request draft (RequestDraftService).
 * Every call is saved as one CopilotRun row (history + tokens + cost).
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class CopilotService {

    //This is a regex, a search pattern for text. It means find "[, then one or more digits, then ]"
    private static final Pattern CITATION_MARK = Pattern.compile("\\[(\\d+)]");

    private final KnowledgeClient knowledgeClient;
    private final LlmClient llm;
    private final RequestDraftService draftService;
    private final CopilotRunRepository runRepository;
    private final CopilotProperties properties;

    /** POST /api/copilot/ask : question -> cited answer. */
    public CopilotResponse ask(AskRequest request, String username) {
        CopilotRun run = startRun("ASK", request.question(), username);
        CopilotResponse response = answer(request.question(), run);
        return finishRun(run, response);
    }

    /** POST /api/copilot/assist : like ask, and builds a request draft when prepareRequest is true. */
    public CopilotResponse assist(AskRequest request, String username, String bearerToken) {
        CopilotRun run = startRun("ASSIST", request.question(), username);
        CopilotResponse response = answer(request.question(), run);

        if (request.prepareRequest()) {
            RequestDraft draft = draftService.prepare(request.question(), request.history(), bearerToken, run);
            if (response.refused() && draft != null) {
                // the employee asked for a request, not for a policy answer: show the draft instead of refusing
                response = new CopilotResponse(run.getRunId(), "ASSIST", false, RequestDraftService.message(draft),
                        null, List.of(), null, draft);
            } else {
                response = new CopilotResponse(run.getRunId(), "ASSIST", response.refused(), response.answer(),
                        response.refusalReason(), response.citations(), null, draft);
            }
        }
        return finishRun(run, response);
    }

    /** Steps 1 to 4. */
    CopilotResponse answer(String question, CopilotRun run) {
        // 1. RETRIEVE
        KnowledgeClient.SearchResult result;
        try {
            result = knowledgeClient.search(new KnowledgeClient.SearchQuery(question, properties.topK()));
            run.setSteps("retrieval");
        } catch (Exception e) {
            log.warn("knowledge-service failed: {}", e.getMessage());
            return refuse(run, "The knowledge base is not available right now, please try again later");
        }

        // 2. CHECK
        List<SearchHit> hits = result.hits();
        if (hits == null || hits.isEmpty() || result.bestSemanticScore() < properties.minSimilarity()) {
            return refuse(run, "No document passage is close enough to the question");
        }

        // 3. GENERATE
        String userPrompt = formatSources(hits) + "\nQUESTION: " + question;
        LlmReply reply;
        try {
            reply = llm.chat(Prompts.GROUNDED_ANSWER, userPrompt);
            run.addUsage(reply);
            run.setSteps("retrieval > answer");
        } catch (Exception e) {
            log.warn("LLM call failed: {}", e.getMessage());
            return refuse(run, "The AI model is not available right now, please try again");
        }
        if (reply.text().contains(Prompts.REFUSAL_TOKEN)) {
            return refuse(run, "The documents do not contain enough information to answer");
        }

        // 4. CITE
        List<Citation> citations = buildCitations(reply.text(), hits);
        if (citations.isEmpty()) {
            // an answer that cites nothing is not trusted
            return refuse(run, "The model's answer was not supported by any cited document");
        }
        return new CopilotResponse(run.getRunId(), run.getMode(), false, reply.text(), null, citations, null, null);
    }

    /** Turns the passages into a numbered SOURCES block for the prompt. */
    static String formatSources(List<SearchHit> hits) {
        StringBuilder sb = new StringBuilder("SOURCES:\n");
        for (int i = 0; i < hits.size(); i++) {
            SearchHit h = hits.get(i);
            String where = h.pageNumber() != null ? "page " + h.pageNumber() : "section: " + h.section();
            // a document must not be able to close our <source> tag (prompt injection)
            String content = h.content().replace("<source", "(source").replace("</source>", "(/source)");
            sb.append("<source id=\"").append(i + 1).append("\" document=\"").append(h.documentTitle())
              .append("\" location=\"").append(where).append("\">\n")
              .append(content)
              .append("\n</source>\n");
        }
        return sb.toString();
    }

    /**
     * This method answers one question: "which sources did the model actually use?"
     * Then it builds the citation list ("Debit Card Services, page 3") from our database data, not from what the model wrote.
     * **/
    static List<Citation> buildCitations(String answer, List<SearchHit> hits) {
        TreeSet<Integer> used = new TreeSet<>();
        Matcher m = CITATION_MARK.matcher(answer);
        while (m.find()) {
            int n = Integer.parseInt(m.group(1));
            if (n >= 1 && n <= hits.size()) used.add(n);
        }
        List<Citation> citations = new ArrayList<>();
        for (int n : used) {
            citations.add(Citation.of(n, hits.get(n - 1)));
        }
        return citations;
    }

    private static CopilotResponse refuse(CopilotRun run, String reason) {
        return new CopilotResponse(run.getRunId(), run.getMode(), true, null, reason, List.of(), null, null);
    }

    // ---------- run history ----------

    private CopilotRun startRun(String mode, String question, String username) {
        return CopilotRun.builder()
                .runId(UUID.randomUUID())
                .mode(mode)
                .question(question)
                .username(username)
                .createdAt(Instant.now())
                .build();
    }

    private CopilotResponse finishRun(CopilotRun run, CopilotResponse response) {
        double cost = run.getPromptTokens() / 1000.0 * properties.promptPricePer1k()
                + run.getCompletionTokens() / 1000.0 * properties.completionPricePer1k();
        run.setOutcome(response.refused() ? "REFUSED" : "ANSWERED");
        run.setEstimatedCostUsd(BigDecimal.valueOf(cost).setScale(6, RoundingMode.HALF_UP));
        run.setDurationMs(Instant.now().toEpochMilli() - run.getCreatedAt().toEpochMilli());
        runRepository.save(run);
        log.info("copilot run={} mode={} outcome={} tokens={}+{}", run.getRunId(), run.getMode(), run.getOutcome(),
                run.getPromptTokens(), run.getCompletionTokens());
        return response;
    }

    /** GET /api/copilot/runs/me : the latest 50 runs of one user. */
    public List<CopilotRun> myRuns(String username) {
        return runRepository.findTop50ByUsernameOrderByCreatedAtDesc(username);
    }

    /** GET /api/copilot/runs : the latest 100 runs of everyone (supervisors). */
    public List<CopilotRun> allRuns() {
        return runRepository.findTop100ByOrderByCreatedAtDesc();
    }
}
