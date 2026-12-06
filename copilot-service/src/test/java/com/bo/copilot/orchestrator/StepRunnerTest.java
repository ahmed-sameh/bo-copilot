package com.bo.copilot.orchestrator;

import com.bo.copilot.config.CopilotProperties;
import com.bo.copilot.llm.RunContext;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Every agent step has a timeout and is recorded in the run trace. */
class StepRunnerTest {

    private final StepRunner runner = new StepRunner(new CopilotProperties(5, 0.55, 2, 1, 0, 0));   // 1 s timeout
    private final RunContext ctx = new RunContext("maker1", "Bearer x", "c-1");

    @Test
    void successfulStepIsRecordedAsOk() {
        assertThat(runner.run("retrieval#1", ctx, () -> "done")).isEqualTo("done");
        assertThat(ctx.getSteps()).singleElement().asString().startsWith("retrieval#1 OK");
    }

    @Test
    void slowStepTimesOut() {
        assertThatThrownBy(() -> runner.run("answer", ctx, () -> {
            try {
                Thread.sleep(3000);
            } catch (InterruptedException ignored) {
                Thread.currentThread().interrupt();
            }
            return "too late";
        })).isInstanceOf(IllegalStateException.class).hasMessageContaining("timed out");
        assertThat(ctx.getSteps()).singleElement().asString().startsWith("answer TIMEOUT");
    }

    @Test
    void failingStepIsRecordedAsError() {
        assertThatThrownBy(() -> runner.run("validation#1", ctx, () -> { throw new RuntimeException("boom"); }))
                .isInstanceOf(IllegalStateException.class).hasMessageContaining("boom");
        assertThat(ctx.getSteps()).singleElement().asString().startsWith("validation#1 ERROR");
    }
}
