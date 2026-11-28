package com.bo.copilot.llm;

import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.metadata.Usage;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.stereotype.Component;

/**
 * The only class that talks to the model (Ollama through Spring AI's ChatClient).
 * - records token usage in the RunContext
 * - removes the <think>...</think> block that qwen3 / deepseek-r1 print before the answer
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
                .user(userPrompt + "\n/no_think")      // qwen3: skip the long "thinking" part (faster)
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
