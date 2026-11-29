import { Pipe, PipeTransform } from '@angular/core';
import { marked } from 'marked';

/**
 * Turns the copilot's Markdown answer into HTML: {{ text | markdown }} with [innerHTML].
 * Angular sanitizes [innerHTML] automatically, so a script inside an answer can never run.
 * Source marks like [2] become small badges that match the source chips under the answer.
 */
@Pipe({ name: 'markdown' })
export class MarkdownPipe implements PipeTransform {
  transform(text: string | null | undefined): string {
    if (!text) return '';
    const withBadges = text.replace(/\[(\d+)\]/g, '<sup class="cite">$1</sup>');
    return marked.parse(withBadges, { async: false, breaks: true }) as string;
  }
}
