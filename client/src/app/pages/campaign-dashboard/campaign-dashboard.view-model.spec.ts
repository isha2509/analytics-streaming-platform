import { TestBed } from '@angular/core/testing';
import { of } from 'rxjs';
import { ApiResponse } from '../../api-utils/api-envelope';
import {
  ClickToBasketApi,
  ClickToBasketResult,
} from '../../api-utils/endpoints/click-to-basket.api';
import { DEFAULT_FILTERS } from '../../components/filter-panel/dashboard-filters';
import { CampaignDashboardViewModel, POLL_EVERY_MS } from './campaign-dashboard.view-model';

const PAGE: ApiResponse<ClickToBasketResult> = {
  metadata: { requestId: 'r-1', appliedFilters: {} },
  resultCount: 2,
  result: {
    summary: { clickToBasket: 7 },
    data: [
      { bucketStart: '2026-12-15T10:00:00Z', clicks: 20, clickToBasket: 4, clickToBasketRate: 0.2 },
      { bucketStart: '2026-12-15T10:01:00Z', clicks: 10, clickToBasket: 3, clickToBasketRate: 0.3 },
    ],
  },
  nextCursor: null,
};

describe('CampaignDashboardViewModel', () => {
  let api: { get: ReturnType<typeof vi.fn>; ingest: ReturnType<typeof vi.fn> };
  let vm: CampaignDashboardViewModel;

  beforeEach(() => {
    vi.useFakeTimers();
    api = {
      get: vi.fn(() => of(PAGE)),
      ingest: vi.fn(() =>
        of({
          ...PAGE,
          resultCount: 5,
          result: [{ minute: '2026-12-15T10:05:00Z', clicks: 1, clickToBasket: 0 }],
        }),
      ),
    };
    TestBed.configureTestingModule({
      providers: [CampaignDashboardViewModel, { provide: ClickToBasketApi, useValue: api }],
    });
    vm = TestBed.inject(CampaignDashboardViewModel);
  });

  afterEach(() => vi.useRealTimers());

  it('polls in live mode and lets the server apply the default window', () => {
    vi.advanceTimersByTime(POLL_EVERY_MS);

    expect(api.get).toHaveBeenCalledTimes(2);
    expect(api.get).toHaveBeenCalledWith(
      'amazon-product',
      { breakdownBy: 'minute' },
      expect.any(String),
    );
  });

  it('shows the summary and the newest bucket first in live mode', () => {
    vi.advanceTimersByTime(0);

    expect(vm.clickToBasketTotal()).toBe(7);
    expect(vm.rows()[0].bucketStart).toBe('2026-12-15T10:01:00Z');
  });

  it('keeps polling with the new breakdown after filters change', () => {
    api.get.mockClear();
    vm.applyFilters({ ...DEFAULT_FILTERS, breakdownBy: 'hour' });

    vi.advanceTimersByTime(POLL_EVERY_MS);

    expect(api.get).toHaveBeenCalledTimes(2);
    expect(api.get).toHaveBeenCalledWith('amazon-product', { breakdownBy: 'hour' }, expect.any(String));
  });

  it('refreshes right after ingesting sample data', () => {
    vi.advanceTimersByTime(0);
    api.get.mockClear();

    vm.ingestSample();

    expect(api.ingest).toHaveBeenCalledWith('amazon-product', expect.any(Array), expect.any(String));
    expect(api.get).toHaveBeenCalledTimes(1);
    expect(vm.actionMessage()).toContain('Ingested 5 minutes');
  });
});
