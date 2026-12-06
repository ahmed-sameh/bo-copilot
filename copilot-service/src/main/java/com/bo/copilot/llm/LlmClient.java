package com.bo.copilot.llm;

import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.metadata.Usage;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.ollama.api.OllamaChatOptions;
import org.springframework.stereotype.Component;

/**
 * The ONLY class that talks to the model (Ollama through Spring AI's ChatClient).
 * To use another model provider you only change this class.
 */
@Component
public class LlmClient {

    private final ChatClient chatClient;
    private final ObjectMapper mapper = new ObjectMapper()
            .configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);

    public LlmClient(ChatClient.Builder builder) {
        this.chatClient = builder.build();
    }

    /** Send a system prompt + user prompt, get the text answer back. */
    public LlmReply chat(String systemPrompt, String userPrompt) {
        ChatResponse response = chatClient.prompt()
                .system(systemPrompt)
                .user(userPrompt)
                .options(OllamaChatOptions.builder().disableThinking().build())   // qwen3: no slow "thinking"
                .call()
                .chatResponse();

        String text = response.getResult().getOutput().getText();
        text = text == null ? "" : text.replaceAll("(?s)<think>.*?</think>", "").trim();   // drop thinking text

        Usage usage = response.getMetadata().getUsage();
        return new LlmReply(text, toInt(usage.getPromptTokens()), toInt(usage.getCompletionTokens()));
    }

    /** Read the JSON object inside the model's text and turn it into a Java record. */
    public <T> T parseJson(String text, Class<T> type) {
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
