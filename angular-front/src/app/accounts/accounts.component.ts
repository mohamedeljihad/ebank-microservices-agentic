import { Component, OnInit, inject } from '@angular/core';
import { DecimalPipe } from '@angular/common';
import { BankAccount, EbankService } from '../services/ebank.service';

@Component({
  selector: 'app-accounts',
  imports: [DecimalPipe],
  template: `
    <h2 class="mb-3">Comptes</h2>
    @if (error) { <div class="alert alert-warning">{{ error }}</div> }
    <div class="card mb-3"><div class="card-body">
      <span class="text-muted">Solde total de la banque</span>
      <h3 class="mb-0">{{ total() | number:'1.2-2' }} MAD</h3>
    </div></div>
    <table class="table table-striped bg-white">
      <thead><tr><th>Client</th><th>Type</th><th class="text-end">Solde</th><th>Identifiant</th></tr></thead>
      <tbody>
        @for (a of accounts; track a.accountId) {
          <tr>
            <td>{{ a.customer?.name }}</td>
            <td>{{ a.type === 'SAVING_ACCOUNT' ? 'Épargne' : 'Courant' }}</td>
            <td class="text-end">{{ a.balance | number:'1.2-2' }} {{ a.currency }}</td>
            <td><small class="text-muted">{{ a.accountId }}</small></td>
          </tr>
        }
      </tbody>
    </table>
    <p class="text-muted small">Si customer-service est arrêté, les noms affichent « Not Available » :
      c'est le fallback du circuit breaker.</p>
  `
})
export class AccountsComponent implements OnInit {
  private api = inject(EbankService);
  accounts: BankAccount[] = [];
  error = '';

  ngOnInit(): void {
    this.api.getAccounts().subscribe({
      next: data => this.accounts = data,
      error: () => this.error = 'ebank-service injoignable via la gateway'
    });
  }

  total(): number {
    return this.accounts.reduce((sum, a) => sum + a.balance, 0);
  }
}
