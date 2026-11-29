import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { AuthService } from '../core/auth.service';
import { ApiService } from '../core/api.service';
import { MENU, ROLE_LABELS } from '../core/menu';
import { ServiceRequest } from '../core/models';

/** Landing page: a short summary for the role and shortcuts to its screens. */
@Component({
  selector: 'app-dashboard',
  imports: [RouterLink],
  template: `
    <h2>Welcome, {{ auth.user()?.username }}</h2>
    <p class="muted">You are signed in as <b>{{ roleLabel() }}</b>.</p>

    @if (isEmployee()) {
      <div class="stats">
        <div class="card stat"><span>{{ count('DRAFT') }}</span>Drafts</div>
        <div class="card stat"><span>{{ count('PENDING_APPROVAL') }}</span>Pending approval</div>
        <div class="card stat"><span>{{ count('APPROVED') + count('EXECUTED') }}</span>Approved / executed</div>
        <div class="card stat"><span>{{ count('REJECTED') }}</span>Rejected</div>
      </div>
    }
    @if (auth.user()?.role === 'CHECKER') {
      <div class="card">
        <b>{{ waitingForMe() }}</b> request(s) are waiting for your approval.
        <a routerLink="/approvals">Open the approval queue</a>
      </div>
    }

    <h3>What you can do</h3>
    <div class="tiles">
      @for (item of shortcuts(); track item.path) {
        <a class="card tile" [routerLink]="item.path">{{ item.label }}</a>
      }
    </div>
  `,
})
export class Dashboard implements OnInit {
  auth = inject(AuthService);
  private api = inject(ApiService);

  requests = signal<ServiceRequest[]>([]);
  isEmployee = computed(() => this.auth.hasAnyRole(['MAKER', 'CHECKER']));
  roleLabel = computed(() => ROLE_LABELS[this.auth.user()!.role]);
  shortcuts = computed(() => MENU.filter((m) => m.path !== '/dashboard' && m.roles.includes(this.auth.user()!.role)));
  waitingForMe = computed(
    () => this.requests().filter((r) => r.status === 'PENDING_APPROVAL' && r.assignee === this.auth.user()?.username).length,
  );

  ngOnInit() {
    if (this.isEmployee()) {
      this.api.getRequests(undefined, 0, 100).subscribe((page) => this.requests.set(page.content));
    }
  }

  /** Counts only the requests I created (the list also has the ones assigned to me). */
  count(status: string): number {
    const me = this.auth.user()?.username;
    return this.requests().filter((r) => r.status === status && r.createdBy === me).length;
  }
}
