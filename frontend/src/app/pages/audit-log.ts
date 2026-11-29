import { Component, OnInit, inject, signal } from '@angular/core';
import { DatePipe } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { ApiService, errorMessage } from '../core/api.service';
import { AuthService } from '../core/auth.service';
import { AuditEntry } from '../core/models';

/**
 * Approval and execution history (GET /api/audit-log), filter by request ID or user ID.
 * /audit?requestId=... opens the audit trail of one request (the "Audit trail" column of the requests tables).
 * Only the SUPERVISOR gets the search boxes; a MAKER / CHECKER only sees the trail of their own request.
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
      <p class="muted">Every action recorded on this request.</p>
    }
    @if (error()) { <p class="error">{{ error() }}</p> }

    <table class="table">
      <thead><tr><th>Time</th><th>Action</th><th>User</th><th>User ID</th><th>Request</th></tr></thead>
      <tbody>
        @for (a of rows(); track a.id) {
          <tr>
            <td>{{ a.issuedTime | date: 'medium' }}</td>
            <td><span class="badge">{{ a.action }}</span></td>
            <td>{{ a.userName }}</td>
            <td>{{ a.userId }}</td>
            <td><a class="mono" [routerLink]="['/requests', a.requestId]">{{ a.requestId.substring(0, 8) }}</a></td>
          </tr>
        } @empty {
          <tr><td colspan="5" class="muted">No records.</td></tr>
        }
      </tbody>
    </table>
  `,
})
export class AuditLog implements OnInit {
  private api = inject(ApiService);
  private route = inject(ActivatedRoute);
  isSupervisor = inject(AuthService).user()?.role === 'SUPERVISOR';
  requestId = '';
  userId = '';
  rows = signal<AuditEntry[]>([]);
  error = signal('');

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
      next: (rows) => this.rows.set(rows),
      error: (err) => this.error.set(errorMessage(err)),
    });
  }
}
