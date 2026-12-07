package com.bo.copilot.agent;

import com.bo.copilot.config.CopilotProperties;
import com.bo.copilot.dto.Citation;
import com.bo.copilot.dto.SearchHit;
import com.bo.copilot.entity.CopilotRun;
import com.bo.copilot.llm.LlmClient;
import com.bo.copilot.llm.LlmReply;
import com.bo.copilot.llm.Prompts;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * AGENT 2 - Answer agent.
 * Job:    write a grounded answer with citations, or refuse.
 * Tool:   the LLM only (it reads passages; it cannot search or create anything).
 * Input:  question + RetrievalResult.   Output: AnswerResult (typed record).
 * Stops:  after the similarity check, or after one LLM call.
 */
@Component
@RequiredArgsConstructor
public class AnswerAgent {

    // a regex: "[", then one or more digits, then "]"
    private static final Pattern CITATION_MARK = Pattern.compile("\\[(\\d+)]");

    private final LlmClient llm;
    private final CopilotProperties properties;

    public AnswerResult answer(String question, RetrievalResult retrieval, CopilotRun run) {
        // cheap rule first: nothing close enough -> refuse without asking the model
        if (retrieval.isEmpty() || retrieval.bestScore() < properties.minSimilarity()) {
            return AnswerResult.refusal("No document passage is close enough to the question");
        }
        LlmReply reply = llm.chat(Prompts.GROUNDED_ANSWER, formatSources(retrieval.hits()) + "\nQUESTION: " + question);
        run.addUsage(reply);

        if (reply.text().contains(Prompts.REFUSAL_TOKEN)) {
            return AnswerResult.refusal(Prompts.REFUSAL_TOKEN);
        }
        List<Citation> citations = buildCitations(reply.text(), retrieval.hits());
        if (citations.isEmpty()) {
            // an answer that cites nothing is not trusted
            return AnswerResult.refusal("The model's answer was not supported by any cited document");
        }
        return new AnswerResult(false, reply.text(), null, citations);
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

    /** Finds the [n] marks in the answer and builds citations from OUR metadata, never from the model's text. */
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
}
