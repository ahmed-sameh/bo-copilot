package com.bo.copilot.orchestrator;

import com.bo.copilot.agent.AnswerAgent;
import com.bo.copilot.agent.AnswerResult;
import com.bo.copilot.agent.RequestAgent;
import com.bo.copilot.agent.RetrievalAgent;
import com.bo.copilot.agent.RetrievalResult;
import com.bo.copilot.config.CopilotProperties;
import com.bo.copilot.dto.AskRequest;
import com.bo.copilot.dto.CopilotResponse;
import com.bo.copilot.dto.RequestDraft;
import com.bo.copilot.entity.CopilotRun;
import com.bo.copilot.llm.Prompts;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.function.Supplier;

/**
 * ORCHESTRATOR - decides which agent runs, in what order (pattern: sequential pipeline with one retry loop).
 *
 *   round 1..maxRounds:
 *       1. RetrievalAgent  -> RetrievalResult      (round 2 asks for twice as many passages)
 *       2. AnswerAgent     -> AnswerResult
 *       stop when the answer is not "NOT_ENOUGH_EVIDENCE"
 *   3. if the employee asked for a request: RequestAgent -> RequestDraft (saved as DRAFT only)
 *
 * Limits: max rounds, a timeout on every agent step, and a fallback (polite refusal) when an agent fails.
 * Every step is written to the run trace (CopilotRun.steps).
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class CopilotOrchestrator {

    private final RetrievalAgent retrievalAgent;
    private final AnswerAgent answerAgent;
    private final RequestAgent requestAgent;
    private final CopilotProperties properties;

    public CopilotResponse run(AskRequest request, String bearerToken, CopilotRun run) {
        String question = request.question();
        AnswerResult answer = null;
        try {
            for (int round = 1; round <= properties.maxRounds(); round++) {
                int topK = properties.topK() * round;      // round 2 looks at more passages
                RetrievalResult retrieval = step("retrieval#" + round, run, () -> retrievalAgent.retrieve(question, topK));
                answer = step("answer#" + round, run, () -> answerAgent.answer(question, retrieval, run));
                if (!Prompts.REFUSAL_TOKEN.equals(answer.refusalReason())) {
                    break;                                 // answered, or refused for a reason a retry cannot fix
                }
            }
        } catch (Exception e) {
            // FALLBACK: an agent failed or timed out -> polite refusal instead of an error
            log.warn("Agent failed, using fallback: {}", e.getMessage());
            answer = AnswerResult.refusal("The copilot is not available right now, please try again");
        }
        if (Prompts.REFUSAL_TOKEN.equals(answer.refusalReason())) {
            answer = AnswerResult.refusal("The documents do not contain enough information to answer");
        }

        RequestDraft draft = null;
        if (request.prepareRequest()) {
            try {
                draft = step("request", run, () -> requestAgent.prepare(question, request.history(), bearerToken, run));
            } catch (Exception e) {
                log.warn("Request agent failed, answering without a draft: {}", e.getMessage());
            }
        }

        if (answer.refused() && draft != null) {
            // the employee asked for a request, not a policy answer: show the draft instead of refusing
            return new CopilotResponse(run.getRunId(), run.getMode(), false, RequestAgent.message(draft), null,
                    List.of(), null, draft);
        }
        return new CopilotResponse(run.getRunId(), run.getMode(), answer.refused(), answer.answer(),
                answer.refusalReason(), answer.citations(), null, draft);
    }

    /** Runs one agent step with a timeout and writes it to the trace, e.g. "answer#1 OK 3400ms". */
    <T> T step(String name, CopilotRun run, Supplier<T> agentCall) {
        long start = System.currentTimeMillis();
        CompletableFuture<T> future = CompletableFuture.supplyAsync(agentCall);
        try {
            T result = future.get(properties.agentTimeoutSeconds(), TimeUnit.SECONDS);
            run.addStep(name + " OK " + (System.currentTimeMillis() - start) + "ms");
            return result;
        } catch (Exception e) {
            future.cancel(true);
            run.addStep(name + " FAILED " + (System.currentTimeMillis() - start) + "ms");
            throw new IllegalStateException("Agent step " + name + " failed: " + e.getMessage(), e);
        }
    }
}
