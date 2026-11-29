import { Component, OnInit, inject, signal } from '@angular/core';
import { DatePipe } from '@angular/common';
import { RouterLink } from '@angular/router';
import { ApiService, errorMessage } from '../core/api.service';
import { CATEGORY_LABELS, ServiceRequest } from '../core/models';

/** CHECKER: requests assigned to me that wait for my decision (GET /api/requests/assigned?status=PENDING_APPROVAL). */
@Component({
  selector: 'app-approval-queue',
  imports: [DatePipe, RouterLink],
  template: `
    <h2>Approval Queue</h2>
    <p class="muted">Requests waiting for your decision. A checker never gets their own requests.</p>
    @if (error()) { <p class="error">{{ error() }}</p> }

    <table class="table">
      <thead>
        <tr><th>ID</th><th>Category</th><th>Customer NID</th><th>Created by</th><th>Status</th><th>Created</th><th></th></tr>
      </thead>
      <tbody>
        @for (r of requests(); track r.id) {
          <tr>
            <td class="mono">{{ r.id.substring(0, 8) }}</td>
            <td>{{ labels[r.category] }}</td>
            <td>{{ r.nid }}</td>
            <td>{{ r.createdBy }}</td>
            <td><span class="status" [class]="r.status">{{ r.status }}</span></td>
            <td>{{ r.createdAt | date: 'short' }}</td>
            <td><a [routerLink]="['/requests', r.id]">Review</a></td>
          </tr>
        } @empty {
          <tr><td colspan="7" class="muted">Nothing here.</td></tr>
        }
      </tbody>
    </table>
  `,
})
export class ApprovalQueue implements OnInit {
  private api = inject(ApiService);

  labels = CATEGORY_LABELS;
  requests = signal<ServiceRequest[]>([]);
  error = signal('');

  ngOnInit() {
    this.api.getRequestsPage('assigned', 'PENDING_APPROVAL', 0, 100).subscribe({
      next: (page) => this.requests.set(page.content),
      error: (err) => this.error.set(errorMessage(err)),
    });
  }
}
