import { Injectable, inject } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Observable, map } from 'rxjs';
import { environment } from '../../environments/environment';
import {
  ApiResponse, AuditEntry, ChatTurn, CopilotResponse, CopilotRun, KnowledgeDocument, Page,
  RequestBody, RequestStatus, Role, ServiceRequest, User,
} from './models';

/**
 * All backend calls in one service. Every URL starts with environment.apiUrl,
 * the api-gateway on http://localhost:8080.
 */
@Injectable({ providedIn: 'root' })
export class ApiService {
  private http = inject(HttpClient);
  private api = environment.apiUrl;

  // ---------- requests (request-service) ----------
  /** Requests I created, plus requests assigned to me as checker. */
  getRequests(status?: RequestStatus, page = 0, size = 20): Observable<Page<ServiceRequest>> {
    let params = new HttpParams().set('page', page).set('size', size);
    if (status) params = params.set('status', status);
    return this.http
      .get<ApiResponse<Page<ServiceRequest>>>(`${this.api}/api/requests`, { params })
      .pipe(map((r) => r.data));
  }

  /**
   * One page of requests, paginated by the backend:
   * 'all' = every request (SUPERVISOR), 'mine' = I created (MAKER, CHECKER), 'assigned' = assigned to me (CHECKER).
   */
  getRequestsPage(scope: 'all' | 'mine' | 'assigned', status?: RequestStatus, page = 0, size = 10): Observable<Page<ServiceRequest>> {
    let params = new HttpParams().set('page', page).set('size', size);
    if (status) params = params.set('status', status);
    return this.http
      .get<ApiResponse<Page<ServiceRequest>>>(`${this.api}/api/requests/${scope}`, { params })
      .pipe(map((r) => r.data));
  }

  getRequest(id: string): Observable<ServiceRequest> {
    return this.http.get<ApiResponse<ServiceRequest>>(`${this.api}/api/requests/${id}`).pipe(map((r) => r.data));
  }

  createRequest(body: RequestBody): Observable<ServiceRequest> {
    return this.http.post<ApiResponse<ServiceRequest>>(`${this.api}/api/requests`, body).pipe(map((r) => r.data));
  }

  /** Used to edit a request and also to approve / reject it (by sending a new status). */
  updateRequest(id: string, body: RequestBody): Observable<ServiceRequest> {
    return this.http.put<ApiResponse<ServiceRequest>>(`${this.api}/api/requests/${id}`, body).pipe(map((r) => r.data));
  }

  getAuditLog(requestId?: string, userId?: string): Observable<AuditEntry[]> {
    let params = new HttpParams();
    if (requestId) params = params.set('requestId', requestId);
    if (userId) params = params.set('userId', userId);
    return this.http.get<AuditEntry[]>(`${this.api}/api/audit-log`, { params });
  }

  // ---------- copilot (copilot-service) ----------
  ask(question: string): Observable<CopilotResponse> {
    return this.http
      .post<ApiResponse<CopilotResponse>>(`${this.api}/api/copilot/ask`, { question, prepareRequest: false })
      .pipe(map((r) => r.data));
  }

  /** history = the last chat messages, so the copilot remembers the conversation (the backend keeps none). */
  assist(question: string, prepareRequest: boolean, history: ChatTurn[] = []): Observable<CopilotResponse> {
    return this.http
      .post<ApiResponse<CopilotResponse>>(`${this.api}/api/copilot/assist`, { question, prepareRequest, history })
      .pipe(map((r) => r.data));
  }

  myRuns(): Observable<CopilotRun[]> {
    return this.http.get<ApiResponse<CopilotRun[]>>(`${this.api}/api/copilot/runs/me`).pipe(map((r) => r.data));
  }

  allRuns(): Observable<CopilotRun[]> {
    return this.http.get<ApiResponse<CopilotRun[]>>(`${this.api}/api/copilot/runs`).pipe(map((r) => r.data));
  }

  // ---------- documents (knowledge-service) ----------
  getDocuments(): Observable<KnowledgeDocument[]> {
    return this.http.get<ApiResponse<KnowledgeDocument[]>>(`${this.api}/api/documents`).pipe(map((r) => r.data));
  }

  uploadDocument(file: File, title: string): Observable<ApiResponse<KnowledgeDocument>> {
    const form = new FormData();
    form.append('file', file);
    if (title) form.append('title', title);
    return this.http.post<ApiResponse<KnowledgeDocument>>(`${this.api}/api/documents`, form);
  }

  // ---------- users (auth-service, SUPERVISOR only) ----------
  getUsers(role?: Role, page = 0, size = 50): Observable<Page<User>> {
    let params = new HttpParams().set('page', page).set('size', size);
    if (role) params = params.set('role', role);
    return this.http.get<Page<User>>(`${this.api}/api/users`, { params });
  }

  createUser(body: { username: string; fullName: string; password: string; role: Role }): Observable<User> {
    return this.http.post<User>(`${this.api}/api/users`, body);
  }

  updateUser(id: number, body: { fullName?: string; role?: Role; active?: boolean }): Observable<User> {
    return this.http.patch<User>(`${this.api}/api/users/${id}`, body);
  }
}

/** Turns an HTTP error into one readable line for the screen. */
export function errorMessage(err: any): string {
  if (err?.status === 0) return 'Cannot reach the server. Is the api-gateway running on port 8080?';
  if (err?.status === 403) return 'You are not allowed to do this (403).';
  const body = err?.error;
  if (body?.message) return body.message;
  if (typeof body === 'string' && body) return body;
  return `Request failed (${err?.status ?? 'unknown'})`;
}
