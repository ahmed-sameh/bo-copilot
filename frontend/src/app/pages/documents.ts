import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { DatePipe } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { ApiService, errorMessage } from '../core/api.service';
import { AuthService } from '../core/auth.service';
import { KnowledgeDocument } from '../core/models';

/** Everyone can see the knowledge base. Only the SUPERVISOR sees the upload form (backend enforces it too). */
@Component({
  selector: 'app-documents',
  imports: [DatePipe, FormsModule],
  template: `
    <h2>Knowledge Base</h2>
    <p class="muted">The approved documents the copilot answers from.</p>

    @if (isSupervisor()) {
      <div class="card">
        <h3>Upload a document (.pdf or .md)</h3>
        <div class="row">
          <input type="file" accept=".pdf,.md" (change)="onFile($event)" />
          <input placeholder="Title (optional)" [(ngModel)]="title" />
          <button (click)="upload()" [disabled]="!file || uploading()">
            {{ uploading() ? 'Ingesting...' : 'Upload' }}
          </button>
        </div>
        @if (uploadMessage()) { <p class="success">{{ uploadMessage() }}</p> }
      </div>
    }
    @if (error()) { <p class="error">{{ error() }}</p> }

    <table class="table">
      <thead>
        <tr><th>#</th><th>Title</th><th>File</th><th>Format</th><th>Version</th><th>Chunks</th><th>Removed lines</th><th>Ingested</th></tr>
      </thead>
      <tbody>
        @for (d of documents(); track d.id) {
          <tr>
            <td>{{ d.id }}</td><td>{{ d.title }}</td><td>{{ d.fileName }}</td><td>{{ d.format }}</td>
            <td>v{{ d.version }}</td><td>{{ d.chunkCount }}</td><td>{{ d.removedLines }}</td>
            <td>{{ d.ingestedAt | date: 'short' }}</td>
          </tr>
        } @empty {
          <tr><td colspan="8" class="muted">No documents yet.</td></tr>
        }
      </tbody>
    </table>
  `,
})
export class Documents implements OnInit {
  private api = inject(ApiService);
  private auth = inject(AuthService);

  documents = signal<KnowledgeDocument[]>([]);
  error = signal('');
  uploading = signal(false);
  uploadMessage = signal('');
  isSupervisor = computed(() => this.auth.user()?.role === 'SUPERVISOR');
  file: File | null = null;
  title = '';

  ngOnInit() {
    this.load();
  }

  load() {
    this.api.getDocuments().subscribe({
      next: (docs) => this.documents.set(docs),
      error: (err) => this.error.set(errorMessage(err)),
    });
  }

  onFile(event: Event) {
    this.file = (event.target as HTMLInputElement).files?.[0] ?? null;
  }

  upload() {
    if (!this.file) return;
    this.uploading.set(true);
    this.error.set('');
    this.uploadMessage.set('');
    this.api.uploadDocument(this.file, this.title).subscribe({
      next: (res) => {
        this.uploading.set(false);
        this.uploadMessage.set(`${res.message}: ${res.data.title} (${res.data.chunkCount} chunks)`);
        this.title = '';
        this.load();
      },
      error: (err) => {
        this.uploading.set(false);
        this.error.set(errorMessage(err));
      },
    });
  }
}
