import { DatePipe, DecimalPipe, PercentPipe } from '@angular/common';
import { Component, computed, input } from '@angular/core';
import { BreakdownBy, ClickToBasketRow } from '../../api-utils/endpoints/click-to-basket.api';

@Component({
  selector: 'app-ad-conversion-rate-grid',
  imports: [DatePipe, DecimalPipe, PercentPipe],
  templateUrl: './ad-conversion-rate-grid.component.html',
  styleUrl: './ad-conversion-rate-grid.component.css',
})
export class AdConversionRateGridComponent {
  readonly rows = input.required<ClickToBasketRow[]>();
  readonly breakdownBy = input.required<BreakdownBy>();
  readonly resultCount = input(0);
  readonly lastUpdated = input<Date | null>(null);
  readonly loading = input(false);
  readonly stale = input(false);

  private readonly bucketFormats: Record<BreakdownBy, string> = {
    minute: 'MMM d, HH:mm',
    hour: 'MMM d, HH:00',
    day: 'MMM d, y',
  };

  protected readonly bucketFormat = computed(() => this.bucketFormats[this.breakdownBy()]);
}
