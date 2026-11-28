package com.bo.copilot.llm;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Everything about ONE copilot call: who asked, the run ID, and the token counters.
 * Created by the controller, passed to every agent, saved by RunTracker at the end.
 */
public class RunContext {

    private final UUID runId = UUID.randomUUID();
    private final String username;
    private final String bearerToken;
    private final String correlationId;
    private final long startedAt = System.currentTimeMillis();
    private final List<String> steps = new ArrayList<>();
    private int promptTokens;
    private int completionTokens;
    private int llmCalls;

    public RunContext(String username, String bearerToken, String correlationId) {
        this.username = username;
        this.bearerToken = bearerToken;
        this.correlationId = correlationId;
    }

    public synchronized void addUsage(int prompt, int completion) {
        promptTokens += prompt;
        completionTokens += completion;
        llmCalls++;
    }

    public synchronized void addStep(String step) {
        steps.add(step);
    }

    public UUID getRunId() { return runId; }
    public String getUsername() { return username; }
    public String getBearerToken() { return bearerToken; }
    public String getCorrelationId() { return correlationId; }
    public long getStartedAt() { return startedAt; }
    public synchronized List<String> getSteps() { return List.copyOf(steps); }
    public synchronized int getPromptTokens() { return promptTokens; }
    public synchronized int getCompletionTokens() { return completionTokens; }
    public synchronized int getLlmCalls() { return llmCalls; }
}
