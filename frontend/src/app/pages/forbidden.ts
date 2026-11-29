import { Component } from '@angular/core';
import { RouterLink } from '@angular/router';

@Component({
  selector: 'app-forbidden',
  imports: [RouterLink],
  template: `
    <div class="card">
      <h2>Access denied</h2>
      <p>Your role cannot open this screen.</p>
      <a routerLink="/dashboard">Back to dashboard</a>
    </div>
  `,
})
export class Forbidden {}
