import { Component, OnInit, inject, signal } from '@angular/core';
import { DatePipe } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { ApiService, errorMessage } from '../core/api.service';
import { Role, User } from '../core/models';
import { ROLE_LABELS } from '../core/menu';

/** SUPERVISOR only: list users, add a user, change role, activate / deactivate. */
@Component({
  selector: 'app-users',
  imports: [DatePipe, FormsModule],
  template: `
    <h2>Users</h2>

    <form class="card row" (ngSubmit)="create()">
      <input name="username" placeholder="Username" [(ngModel)]="form.username" required />
      <input name="fullName" placeholder="Full name" [(ngModel)]="form.fullName" required />
      <input name="password" type="password" placeholder="Password (min 8)" [(ngModel)]="form.password" required />
      <select name="role" [(ngModel)]="form.role">
        @for (r of roles; track r) { <option [value]="r">{{ roleLabels[r] }}</option> }
      </select>
      <button type="submit">Add user</button>
    </form>
    @if (error()) { <p class="error">{{ error() }}</p> }

    <table class="table">
      <thead><tr><th>Username</th><th>Full name</th><th>Role</th><th>Active</th><th>Created</th><th></th></tr></thead>
      <tbody>
        @for (u of users(); track u.id) {
          <tr>
            <td>{{ u.username }}</td>
            <td>{{ u.fullName }}</td>
            <td>
              <select [ngModel]="u.role" (ngModelChange)="changeRole(u, $event)">
                @for (r of roles; track r) { <option [value]="r">{{ r }}</option> }
              </select>
            </td>
            <td>{{ u.active ? 'Yes' : 'No' }}</td>
            <td>{{ u.createdAt | date: 'short' }}</td>
            <td>
              <button class="secondary" (click)="toggleActive(u)">{{ u.active ? 'Deactivate' : 'Activate' }}</button>
            </td>
          </tr>
        }
      </tbody>
    </table>
  `,
})
export class Users implements OnInit {
  private api = inject(ApiService);
  roles: Role[] = ['MAKER', 'CHECKER', 'SUPERVISOR'];
  roleLabels = ROLE_LABELS;
  users = signal<User[]>([]);
  error = signal('');
  form = { username: '', fullName: '', password: '', role: 'MAKER' as Role };

  ngOnInit() {
    this.load();
  }

  load() {
    this.api.getUsers().subscribe({
      next: (page) => this.users.set(page.content),
      error: (err) => this.error.set(errorMessage(err)),
    });
  }

  create() {
    this.error.set('');
    this.api.createUser(this.form).subscribe({
      next: () => {
        this.form = { username: '', fullName: '', password: '', role: 'MAKER' };
        this.load();
      },
      error: (err) => this.error.set(errorMessage(err)),
    });
  }

  changeRole(user: User, role: Role) {
    this.api.updateUser(user.id, { role }).subscribe({
      next: () => this.load(),
      error: (err) => this.error.set(errorMessage(err)),
    });
  }

  toggleActive(user: User) {
    this.api.updateUser(user.id, { active: !user.active }).subscribe({
      next: () => this.load(),
      error: (err) => this.error.set(errorMessage(err)),
    });
  }
}
