package com.bo.copilot.orchestrator;

import com.bo.copilot.agent.*;
import com.bo.copilot.config.CopilotProperties;
import com.bo.copilot.dto.ChatTurn;
import com.bo.copilot.dto.CopilotResponse;
import com.bo.copilot.llm.RunContext;
import com.bo.copilot.service.GroundedAnswerService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * ORCHESTRATOR - controls the workflow:
 *
 *   loop (max copilot.max-iterations):
 *       1. Knowledge Retrieval Agent  -> RetrievalResult
 *       2. Policy Validation Agent    -> ValidationResult
 *       stop when the evidence is sufficient, or there is nothing new to search for
 *   3. not sufficient -> refuse
 *   4. sufficient     -> GroundedAnswerService writes the cited answer
 *   5. if asked       -> Request Preparation Agent builds (and saves as DRAFT) a request
 *
 * Any failure or timeout -> FALLBACK: plain retrieval + grounded answer, no agents.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class CopilotOrchestrator {

    private final KnowledgeRetrievalAgent retrievalAgent;
    private final PolicyValidationAgent validationAgent;
    private final RequestPreparationAgent requestAgent;
    private final GroundedAnswerService answerService;
    private final StepRunner steps;
    private final CopilotProperties properties;

    public CopilotResponse assist(String question, boolean prepareRequest, List<ChatTurn> history, RunContext ctx) {
        try {
            String query = question;
            RetrievalResult retrieval = null;
            ValidationResult validation = null;

            for (int i = 1; i <= properties.maxIterations(); i++) {
                final String q = query;
                final RetrievalResult r = steps.run("retrieval#" + i, ctx, () -> retrievalAgent.retrieve(q, ctx));
                retrieval = r;
                validation = steps.run("validation#" + i, ctx, () -> validationAgent.validate(question, r, ctx));

                if (validation.sufficient() || validation.missingOrEmpty().isEmpty()) {
                    break;
                }
                // search again, this time also for the missing facts
                query = question + " " + String.join(" ", validation.missingOrEmpty());
            }

            RequestDraft draft = prepareRequest ? prepareDraft(question, history, ctx) : null;

            if (!validation.sufficient()) {
                if (draft != null) {
                    // the employee asked for a request, not for a policy answer: return the draft, do not refuse
                    return new CopilotResponse(ctx.getRunId(), "ASSIST", false, draftMessage(draft), null,
                            List.of(), null, draft);
                }
                return new CopilotResponse(ctx.getRunId(), "ASSIST", true, null, validation.reason(),
                        List.of(), validation.missingOrEmpty(), draft);
            }

            final List<com.bo.copilot.dto.SearchHit> hits = retrieval.hits();
            GroundedAnswerService.Answer answer =
                    steps.run("answer", ctx, () -> answerService.answer(question, hits, ctx));
            return new CopilotResponse(ctx.getRunId(), "ASSIST", answer.refused(), answer.text(),
                    answer.refusalReason(), answer.citations(), null, draft);

        } catch (Exception e) {
            log.warn("Orchestration failed, using fallback: {}", e.getMessage());
            return fallback(question, ctx);
        }
    }

    /** Ordinary retrieval + answering. Also what /ask uses. */
    public CopilotResponse simpleAnswer(String question, RunContext ctx, String mode) {
        RetrievalResult retrieval = steps.run("retrieval", ctx, () -> retrievalAgent.retrieve(question, ctx));
        if (retrieval.isEmpty() || retrieval.bestSemanticScore() < properties.minSimilarity()) {
            return new CopilotResponse(ctx.getRunId(), mode, true, null,
                    "No document passage is close enough to the question", List.of(), null, null);
        }
        GroundedAnswerService.Answer answer;
        try {
            answer = steps.run("answer", ctx, () -> answerService.answer(question, retrieval.hits(), ctx));
        } catch (Exception e) {
            // model too slow or down: tell the employee instead of returning a 500
            log.warn("Answer step failed: {}", e.getMessage());
            return new CopilotResponse(ctx.getRunId(), mode, true, null,
                    "The AI model took too long to answer, please try again", List.of(), null, null);
        }
        return new CopilotResponse(ctx.getRunId(), mode, answer.refused(), answer.text(), answer.refusalReason(),
                answer.citations(), null, null);
    }

    /** Runs the Request Preparation Agent. If it fails we still answer, just without a draft. */
    private RequestDraft prepareDraft(String question, List<ChatTurn> history, RunContext ctx) {
        try {
            return steps.run("request-preparation", ctx, () -> requestAgent.prepare(question, history, ctx));
        } catch (Exception e) {
            log.warn("Request preparation failed: {}", e.getMessage());
            return null;
        }
    }

    private static String draftMessage(RequestDraft draft) {
        if (draft.requestId() != null) {
            return "I prepared the request and saved it as a DRAFT (id " + draft.requestId()
                    + "). Please review it and submit it yourself.";
        }
        if (draft.missingFields() == null || draft.missingFields().isEmpty()) {
            return "I sent the request to request-service but it did not return an id, please check your drafts.";
        }
        return "I could not save the request yet. Missing information: " + String.join(", ", draft.missingFields());
    }

    private CopilotResponse fallback(String question, RunContext ctx) {
        try {
            return simpleAnswer(question, ctx, "FALLBACK");
        } catch (Exception e) {
            log.error("Fallback failed too: {}", e.getMessage());
            return new CopilotResponse(ctx.getRunId(), "FALLBACK", true, null,
                    "The copilot is not available right now, please try again later", List.of(), null, null);
        }
    }
}
