package com.bo.copilot.llm;

import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.metadata.Usage;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.ollama.api.OllamaChatOptions;
import org.springframework.stereotype.Component;

/**
 * The only class that talks to the model (Ollama through Spring AI's ChatClient).
 * - records token usage in the RunContext
 * - turns "thinking" off: qwen3 / qwen3.5 otherwise think for minutes before answering
 * - removes any <think>...</think> block that is still printed before the answer
 */
@Slf4j
@Component
public class LlmClient {

    private final ChatClient chatClient;
    private final ObjectMapper mapper = new ObjectMapper()
            .configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);

    public LlmClient(ChatClient.Builder builder) {
        this.chatClient = builder.build();
    }

    /** Ask the model and get plain text back. */
    public String chat(String systemPrompt, String userPrompt, RunContext ctx) {
        ChatResponse response = chatClient.prompt()
                .system(systemPrompt)
                .user(userPrompt)
                .options(OllamaChatOptions.builder().disableThinking().build())   // sends "think": false to Ollama
                .call()
                .chatResponse();

        Usage usage = response.getMetadata().getUsage();
        ctx.addUsage(toInt(usage.getPromptTokens()), toInt(usage.getCompletionTokens()));

        String text = response.getResult().getOutput().getText();
        return text == null ? "" : text.replaceAll("(?s)<think>.*?</think>", "").trim();
    }

    /** Ask the model for JSON and turn it into a Java record. Throws if the model did not return valid JSON. */
    public <T> T chatForJson(String systemPrompt, String userPrompt, Class<T> type, RunContext ctx) {
        String text = chat(systemPrompt, userPrompt, ctx);
        int start = text.indexOf('{');
        int end = text.lastIndexOf('}');
        if (start < 0 || end <= start) {
            throw new IllegalStateException("Model did not return JSON: " + text);
        }
        try {
            return mapper.readValue(text.substring(start, end + 1), type);
        } catch (Exception e) {
            throw new IllegalStateException("Could not parse model JSON: " + e.getMessage(), e);
        }
    }

    private static int toInt(Integer value) {
        return value == null ? 0 : value;
    }
}
