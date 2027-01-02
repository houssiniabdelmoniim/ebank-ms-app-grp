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

})
