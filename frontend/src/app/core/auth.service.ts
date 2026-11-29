import { Injectable, computed, inject, signal } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Router } from '@angular/router';
import { Observable, tap } from 'rxjs';
import { environment } from '../../environments/environment';
import { CurrentUser, LoginResponse, Role } from './models';

const TOKEN_KEY = 'bo_token';

/**
 * Keeps the JWT in localStorage and exposes the logged-in user as a signal.
 * The role comes from the token's "role" claim, the same claim the backend checks.
 */
@Injectable({ providedIn: 'root' })
export class AuthService {
  private http = inject(HttpClient);
  private router = inject(Router);

  readonly user = signal<CurrentUser | null>(this.readUserFromToken(localStorage.getItem(TOKEN_KEY)));
  readonly isLoggedIn = computed(() => this.user() !== null);

  login(username: string, password: string): Observable<LoginResponse> {
    return this.http.post<LoginResponse>(`${environment.apiUrl}/api/auth/login`, { username, password }).pipe(
      tap((res) => {
        localStorage.setItem(TOKEN_KEY, res.accessToken);
        this.user.set(this.readUserFromToken(res.accessToken));
      }),
    );
  }

  logout(): void {
    localStorage.removeItem(TOKEN_KEY);
    this.user.set(null);
    this.router.navigate(['/login']);
  }

  getToken(): string | null {
    return localStorage.getItem(TOKEN_KEY);
  }

  hasAnyRole(roles: Role[]): boolean {
    const user = this.user();
    return user !== null && roles.includes(user.role);
  }

  /** Reads the JWT payload (the middle part). The signature is checked by the backend, not here. */
  private readUserFromToken(token: string | null): CurrentUser | null {
    if (!token) return null;
    try {
      const payload = JSON.parse(atob(token.split('.')[1].replace(/-/g, '+').replace(/_/g, '/')));
      const user: CurrentUser = {
        username: payload.sub,
        userId: payload.userId,
        role: payload.role,
        exp: payload.exp,
      };
      if (user.exp * 1000 < Date.now()) {
        localStorage.removeItem(TOKEN_KEY); // expired
        return null;
      }
      return user;
    } catch {
      return null;
    }
  }
}
