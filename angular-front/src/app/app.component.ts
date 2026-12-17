import { Component } from '@angular/core';
import { RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';

@Component({
  selector: 'app-root',
  imports: [RouterOutlet, RouterLink, RouterLinkActive],
  template: `
    <nav class="navbar navbar-expand navbar-dark bg-dark px-3">
      <span class="navbar-brand fw-bold">E-Bank</span>
      <div class="navbar-nav">
        <a class="nav-link" routerLink="/customers" routerLinkActive="active">Clients</a>
        <a class="nav-link" routerLink="/accounts" routerLinkActive="active">Comptes</a>
        <a class="nav-link" routerLink="/chatbot" routerLinkActive="active">Chatbot</a>
      </div>
    </nav>
    <main class="container py-4"><router-outlet /></main>
  `
})
export class AppComponent {}
