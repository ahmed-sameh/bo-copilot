import { Role } from './models';

export interface MenuItem {
  label: string;
  path: string;
  roles: Role[];
}

const ALL: Role[] = ['MAKER', 'CHECKER', 'SUPERVISOR'];
const EMPLOYEES: Role[] = ['MAKER', 'CHECKER']; // CHECKER inherits MAKER in the backend

/**
 * One place that says which role sees which screen.
 * app.routes.ts uses the same role lists, so the sidebar and the guards always agree.
 */
export const MENU: MenuItem[] = [
  { label: 'Dashboard', path: '/dashboard', roles: ALL },
  { label: 'Ask Copilot', path: '/copilot', roles: ALL },
  { label: 'My Copilot History', path: '/copilot/history', roles: ALL },
  { label: 'Knowledge Base', path: '/documents', roles: ['SUPERVISOR'] },
  { label: 'My Requests', path: '/requests', roles: EMPLOYEES },
  { label: 'Assigned to Me', path: '/requests/assigned', roles: ['CHECKER'] },
  { label: 'New Request', path: '/requests/new', roles: EMPLOYEES },
  { label: 'Approval Queue', path: '/approvals', roles: ['CHECKER'] },
  { label: 'All Requests', path: '/requests/all', roles: ['SUPERVISOR'] },
  // MAKER / CHECKER open the audit trail of one request from the "Audit trail" column instead
  { label: 'Audit Log', path: '/audit', roles: ['SUPERVISOR'] },
  { label: 'Users', path: '/users', roles: ['SUPERVISOR'] },
  { label: 'AI Usage & Cost', path: '/copilot/runs', roles: ['SUPERVISOR'] },
];

export const ROLE_LABELS: Record<Role, string> = {
  MAKER: 'Branch Employee (Maker)',
  CHECKER: 'Checker (Approver)',
  SUPERVISOR: 'Supervisor',
};

export { ALL, EMPLOYEES };
