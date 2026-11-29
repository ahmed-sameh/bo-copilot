import { Component, OnInit, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { ApiService, errorMessage } from '../core/api.service';
import { CATEGORY_LABELS, RequestBody, RequestCategory, RequestStatus } from '../core/models';

/**
 * Create a request, or (CHECKER only) "edit and approve".
 * - /requests/new                -> create (backend saves it and sends it to a checker)
 * - /requests/:id/edit?approve=1 -> checker edits and approves in one step
 * A MAKER cannot edit requests (route guard + @PreAuthorize on PUT /api/requests/{id}).
 * The same rules as ServiceRequestValidator are checked here first, so the user sees
 * the error before the call; the backend still validates everything.
 */
@Component({
  selector: 'app-request-form',
  imports: [FormsModule, RouterLink],
  template: `
    <h2>{{ title() }}</h2>
    <form class="card form" (ngSubmit)="save()">
      <label>Category</label>
      <select name="category" [(ngModel)]="body.category">
        @for (c of categories; track c) { <option [value]="c">{{ labels[c] }}</option> }
      </select>

      <label>Customer national ID (14 digits)</label>
      <input name="nid" [(ngModel)]="body.nid" maxlength="14" />

      @if (body.category === 'CARD_SERVICE_INQUIRY' || body.category === 'LOAN_SERVICE_INQUIRY') {
        <label>Account number</label>
        <input name="accountNumber" type="number" [(ngModel)]="body.accountNumber" />
      }
      @if (body.category === 'ACCOUNT_SERVICE_INQUIRY') {
        <label>Customer name</label>
        <input name="customerName" [(ngModel)]="body.customerName" />
      }
      @if (body.category === 'LOAN_SERVICE_INQUIRY') {
        <label>Commercial register number</label>
        <input name="crn" type="number" [(ngModel)]="body.commercialRegisterNumber" />
      }

      @if (error()) { <p class="error">{{ error() }}</p> }
      <div class="row">
        <button type="submit" [disabled]="saving()">{{ approveMode ? 'Save and approve' : 'Save' }}</button>
        <a routerLink="/requests">Cancel</a>
      </div>
    </form>
  `,
})
export class RequestForm implements OnInit {
  private api = inject(ApiService);
  private route = inject(ActivatedRoute);
  private router = inject(Router);

  labels = CATEGORY_LABELS;
  categories = Object.keys(CATEGORY_LABELS) as RequestCategory[];
  id = this.route.snapshot.paramMap.get('id');
  approveMode = this.route.snapshot.queryParamMap.get('approve') === '1';
  currentStatus: RequestStatus = 'DRAFT';
  body: RequestBody = { category: 'CARD_SERVICE_INQUIRY', nid: '', accountNumber: null, customerName: '', commercialRegisterNumber: null };
  saving = signal(false);
  error = signal('');
  title = signal('New service request');

  ngOnInit() {
    if (this.id) {
      this.title.set(this.approveMode ? 'Edit and approve request' : 'Edit request');
      this.api.getRequest(this.id).subscribe((r) => {
        this.currentStatus = r.status;
        this.body = {
          category: r.category,
          nid: r.nid,
          accountNumber: r.accountNumber,
          customerName: r.customerName,
          commercialRegisterNumber: r.commercialRegisterNumber,
        };
      });
    }
  }

  save() {
    const problem = this.validate();
    if (problem) {
      this.error.set(problem);
      return;
    }
    this.saving.set(true);
    this.error.set('');
    const call = this.id
      ? this.api.updateRequest(this.id, { ...this.body, status: this.approveMode ? 'APPROVED' : this.currentStatus })
      : this.api.createRequest(this.body);
    call.subscribe({
      next: (r) => this.router.navigate(['/requests', r.id]),
      error: (err) => {
        this.saving.set(false);
        this.error.set(errorMessage(err));
      },
    });
  }

  private validate(): string | null {
    const b = this.body;
    if (!/^\d{14}$/.test((b.nid ?? '').trim())) return 'National ID must be exactly 14 digits';
    const needsAccount = b.category === 'CARD_SERVICE_INQUIRY' || b.category === 'LOAN_SERVICE_INQUIRY';
    if (needsAccount && !(Number(b.accountNumber) > 0)) return 'Account number must be greater than 0';
    if (b.category === 'ACCOUNT_SERVICE_INQUIRY' && !b.customerName?.trim()) return 'Customer name is required';
    if (b.category === 'LOAN_SERVICE_INQUIRY' && !(Number(b.commercialRegisterNumber) > 0))
      return 'Commercial register number must be greater than 0';
    return null;
  }
}
