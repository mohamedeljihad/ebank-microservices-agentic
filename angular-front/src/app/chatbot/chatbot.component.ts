import { Component, inject } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { marked } from 'marked';
import { EbankService } from '../services/ebank.service';

interface Message { from: 'user' | 'agent'; text: string; html?: string; }

/** Chat avec l'agent E-Bank ; ses réponses Markdown (tableaux) sont rendues en HTML. */
@Component({
  selector: 'app-chatbot',
  imports: [FormsModule],
  template: `
    <h2 class="mb-3">Chatbot E-Bank</h2>
    <div class="mb-3 d-flex flex-wrap gap-2">
      @for (s of suggestions; track s) {
        <button type="button" class="btn btn-outline-secondary btn-sm" (click)="send(s)" [disabled]="loading">{{ s }}</button>
      }
    </div>
    <div class="card"><div class="card-body chat-box d-flex flex-column gap-2">
      @for (m of messages; track $index) {
        @if (m.from === 'user') { <div class="msg msg-user">{{ m.text }}</div> }
        @else { <div class="msg msg-agent" [innerHTML]="m.html"></div> }
      }
      @if (loading) { <div class="msg msg-agent text-muted">L'agent réfléchit…</div> }
    </div></div>
    <form class="input-group mt-3" (ngSubmit)="send(question)">
      <input class="form-control" name="question" [(ngModel)]="question" placeholder="Votre question" autocomplete="off">
      <button class="btn btn-primary" type="submit" [disabled]="loading || !question.trim()">Envoyer</button>
    </form>
  `
})
export class ChatbotComponent {
  private api = inject(EbankService);
  private conversationId = 'web-' + Math.random().toString(36).slice(2);
  suggestions = [
    'Liste les comptes d\u2019Imane',
    'Quel est le solde total de Yassine ?',
    'Quel est le taux du compte épargne et les frais de tenue du compte courant ?',
    'Imane peut-elle retirer 6 000 MAD aujourd\u2019hui ?'
  ];
  messages: Message[] = [];
  question = '';
  loading = false;

  send(text: string): void {
    const q = text.trim();
    if (!q || this.loading) return;
    this.messages.push({ from: 'user', text: q });
    this.question = '';
    this.loading = true;
    this.api.ask(q, this.conversationId).subscribe({
      next: answer => {
        this.messages.push({ from: 'agent', text: answer, html: marked.parse(answer, { async: false }) as string });
        this.loading = false;
      },
      error: () => {
        this.messages.push({ from: 'agent', text: '', html: 'Agent injoignable.' });
        this.loading = false;
      }
    });
  }
}
