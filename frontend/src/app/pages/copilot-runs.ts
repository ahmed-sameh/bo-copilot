import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { DatePipe, DecimalPipe } from '@angular/common';
import { ActivatedRoute } from '@angular/router';
import { ApiService, errorMessage } from '../core/api.service';
import { CopilotRun } from '../core/models';

/**
 * Copilot run history. One component, two screens (see app.routes.ts):
 * - /copilot/history -> my own runs (everyone)
 * - /copilot/runs    -> all runs with tokens and cost (SUPERVISOR)
 */
@Component({
  selector: 'app-copilot-runs',
  imports: [DatePipe, DecimalPipe],
  template: `
    <h2>{{ all ? 'AI Usage & Cost (all employees)' : 'My Copilot History' }}</h2>

    @if (all) {
      <div class="stats">
        <div class="card stat"><span>{{ runs().length }}</span>Runs</div>
        <div class="card stat"><span>{{ totalTokens() | number }}</span>Tokens</div>
        <div class="card stat"><span>{{ totalCost() | number: '1.4-4' }}</span>Est. cost (USD)</div>
        <div class="card stat"><span>{{ refusals() }}</span>Refusals</div>
      </div>
    }
    @if (error()) { <p class="error">{{ error() }}</p> }

    <table class="table">
      <thead>
        <tr>
          <th>Time</th>
          @if (all) { <th>User</th> }
          <th>Mode</th><th>Question</th><th>Outcome</th><th>Tokens (in/out)</th><th>LLM calls</th><th>Duration</th>
          @if (all) { <th>Cost USD</th> }
        </tr>
      </thead>
      <tbody>
        @for (r of runs(); track r.runId) {
          <tr>
            <td>{{ r.createdAt | date: 'short' }}</td>
            @if (all) { <td>{{ r.username }}</td> }
            <td><span class="badge">{{ r.mode }}</span></td>
            <td class="wrap">{{ r.question }}</td>
            <td>{{ r.outcome }}</td>
            <td>{{ r.promptTokens }} / {{ r.completionTokens }}</td>
            <td>{{ r.llmCalls }}</td>
            <td>{{ r.durationMs / 1000 | number: '1.1-1' }} s</td>
            @if (all) { <td>{{ r.estimatedCostUsd | number: '1.4-4' }}</td> }
          </tr>
        } @empty {
          <tr><td colspan="9" class="muted">No runs yet.</td></tr>
        }
      </tbody>
    </table>
  `,
})
export class CopilotRuns implements OnInit {
  private api = inject(ApiService);
  private route = inject(ActivatedRoute);

  all = this.route.snapshot.data['all'] === true;
  runs = signal<CopilotRun[]>([]);
  error = signal('');
  totalTokens = computed(() => this.runs().reduce((s, r) => s + r.promptTokens + r.completionTokens, 0));
  totalCost = computed(() => this.runs().reduce((s, r) => s + Number(r.estimatedCostUsd ?? 0), 0));
  refusals = computed(() => this.runs().filter((r) => r.outcome === 'REFUSED').length);

  ngOnInit() {
    (this.all ? this.api.allRuns() : this.api.myRuns()).subscribe({
      next: (runs) => this.runs.set(runs),
      error: (err) => this.error.set(errorMessage(err)),
    });
  }
}
