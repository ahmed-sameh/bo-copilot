import { Component, OnInit, inject, signal } from '@angular/core';
import { DatePipe } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { ApiService, errorMessage } from '../core/api.service';
import { AuthService } from '../core/auth.service';
import { CATEGORY_LABELS, RequestStatus, ServiceRequest } from '../core/models';

/**
 * One component, two screens (see app.routes.ts):
 * - /requests  -> "My Requests": the ones I created (MAKER, CHECKER)
 * - /approvals -> "Approval Queue": PENDING_APPROVAL requests assigned to me (CHECKER)
 * The backend already returns only my requests + the ones assigned to me, we just filter.
 */
@Component({
  selector: 'app-requests-list',
  imports: [DatePipe, FormsModule, RouterLink],
  template: `
    <div class="row space">
      <h2>{{ queue ? 'Approval Queue' : 'My Requests' }}</h2>
      @if (!queue) { <a class="button" routerLink="/requests/new">+ New request</a> }
    </div>

    @if (!queue) {
      <div class="row">
        <label>Status</label>
        <select [(ngModel)]="status" (change)="load()">
          <option [ngValue]="undefined">All</option>
          @for (s of statuses; track s) { <option [ngValue]="s">{{ s }}</option> }
        </select>
      </div>
    } @else {
      <p class="muted">Requests waiting for your decision. A checker never gets their own requests.</p>
    }
    @if (error()) { <p class="error">{{ error() }}</p> }

    <table class="table">
      <thead>
        <tr><th>ID</th><th>Category</th><th>Customer NID</th><th>{{ queue ? 'Created by' : 'Checker' }}</th><th>Status</th><th>Created</th><th></th></tr>
      </thead>
      <tbody>
        @for (r of requests(); track r.id) {
          <tr>
            <td class="mono">{{ r.id.substring(0, 8) }}</td>
            <td>{{ labels[r.category] }}</td>
            <td>{{ r.nid }}</td>
            <td>{{ queue ? r.createdBy : (r.assignee ?? 'not assigned yet') }}</td>
            <td><span class="status" [class]="r.status">{{ r.status }}</span></td>
            <td>{{ r.createdAt | date: 'short' }}</td>
            <td><a [routerLink]="['/requests', r.id]">{{ queue ? 'Review' : 'Open' }}</a></td>
          </tr>
        } @empty {
          <tr><td colspan="7" class="muted">Nothing here.</td></tr>
        }
      </tbody>
    </table>
  `,
})
export class RequestsList implements OnInit {
  private api = inject(ApiService);
  private auth = inject(AuthService);
  private route = inject(ActivatedRoute);

  queue = this.route.snapshot.data['queue'] === true;
  labels = CATEGORY_LABELS;
  statuses: RequestStatus[] = ['DRAFT', 'PENDING_APPROVAL', 'APPROVED', 'REJECTED', 'EXECUTED'];
  status: RequestStatus | undefined = undefined;
  requests = signal<ServiceRequest[]>([]);
  error = signal('');

  ngOnInit() {
    this.load();
  }

  load() {
    const me = this.auth.user()?.username;
    const status = this.queue ? 'PENDING_APPROVAL' : this.status;
    this.api.getRequests(status, 0, 100).subscribe({
      next: (page) =>
        this.requests.set(
          page.content.filter((r) => (this.queue ? r.assignee === me : r.createdBy === me)),
        ),
      error: (err) => this.error.set(errorMessage(err)),
    });
  }
}
