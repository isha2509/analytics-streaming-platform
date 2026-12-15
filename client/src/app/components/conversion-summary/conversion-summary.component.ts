import { DecimalPipe } from '@angular/common';
import { Component, input } from '@angular/core';

@Component({
  selector: 'app-conversion-summary',
  imports: [DecimalPipe],
  templateUrl: './conversion-summary.component.html',
  styleUrl: './conversion-summary.component.css',
})
export class ConversionSummaryComponent {
  readonly clickToBasket = input<number | null>(null);
}
