package com.bo.copilot.agent;

import com.bo.copilot.config.CopilotProperties;
import com.bo.copilot.llm.LlmClient;
import com.bo.copilot.llm.Prompts;
import com.bo.copilot.llm.RunContext;
import com.bo.copilot.service.SourceFormatter;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * AGENT 2 - Policy Validation.
 * Responsibility: decide if the evidence is enough, list missing information and unsupported assumptions.
 * Tools:          the LLM only (reads passages, cannot search or create anything).
 * Terminates:     after the rule check, or after one LLM call.
 */
@Component
@RequiredArgsConstructor
public class PolicyValidationAgent {

    private final LlmClient llm;
    private final CopilotProperties properties;

    public ValidationResult validate(String question, RetrievalResult retrieval, RunContext ctx) {
        // cheap rule first: nothing similar enough was found -> no need to ask the model
        if (retrieval.isEmpty() || retrieval.bestSemanticScore() < properties.minSimilarity()) {
            return ValidationResult.insufficient("No document passage is close enough to the question");
        }
        String user = SourceFormatter.format(retrieval.hits()) + "\nQUESTION: " + question;
        return llm.chatForJson(Prompts.POLICY_VALIDATION, user, ValidationResult.class, ctx);
    }
}
