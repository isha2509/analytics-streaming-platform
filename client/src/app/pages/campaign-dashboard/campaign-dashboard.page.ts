import { Component, inject } from '@angular/core';
import { AdConversionRateGridComponent } from '../../components/ad-conversion-rate-grid/ad-conversion-rate-grid.component';
import { ConversionSummaryComponent } from '../../components/conversion-summary/conversion-summary.component';
import { FilterPanelComponent } from '../../components/filter-panel/filter-panel.component';
import { CampaignDashboardViewModel } from './campaign-dashboard.view-model';

@Component({
  selector: 'app-campaign-dashboard',
  imports: [FilterPanelComponent, ConversionSummaryComponent, AdConversionRateGridComponent],
  providers: [CampaignDashboardViewModel],
  templateUrl: './campaign-dashboard.page.html',
  styleUrl: './campaign-dashboard.page.css',
})
export class CampaignDashboardPage {
  protected readonly vm = inject(CampaignDashboardViewModel);
}
