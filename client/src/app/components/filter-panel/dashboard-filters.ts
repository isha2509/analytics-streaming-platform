import { BreakdownBy } from '../../api-utils/endpoints/click-to-basket.api';

export interface DashboardFilters {
  userId: string;
  campaignId: string;
  breakdownBy: BreakdownBy;
}

// The dashboard is always live: it sends no from/to, so the server's default window for the
// breakdown applies and moves with the clock.
export const DEFAULT_FILTERS: DashboardFilters = {
  userId: 'brand-user',
  campaignId: 'amazon-product',
  breakdownBy: 'minute',
};
