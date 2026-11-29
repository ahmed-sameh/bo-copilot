import { Component, OnInit, inject, signal } from '@angular/core';
import { DatePipe } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { ApiService, errorMessage } from '../core/api.service';
import { AuditEntry } from '../core/models';

/** Approval and execution history (GET /api/audit-log), filter by request ID or user ID. */
@Component({
  selector: 'app-audit-log',
  imports: [DatePipe, FormsModule, RouterLink],
  template: `
    <h2>Audit Log</h2>
    <div class="row">
      <input placeholder="Request ID" [(ngModel)]="requestId" />
      <input placeholder="User ID" [(ngModel)]="userId" />
      <button (click)="load()">Search</button>
    </div>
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
  requestId = '';
  userId = '';
  rows = signal<AuditEntry[]>([]);
  error = signal('');

  ngOnInit() {
    this.load();
  }

  load() {
    this.error.set('');
    this.api.getAuditLog(this.requestId.trim(), this.userId.trim()).subscribe({
      next: (rows) => this.rows.set(rows),
      error: (err) => this.error.set(errorMessage(err)),
    });
  }
}
