import {Component} from '@angular/core';

@Component({
  selector: 'app-forbidden',
  template: `
    <div class="p-3">
      <div class="alert alert-warning">Votre rôle ne permet pas d'accéder à cette page.</div>
    </div>
  `,
})
export class Forbidden {
}
