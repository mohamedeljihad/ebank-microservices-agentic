import { Injectable, inject } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Observable, map } from 'rxjs';

/** Toutes les requêtes passent par la gateway. */
export const GATEWAY_URL = 'http://localhost:8888';

export interface Customer { id: number; name: string; email: string; }
export interface BankAccount {
  accountId: string; balance: number; currency: string; createdAt: string;
  type: 'CURRENT_ACCOUNT' | 'SAVING_ACCOUNT'; customerId: number; customer?: Customer;
}

@Injectable({ providedIn: 'root' })
export class EbankService {
  private http = inject(HttpClient);

  getCustomers(): Observable<Customer[]> {
    return this.http.get<any>(`${GATEWAY_URL}/api/customers`)
      .pipe(map(page => page._embedded.customers as Customer[]));
  }

  getAccounts(): Observable<BankAccount[]> {
    return this.http.get<BankAccount[]>(`${GATEWAY_URL}/accounts`);
  }

  getCustomerAccounts(customerId: number): Observable<BankAccount[]> {
    return this.http.get<BankAccount[]>(`${GATEWAY_URL}/accounts/customer/${customerId}`);
  }

  ask(query: string, conversationId: string): Observable<string> {
    const params = new HttpParams().set('query', query).set('conversationId', conversationId);
    return this.http.get(`${GATEWAY_URL}/chat`, { params, responseType: 'text' });
  }
}
