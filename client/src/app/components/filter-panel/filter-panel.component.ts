import { Component, input, output } from '@angular/core';
import { BreakdownBy } from '../../api-utils/endpoints/click-to-basket.api';
import { DemoUser } from '../../config/demo-users';
import { DashboardFilters } from './dashboard-filters';

@Component({
  selector: 'app-filter-panel',
  templateUrl: './filter-panel.component.html',
  styleUrl: './filter-panel.component.css',
})
export class FilterPanelComponent {
  readonly filters = input.required<DashboardFilters>();
  readonly users = input.required<DemoUser[]>();
  readonly campaigns = input.required<string[]>();
  readonly filtersChange = output<DashboardFilters>();

  protected readonly breakdowns: BreakdownBy[] = ['minute', 'hour', 'day'];
  // The server's default window for each breakdown.
  protected readonly liveWindows: Record<BreakdownBy, string> = {
    minute: 'last 60 minutes',
    hour: 'last 24 hours',
    day: 'last 30 days',
  };

  protected update(change: Partial<DashboardFilters>): void {
    this.filtersChange.emit({ ...this.filters(), ...change });
  }

  protected valueOf(event: Event): string {
    return (event.target as HTMLSelectElement).value;
  }
}
