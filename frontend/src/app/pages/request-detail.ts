import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { DatePipe } from '@angular/common';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { ApiService, errorMessage } from '../core/api.service';
import { AuthService } from '../core/auth.service';
import { AuditEntry, CATEGORY_LABELS, RequestStatus, ServiceRequest } from '../core/models';

/**
 * Request details + its audit history.
 * - The creator can edit while it is DRAFT or PENDING_APPROVAL.
 * - The assigned CHECKER can approve, reject, or edit and approve while it is PENDING_APPROVAL.
 * The buttons only show for the right person; the backend must enforce the same rules.
 */
@Component({
  selector: 'app-request-detail',
  imports: [DatePipe, RouterLink],
  template: `
    @if (request(); as r) {
      <div class="row space">
        <h2>Request <span class="mono">{{ r.id.substring(0, 8) }}</span></h2>
        <span class="status" [class]="r.status">{{ r.status }}</span>
      </div>

      <div class="card">
        <table class="kv">
          <tr><td>Full ID</td><td class="mono">{{ r.id }}</td></tr>
          <tr><td>Category</td><td>{{ labels[r.category] }}</td></tr>
          <tr><td>Created by</td><td>{{ r.createdBy }}</td></tr>
          <tr><td>Checker</td><td>{{ r.assignee ?? 'not assigned yet' }}</td></tr>
          <tr><td>Customer NID</td><td>{{ r.nid }}</td></tr>
          @if (r.accountNumber) { <tr><td>Account number</td><td>{{ r.accountNumber }}</td></tr> }
          @if (r.customerName) { <tr><td>Customer name</td><td>{{ r.customerName }}</td></tr> }
          @if (r.commercialRegisterNumber) { <tr><td>Commercial register</td><td>{{ r.commercialRegisterNumber }}</td></tr> }
          <tr><td>Created</td><td>{{ r.createdAt | date: 'medium' }}</td></tr>
          <tr><td>Submitted</td><td>{{ r.submittedAt ? (r.submittedAt | date: 'medium') : '-' }}</td></tr>
          <tr><td>Last update</td><td>{{ r.updatedAt | date: 'medium' }}</td></tr>
        </table>

        @if (r.status === 'DRAFT' && !r.assignee) {
          <p class="muted">No checker was free when this was created. It will be sent for approval automatically.</p>
        }

        <div class="row">
          @if (canEdit()) {
            <a class="button secondary" [routerLink]="['/requests', r.id, 'edit']">Edit</a>
          }
          @if (canDecide()) {
            <button (click)="decide('APPROVED')" [disabled]="busy()">Approve</button>
            <a class="button secondary" [routerLink]="['/requests', r.id, 'edit']" [queryParams]="{ approve: 1 }">Edit and approve</a>
            <button class="danger" (click)="decide('REJECTED')" [disabled]="busy()">Reject</button>
          }
        </div>
        @if (error()) { <p class="error">{{ error() }}</p> }
      </div>

      <h3>History</h3>
      <table class="table">
        <thead><tr><th>Time</th><th>Action</th><th>By</th></tr></thead>
        <tbody>
          @for (a of history(); track a.id) {
            <tr><td>{{ a.issuedTime | date: 'medium' }}</td><td>{{ a.action }}</td><td>{{ a.userName }}</td></tr>
          } @empty {
            <tr><td colspan="3" class="muted">No audit records yet.</td></tr>
          }
        </tbody>
      </table>
    } @else if (error()) {
      <p class="error">{{ error() }}</p>
    } @else {
      <p class="muted">Loading...</p>
    }
  `,
})
export class RequestDetail implements OnInit {
  private api = inject(ApiService);
  private auth = inject(AuthService);
  private route = inject(ActivatedRoute);

  labels = CATEGORY_LABELS;
  request = signal<ServiceRequest | null>(null);
  history = signal<AuditEntry[]>([]);
  error = signal('');
  busy = signal(false);

  canEdit = computed(() => {
    const r = this.request();
    return !!r && r.createdBy === this.auth.user()?.username && (r.status === 'DRAFT' || r.status === 'PENDING_APPROVAL');
  });

  canDecide = computed(() => {
    const r = this.request();
    return (
      !!r && this.auth.user()?.role === 'CHECKER' && r.assignee === this.auth.user()?.username && r.status === 'PENDING_APPROVAL'
    );
  });

  ngOnInit() {
    this.load();
  }

  load() {
    const id = this.route.snapshot.paramMap.get('id')!;
    this.api.getRequest(id).subscribe({
      next: (r) => this.request.set(r),
      error: (err) => this.error.set(errorMessage(err)),
    });
    this.api.getAuditLog(id).subscribe({
      next: (rows) => this.history.set(rows),
      error: () => this.history.set([]), // history is optional, the page still works
    });
  }

  /** Approve or reject: same PUT as edit, with the new status. */
  decide(status: RequestStatus) {
    const r = this.request()!;
    this.busy.set(true);
    this.error.set('');
    this.api
      .updateRequest(r.id, {
        category: r.category,
        nid: r.nid,
        accountNumber: r.accountNumber,
        customerName: r.customerName,
        commercialRegisterNumber: r.commercialRegisterNumber,
        status,
      })
      .subscribe({
        next: (updated) => {
          this.busy.set(false);
          this.request.set(updated);
          this.load();
        },
        error: (err) => {
          this.busy.set(false);
          this.error.set(errorMessage(err));
        },
      });
  }
}
