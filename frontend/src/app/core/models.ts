// Types that match the JSON returned by the backend services.

export type Role = 'MAKER' | 'CHECKER' | 'SUPERVISOR';

export type RequestStatus = 'DRAFT' | 'PENDING_APPROVAL' | 'APPROVED' | 'REJECTED' | 'EXECUTED';

export type RequestCategory = 'CARD_SERVICE_INQUIRY' | 'ACCOUNT_SERVICE_INQUIRY' | 'LOAN_SERVICE_INQUIRY';

/** Most services wrap their data in common-lib's ApiResponse. */
export interface ApiResponse<T> {
  success: boolean;
  message: string;
  total?: number;
  data: T;
  statusCode: number;
}

/** Spring Data Page (only the fields we use). */
export interface Page<T> {
  content: T[];
  totalElements: number;
  totalPages: number;
  number: number;
}

// ---------- auth-service ----------
export interface LoginResponse {
  accessToken: string;
  tokenType: string;
  expiresIn: number;
}

/** What we read from the JWT payload (claims: sub, userId, role, exp). */
export interface CurrentUser {
  username: string;
  userId: number;
  role: Role;
  exp: number;
}

export interface User {
  id: number;
  username: string;
  fullName: string;
  role: Role;
  active: boolean;
  createdAt: string;
}

// ---------- request-service ----------
export interface ServiceRequest {
  id: string;
  category: RequestCategory;
  createdBy: string;
  assignee: string | null;
  status: RequestStatus;
  createdAt: string;
  updatedAt: string;
  submittedAt: string | null;
  nid: string;
  accountNumber: number | null;
  customerName: string | null;
  commercialRegisterNumber: number | null;
}

/** Body for POST /api/requests and PUT /api/requests/{id}. */
export interface RequestBody {
  category: RequestCategory;
  status?: RequestStatus;
  nid: string;
  accountNumber?: number | null;
  customerName?: string | null;
  commercialRegisterNumber?: number | null;
}

export interface AuditEntry {
  id: number;
  requestId: string;
  userName: string;
  userId: string;
  action: string;
  issuedTime: string;
  requestDetails?: RequestSnapshot | null;   // the request fields at the time of this action
}

/** Request fields saved by request-service with every audit event (nid, accountNumber, ...). */
export type RequestSnapshot = Record<string, string | number | null>;

// ---------- knowledge-service ----------
export interface KnowledgeDocument {
  id: number;
  title: string;
  fileName: string;
  format: string;
  version: number;
  chunkCount: number;
  removedLines: number;
  ingestedAt: string;
  duplicate: boolean;
}

// ---------- copilot-service ----------
export interface Citation {
  number: number;
  documentTitle: string;
  fileName: string;
  section: string | null;
  pageNumber: number | null;
  chunkId: number;
}

export interface RequestDraft {
  category: string | null;
  nid: string | null;
  accountNumber: number | null;
  customerName: string | null;
  commercialRegisterNumber: number | null;
  summary: string | null;
  missingFields: string[] | null;
  requestId: string | null;
}

/** One earlier chat message sent back to the copilot as memory. */
export interface ChatTurn {
  role: 'user' | 'assistant';
  text: string;
}

export interface CopilotResponse {
  runId: string;
  mode: 'ASK' | 'ASSIST' | 'FALLBACK';
  refused: boolean;
  answer?: string;
  refusalReason?: string;
  citations?: Citation[];
  missingInformation?: string[];
  requestDraft?: RequestDraft;
}

export interface CopilotRun {
  runId: string;
  correlationId: string | null;
  username: string;
  mode: string;
  question: string;
  outcome: string;
  promptTokens: number;
  completionTokens: number;
  llmCalls: number;
  estimatedCostUsd: number;
  durationMs: number;
  steps: string;
  createdAt: string;
}

// Labels shown in the UI
export const CATEGORY_LABELS: Record<RequestCategory, string> = {
  CARD_SERVICE_INQUIRY: 'Card service inquiry',
  ACCOUNT_SERVICE_INQUIRY: 'Account service inquiry',
  LOAN_SERVICE_INQUIRY: 'Loan service inquiry',
};
