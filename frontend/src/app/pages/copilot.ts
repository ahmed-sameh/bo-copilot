import { Component, ElementRef, OnDestroy, computed, inject, signal, viewChild } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { ApiService, errorMessage } from '../core/api.service';
import { AuthService } from '../core/auth.service';
import { MarkdownPipe } from '../core/markdown.pipe';
import { ChatTurn, CopilotResponse } from '../core/models';

/** One line in the conversation: what the employee asked, or what the copilot answered. */
interface ChatMessage {
  role: 'user' | 'assistant';
  text: string;
  response?: CopilotResponse; // only for assistant messages
  error?: string;
}

/**
 * Chat screen for the AI copilot.
 * The backend has no conversation memory, so in Assist mode the screen sends the last messages
 * with every question (history). That way "make another one with nid X" reuses the previous request.
 * - Quick mode   -> POST /api/copilot/ask    (retrieve + grounded answer)
 * - Assist mode  -> POST /api/copilot/assist (same answer, can also prepare a request DRAFT)
 */
@Component({
  selector: 'app-copilot',
  imports: [FormsModule, RouterLink, MarkdownPipe],
  templateUrl: './copilot.html',
  styleUrl: './copilot.css',
})
export class Copilot implements OnDestroy {
  private api = inject(ApiService);
  private auth = inject(AuthService);
  private scroller = viewChild<ElementRef<HTMLElement>>('scroller');
  private input = viewChild<ElementRef<HTMLTextAreaElement>>('input');

  messages = signal<ChatMessage[]>([]);
  loading = signal(false);
  copiedIndex = signal<number | null>(null);
  // typewriter effect: which message is being typed, and how much of it is visible so far
  typingIndex = signal<number | null>(null);
  typedText = signal('');
  private typingTimer: ReturnType<typeof setInterval> | null = null;
  question = '';
  mode: 'ask' | 'assist' = 'ask';
  prepareRequest = false;

  firstName = computed(() => this.auth.user()?.username ?? '');
  // the supervisor does not create requests (SUPERVISOR does not inherit MAKER)
  canPrepareRequest = computed(() => this.auth.hasAnyRole(['MAKER', 'CHECKER']));

  suggestions = [
    'What documents does a customer need to open a savings account?',
    'A customer lost their debit card. What should I do?',
    'What are the fees for issuing a bank statement?',
    'Who can apply for a personal loan?',
  ];

  ngOnDestroy() {
    this.finishTyping();
  }

  /** Enter sends, Shift+Enter adds a new line. */
  onKeydown(event: KeyboardEvent) {
    if (event.key === 'Enter' && !event.shiftKey) {
      event.preventDefault();
      this.send();
    }
  }

  /** The text box grows with the text, up to a max height (set in CSS). */
  autoGrow() {
    const el = this.input()?.nativeElement;
    if (!el) return;
    el.style.height = 'auto';
    el.style.height = el.scrollHeight + 'px';
  }

  useSuggestion(text: string) {
    this.question = text;
    this.send();
  }

  send() {
    const question = this.question.trim();
    if (!question || this.loading() || this.typingIndex() !== null) return;

    const history = this.buildHistory(); // taken before the new question is added
    this.messages.update((list) => [...list, { role: 'user', text: question }]);
    this.question = '';
    this.loading.set(true);
    setTimeout(() => this.autoGrow());
    this.scrollToBottom();

    const call =
      this.mode === 'ask'
        ? this.api.ask(question)
        : this.api.assist(question, this.prepareRequest && this.canPrepareRequest(), history);

    call.subscribe({
      next: (res) => this.addAnswer({ role: 'assistant', text: res.answer ?? '', response: res }),
      error: (err) => this.addAnswer({ role: 'assistant', text: '', error: errorMessage(err) }),
    });
  }

  /**
   * The last 6 messages as plain text for the copilot's memory.
   * For a request draft we add its fields, so the model can see what was prepared before.
   */
  private buildHistory(): ChatTurn[] {
    return this.messages()
      .filter((m) => !m.error)
      .slice(-6)
      .map((m) => {
        let text = m.text || m.response?.refusalReason || '';
        const d = m.response?.requestDraft;
        if (d) {
          text += ` [Request draft: category=${d.category}, nid=${d.nid}, accountNumber=${d.accountNumber},`
            + ` customerName=${d.customerName}, commercialRegisterNumber=${d.commercialRegisterNumber}]`;
        }
        return { role: m.role, text };
      });
  }

  copy(message: ChatMessage, index: number) {
    navigator.clipboard.writeText(message.text);
    this.copiedIndex.set(index);
    setTimeout(() => this.copiedIndex.set(null), 1500);
  }

  newChat() {
    this.finishTyping();
    this.messages.set([]);
  }

  /** The text to show for a message: the typed part while it is being typed, else the full text. */
  visibleText(message: ChatMessage, index: number): string {
    return index === this.typingIndex() ? this.typedText() : message.text;
  }

  /**
   * Shows the answer a few characters at a time, like a person typing.
   * The backend sends the full answer at once (it must check the citations first),
   * so the effect is done here. Speed: CHARS_PER_TICK characters every TICK_MS milliseconds
   * (2 chars / 30 ms = about 65 characters per second). Change the two constants to tune it.
   */
  private typeOut(index: number, fullText: string) {
    const CHARS_PER_TICK = 2;
    const TICK_MS = 30;
    let shown = 0;
    this.typingIndex.set(index);
    this.typedText.set('');
    this.typingTimer = setInterval(() => {
      shown += CHARS_PER_TICK;
      this.typedText.set(fullText.slice(0, shown));
      if (shown % (CHARS_PER_TICK * 20) === 0) this.scrollToBottom();
      if (shown >= fullText.length) this.finishTyping();
    }, TICK_MS);
  }

  /** Stops the effect and shows the whole answer (also used by the "Skip" button). */
  finishTyping() {
    if (this.typingTimer) clearInterval(this.typingTimer);
    this.typingTimer = null;
    this.typingIndex.set(null);
    this.scrollToBottom();
  }

  private addAnswer(message: ChatMessage) {
    this.messages.update((list) => [...list, message]);
    this.loading.set(false);
    if (message.text && !message.response?.refused) {
      this.typeOut(this.messages().length - 1, message.text);
    }
    this.scrollToBottom();
    setTimeout(() => this.input()?.nativeElement.focus());
  }

  private scrollToBottom() {
    setTimeout(() => {
      const el = this.scroller()?.nativeElement;
      if (el) el.scrollTo({ top: el.scrollHeight, behavior: 'smooth' });
    });
  }
}
