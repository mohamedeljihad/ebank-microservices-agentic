import { Component, OnInit, inject } from '@angular/core';
import { DecimalPipe } from '@angular/common';
import { BankAccount, Customer, EbankService } from '../services/ebank.service';

@Component({
  selector: 'app-customers',
  imports: [DecimalPipe],
  template: `
    <h2 class="mb-3">Clients</h2>
    @if (error) { <div class="alert alert-warning">{{ error }}</div> }
    <div class="row g-3">
      <div class="col-md-5">
        <div class="list-group">
          @for (c of customers; track c.id) {
            <button type="button" class="list-group-item list-group-item-action"
                    [class.active]="selected?.id === c.id" (click)="select(c)">
              <b>{{ c.name }}</b><br><small>{{ c.email }}</small>
            </button>
          }
        </div>
      </div>
      <div class="col-md-7">
        @if (selected) {
          <div class="card">
            <div class="card-header">Comptes de {{ selected.name }}</div>
            <table class="table mb-0">
              <thead><tr><th>Type</th><th class="text-end">Solde</th><th>Ouvert le</th></tr></thead>
              <tbody>
                @for (a of accounts; track a.accountId) {
                  <tr>
                    <td>{{ a.type === 'SAVING_ACCOUNT' ? 'Épargne' : 'Courant' }}</td>
                    <td class="text-end">{{ a.balance | number:'1.2-2' }} {{ a.currency }}</td>
                    <td>{{ a.createdAt }}</td>
                  </tr>
                }
              </tbody>
            </table>
          </div>
        } @else {
          <p class="text-muted">Choisissez un client pour voir ses comptes.</p>
        }
      </div>
    </div>
  `
})
export class CustomersComponent implements OnInit {
  private api = inject(EbankService);
  customers: Customer[] = [];
  accounts: BankAccount[] = [];
  selected?: Customer;
  error = '';

  ngOnInit(): void {
    this.api.getCustomers().subscribe({
      next: data => this.customers = data,
      error: () => this.error = 'customer-service injoignable via la gateway'
    });
  }

  select(customer: Customer): void {
    this.selected = customer;
    this.api.getCustomerAccounts(customer.id).subscribe(data => this.accounts = data);
  }
}
