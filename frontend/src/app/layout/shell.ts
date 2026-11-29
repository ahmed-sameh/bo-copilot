import { Component, computed, inject } from '@angular/core';
import { RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import { AuthService } from '../core/auth.service';
import { MENU, ROLE_LABELS } from '../core/menu';

/** The page frame after login: sidebar (filtered by role) + top bar + the current screen. */
@Component({
  selector: 'app-shell',
  imports: [RouterOutlet, RouterLink, RouterLinkActive],
  template: `
    <div class="shell">
      <aside class="sidebar">
        <div class="brand">BO Copilot</div>
        <nav>
          @for (item of menu(); track item.path) {
            <a [routerLink]="item.path" routerLinkActive="active" [routerLinkActiveOptions]="{ exact: true }">
              {{ item.label }}
            </a>
          }
        </nav>
      </aside>
      <div class="main">
        <header class="topbar">
          <span>{{ auth.user()?.username }} · <b>{{ roleLabel() }}</b></span>
          <button class="secondary" (click)="auth.logout()">Logout</button>
        </header>
        <main class="content">
          <router-outlet />
        </main>
      </div>
    </div>
  `,
})
export class Shell {
  auth = inject(AuthService);

  menu = computed(() => {
    const role = this.auth.user()?.role;
    return MENU.filter((item) => role && item.roles.includes(role));
  });

  roleLabel = computed(() => {
    const role = this.auth.user()?.role;
    return role ? ROLE_LABELS[role] : '';
  });
}
