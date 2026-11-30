import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { DatePipe } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { ApiService, errorMessage } from '../core/api.service';
import { AuthService } from '../core/auth.service';
import { AuditEntry, RequestSnapshot } from '../core/models';

/** Friendly names for the request fields in the audit snapshot. Unknown fields show their raw name. */
const FIELD_LABELS: Record<string, string> = {
  nid: 'National ID',
  accountNumber: 'Account number',
  customerName: 'Customer name',
  commercialRegisterNumber: 'Commercial register no.',
};

interface FieldChange {
  label: string;
  before: string | number | null;
  after: string | number | null;
}

/** One table row: the audit entry plus what changed compared with the previous event of the same request. */
interface AuditRow extends AuditEntry {
  fields: FieldChange[];          // every field of the snapshot (for "Show all fields")
  changes: FieldChange[];         // only the fields that differ from the previous event
  first: boolean;                 // true when this is the first event we have for the request
}

/**
 * Approval and execution history (GET /api/audit-log), filter by request ID or user ID.
 * /audit?requestId=... opens the audit trail of one request (the "Audit trail" column of the requests tables).
 * Only the SUPERVISOR gets the search boxes; a MAKER / CHECKER only sees the trail of their own request.
 *
 * Every audit event carries requestDetails: a snapshot of the request fields at that moment.
 * The "Changes" column compares each snapshot with the previous one of the same request.
 */
@Component({
  selector: 'app-audit-log',
  imports: [DatePipe, FormsModule, RouterLink],
  template: `
    @if (isSupervisor) {
      <h2>Audit Log</h2>
      <div class="row">
        <input placeholder="Request ID" [(ngModel)]="requestId" />
        <input placeholder="User ID" [(ngModel)]="userId" />
        <button (click)="load()">Search</button>
      </div>
    } @else {
      <h2>Audit trail <span class="mono">{{ requestId.substring(0, 8) }}</span></h2>
      <p class="muted">Every action recorded on this request, and what changed in the request data.</p>
    }
    @if (error()) { <p class="error">{{ error() }}</p> }

    <table class="table">
      <thead><tr><th>Time</th><th>Action</th><th>User</th><th>User ID</th><th>Request</th><th>Changes</th></tr></thead>
      <tbody>
        @for (a of view(); track a.id) {
          <tr>
            <td>{{ a.issuedTime | date: 'medium' }}</td>
            <td><span class="badge">{{ a.action }}</span></td>
            <td>{{ a.userName }}</td>
            <td>{{ a.userId }}</td>
            <td><a class="mono" [routerLink]="['/requests', a.requestId]">{{ a.requestId.substring(0, 8) }}</a></td>
            <td class="audit-changes">
              @if (a.fields.length === 0) {
                <span class="muted">No details recorded</span>
              } @else if (a.first) {
                <div class="muted small">Recorded with:</div>
                @for (f of a.fields; track f.label) {
                  <div><span class="field">{{ f.label }}:</span> {{ show(f.after) }}</div>
                }
              } @else {
                @for (c of a.changes; track c.label) {
                  <div>
                    <span class="field">{{ c.label }}:</span>
                    <del class="old">{{ show(c.before) }}</del> → <strong class="new">{{ show(c.after) }}</strong>
                  </div>
                } @empty {
                  <span class="muted">No field changes</span>
                }
                <button class="link-btn" (click)="toggle(a.id)">{{ open().has(a.id) ? 'Hide' : 'Show' }} all fields</button>
                @if (open().has(a.id)) {
                  <div class="snapshot">
                    @for (f of a.fields; track f.label) {
                      <div><span class="field">{{ f.label }}:</span> {{ show(f.after) }}</div>
                    }
                  </div>
                }
              }
            </td>
          </tr>
        } @empty {
          <tr><td colspan="6" class="muted">No records.</td></tr>
        }
      </tbody>
    </table>
  `,
  styles: `
    .audit-changes { font-size: 13px; line-height: 1.6; min-width: 240px; }
    .field { color: var(--muted); margin-right: 4px; }
    .small { font-size: 12px; }
    .old { color: #b42318; }
    .new { color: #067647; }
    .link-btn { display: block; margin-top: 2px; background: none; border: none; color: #2563eb; padding: 0; font-size: 12px; cursor: pointer; }
    .snapshot { margin-top: 4px; padding: 6px 8px; background: #f6f7f9; border-radius: 6px; }
  `,
})
export class AuditLog implements OnInit {
  private api = inject(ApiService);
  private route = inject(ActivatedRoute);
  isSupervisor = inject(AuthService).user()?.role === 'SUPERVISOR';
  requestId = '';
  userId = '';
  rows = signal<AuditEntry[]>([]);
  open = signal<Set<number>>(new Set());   // rows where "Show all fields" is expanded
  error = signal('');

  /** Rows in the order the backend sent them, each compared with the previous event of its request. */
  view = computed<AuditRow[]>(() => {
    const oldestFirst = [...this.rows()].sort((a, b) => a.issuedTime.localeCompare(b.issuedTime));
    const lastSnapshot = new Map<string, RequestSnapshot>();   // requestId -> latest snapshot seen so far
    const result = new Map<number, AuditRow>();

    for (const entry of oldestFirst) {
      const current = entry.requestDetails ?? null;
      const previous = lastSnapshot.get(entry.requestId) ?? null;
      result.set(entry.id, {
        ...entry,
        fields: current ? this.fieldsOf(current) : [],
        changes: current && previous ? this.diff(previous, current) : [],
        first: !!current && !previous,
      });
      if (current) {
        lastSnapshot.set(entry.requestId, current);
      }
    }
    return this.rows().map((r) => result.get(r.id)!);
  });

  ngOnInit() {
    // runs again when only the ?requestId= part of the URL changes
    this.route.queryParamMap.subscribe((params) => {
      this.requestId = params.get('requestId') ?? '';
      this.load();
    });
  }

  load() {
    this.error.set('');
    if (!this.isSupervisor && !this.requestId) {
      this.error.set('Open the audit trail from the "Audit trail" column of a request.');
      return;
    }
    this.api.getAuditLog(this.requestId.trim(), this.userId.trim()).subscribe({
      next: (rows) => {
        this.open.set(new Set());
        this.rows.set(rows);
      },
      error: (err) => this.error.set(errorMessage(err)),
    });
  }

  toggle(id: number) {
    const next = new Set(this.open());
    next.has(id) ? next.delete(id) : next.add(id);
    this.open.set(next);
  }

  show(value: string | number | null | undefined): string {
    return value === null || value === undefined || value === '' ? '(empty)' : String(value);
  }

  private label(key: string): string {
    return FIELD_LABELS[key] ?? key;
  }

  private fieldsOf(snapshot: RequestSnapshot): FieldChange[] {
    return Object.keys(snapshot).map((key) => ({ label: this.label(key), before: null, after: snapshot[key] }));
  }

  /** Fields that were added, removed or changed between two snapshots. */
  private diff(before: RequestSnapshot, after: RequestSnapshot): FieldChange[] {
    const keys = new Set([...Object.keys(before), ...Object.keys(after)]);
    const changes: FieldChange[] = [];
    for (const key of keys) {
      const oldValue = before[key] ?? null;
      const newValue = after[key] ?? null;
      if (oldValue !== newValue) {
        changes.push({ label: this.label(key), before: oldValue, after: newValue });
      }
    }
    return changes;
  }
}
