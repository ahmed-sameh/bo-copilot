import { Component, OnInit, inject, signal } from '@angular/core';
import { DatePipe } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { ApiService, errorMessage } from '../core/api.service';
import { CATEGORY_LABELS, Page, RequestStatus, ServiceRequest } from '../core/models';

/**
 * Paginated requests table, used by 3 screens (route data "scope", see app.routes.ts):
 * - all      -> SUPERVISOR "All Requests"   GET /api/requests/all
 * - mine     -> "My Requests" (I created)   GET /api/requests/mine
 * - assigned -> CHECKER "Assigned to Me"    GET /api/requests/assigned
 * The "Audit trail" link opens /audit?requestId=<id>, the audit log of that request.
 */
@Component({
  selector: 'app-requests-table',
  imports: [DatePipe, FormsModule, RouterLink],
  template: `
    <div class="row space">
      <h2>{{ titles[scope] }}</h2>
      @if (scope === 'mine') { <a class="button" routerLink="/requests/new">+ New request</a> }
    </div>

    <div class="row">
      <label>Status</label>
      <select [(ngModel)]="status" (change)="goTo(0)">
        <option [ngValue]="undefined">All</option>
        @for (s of statuses; track s) { <option [ngValue]="s">{{ s }}</option> }
      </select>
      <label>Rows per page</label>
      <select [(ngModel)]="size" (change)="goTo(0)">
        @for (n of [10, 20, 50]; track n) { <option [ngValue]="n">{{ n }}</option> }
      </select>
    </div>
    @if (error()) { <p class="error">{{ error() }}</p> }

    <table class="table">
      <thead>
        <tr>
          <th>ID</th><th>Category</th><th>Customer NID</th><th>Created by</th><th>Checker</th>
          <th>Status</th><th>Created</th><th>Updated</th><th>Audit trail</th>
        </tr>
      </thead>
      <tbody>
        @for (r of page()?.content ?? []; track r.id) {
          <tr>
            <td><a class="mono" [routerLink]="['/requests', r.id]">{{ r.id.substring(0, 8) }}</a></td>
            <td>{{ labels[r.category] }}</td>
            <td>{{ r.nid }}</td>
            <td>{{ r.createdBy }}</td>
            <td>{{ r.assignee ?? '-' }}</td>
            <td><span class="status" [class]="r.status">{{ r.status }}</span></td>
            <td>{{ r.createdAt | date: 'short' }}</td>
            <td>{{ r.updatedAt | date: 'short' }}</td>
            <td><a [routerLink]="['/audit']" [queryParams]="{ requestId: r.id }">View →</a></td>
          </tr>
        } @empty {
          <tr><td colspan="9" class="muted">No requests.</td></tr>
        }
      </tbody>
    </table>

    @if (page(); as p) {
      <div class="row space">
        <span class="muted">{{ p.totalElements }} request(s) · page {{ p.number + 1 }} of {{ p.totalPages || 1 }}</span>
        <div class="row">
          <button class="secondary" (click)="goTo(p.number - 1)" [disabled]="p.number === 0">‹ Previous</button>
          <button class="secondary" (click)="goTo(p.number + 1)" [disabled]="p.number + 1 >= p.totalPages">Next ›</button>
        </div>
      </div>
    }
  `,
})
export class RequestsTable implements OnInit {
  private api = inject(ApiService);
  private route = inject(ActivatedRoute);

  scope: 'all' | 'mine' | 'assigned' = this.route.snapshot.data['scope'];
  titles = { all: 'All Requests', mine: 'My Requests', assigned: 'Assigned to Me' };
  labels = CATEGORY_LABELS;
  statuses: RequestStatus[] = ['DRAFT', 'PENDING_APPROVAL', 'APPROVED', 'REJECTED', 'EXECUTED'];
  status: RequestStatus | undefined = undefined;
  size = 10;
  page = signal<Page<ServiceRequest> | null>(null);
  error = signal('');

  ngOnInit() {
    this.goTo(0);
  }

  /** Loads one page from the backend (page numbers start at 0, like Spring's Pageable). */
  goTo(pageNumber: number) {
    this.error.set('');
    this.api.getRequestsPage(this.scope, this.status, pageNumber, this.size).subscribe({
      next: (p) => this.page.set(p),
      error: (err) => this.error.set(errorMessage(err)),
    });
  }
}
