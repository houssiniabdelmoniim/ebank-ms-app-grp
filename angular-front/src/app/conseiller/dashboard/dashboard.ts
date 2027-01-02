import { Component, inject, signal } from '@angular/core';
import { DecimalPipe } from '@angular/common';
import { httpResource } from '@angular/common/http';
import { FormsModule } from '@angular/forms';
import { environment } from '../../../environments/environment';
import { RibbonScene } from '../../services/ribbon-scene';

interface CreditStats {
  pending: number;
  accepted: number;
  refused: number;
  averageDelayHours: number;
}
@Component({
  imports: [DecimalPipe, FormsModule],
  selector: 'app-dashboard',
  styles: `
    .page { padding-block: 72px; }
    .filters { display: flex; flex-wrap: wrap; align-items: end; gap: 16px; margin-block: 28px; }
    label { display: grid; gap: 6px; }
    input { min-height: 50px; padding: 0 16px; border: 1px solid var(--eb-line); border-radius: 16px; }
    .stats { display: grid; grid-template-columns: repeat(auto-fit, minmax(200px, 1fr)); gap: 16px; }
    .stats strong { display: block; font-size: 44px; font-weight: 400; }
  `,
})
