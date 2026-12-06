package com.bo.copilot.llm;

/** What the model answered, plus how many tokens it used (saved in the run history). */
public record LlmReply(String text, int promptTokens, int completionTokens) {
}
