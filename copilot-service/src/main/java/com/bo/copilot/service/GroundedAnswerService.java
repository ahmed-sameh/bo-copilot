package com.bo.copilot.service;

import com.bo.copilot.dto.Citation;
import com.bo.copilot.dto.SearchHit;
import com.bo.copilot.llm.LlmClient;
import com.bo.copilot.llm.Prompts;
import com.bo.copilot.llm.RunContext;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Writes the final answer from the retrieved passages and builds the citations.
 * Also used alone by /ask and as the orchestrator's fallback.
 */
@Service
@RequiredArgsConstructor
public class GroundedAnswerService {

    private static final Pattern CITATION_MARK = Pattern.compile("\\[(\\d+)]");

    private final LlmClient llm;

    public record Answer(boolean refused, String text, String refusalReason, List<Citation> citations) {

        static Answer refusal(String reason) {
            return new Answer(true, null, reason, List.of());
        }
    }

    public Answer answer(String question, List<SearchHit> hits, RunContext ctx) {
        if (hits == null || hits.isEmpty()) {
            return Answer.refusal("The knowledge base has no information about this question");
        }
        String user = SourceFormatter.format(hits) + "\nQUESTION: " + question;
        String text = llm.chat(Prompts.GROUNDED_ANSWER, user, ctx);

        if (text.contains(Prompts.REFUSAL_TOKEN)) {
            return Answer.refusal("The documents do not contain enough information to answer");
        }

        // keep only the [n] marks that point to a real source; build citations from OUR metadata
        TreeSet<Integer> used = new TreeSet<>();
        Matcher m = CITATION_MARK.matcher(text);
        while (m.find()) {
            int n = Integer.parseInt(m.group(1));
            if (n >= 1 && n <= hits.size()) used.add(n);
        }
        if (used.isEmpty()) {
            // groundedness check: an answer that cites nothing is not trusted
            return Answer.refusal("The model's answer was not supported by any cited document");
        }
        List<Citation> citations = new ArrayList<>();
        for (int n : used) {
            citations.add(Citation.of(n, hits.get(n - 1)));
        }
        return new Answer(false, text, null, citations);
    }
}
