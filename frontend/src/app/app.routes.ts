import { Routes } from '@angular/router';
import { authGuard, roleGuard } from './core/auth.guard';
import { ALL, EMPLOYEES } from './core/menu';
import { Shell } from './layout/shell';
import { Login } from './pages/login';
import { Forbidden } from './pages/forbidden';
import { Dashboard } from './pages/dashboard';
import { Copilot } from './pages/copilot';
import { CopilotRuns } from './pages/copilot-runs';
import { Documents } from './pages/documents';
import { RequestsList } from './pages/requests-list';
import { RequestForm } from './pages/request-form';
import { RequestDetail } from './pages/request-detail';
import { RequestsTable } from './pages/requests-table';
import { AuditLog } from './pages/audit-log';
import { Users } from './pages/users';

/**
 * Every screen and the roles that can open it (same lists as core/menu.ts).
 * roleGuard reads data.roles; the backend checks the role again on every call.
 */
export const routes: Routes = [
  { path: 'login', component: Login },
  {
    path: '',
    component: Shell,
    canActivate: [authGuard],
    canActivateChild: [roleGuard],
    children: [
      { path: 'dashboard', component: Dashboard, data: { roles: ALL } },
      { path: 'copilot', component: Copilot, data: { roles: ALL } },
      { path: 'copilot/history', component: CopilotRuns, data: { roles: ALL } },
      { path: 'copilot/runs', component: CopilotRuns, data: { roles: ['SUPERVISOR'], all: true } },
      { path: 'documents', component: Documents, data: { roles: ['SUPERVISOR'] } },
      { path: 'requests', component: RequestsTable, data: { roles: EMPLOYEES, scope: 'mine' } },
      { path: 'requests/new', component: RequestForm, data: { roles: EMPLOYEES } },
      { path: 'requests/all', component: RequestsTable, data: { roles: ['SUPERVISOR'], scope: 'all' } },
      { path: 'requests/assigned', component: RequestsTable, data: { roles: ['CHECKER'], scope: 'assigned' } },
      { path: 'requests/:id', component: RequestDetail, data: { roles: [...EMPLOYEES, 'SUPERVISOR'] } },
      // only a CHECKER edits a request, and only as "edit and approve" (a MAKER cannot edit)
      { path: 'requests/:id/edit', component: RequestForm, data: { roles: ['CHECKER'] } },
      { path: 'approvals', component: RequestsList, data: { roles: ['CHECKER'], queue: true } },
      { path: 'audit', component: AuditLog, data: { roles: ALL } }, // employees: only via ?requestId= (backend checks it)
      { path: 'users', component: Users, data: { roles: ['SUPERVISOR'] } },
      { path: 'forbidden', component: Forbidden },
      { path: '', redirectTo: 'dashboard', pathMatch: 'full' },
    ],
  },
  { path: '**', redirectTo: 'dashboard' },
];
