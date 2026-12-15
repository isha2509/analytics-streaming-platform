import { DestroyRef, Injectable, computed, inject, signal } from '@angular/core';
import { ApiInvoker } from '../../api-invoker/api-invoker';
import { ApiError, ApiResponse } from '../../api-utils/api-envelope';
import {
  ClickToBasketApi,
  ClickToBasketResult,
  MinuteCount,
} from '../../api-utils/endpoints/click-to-basket.api';
import { DEFAULT_FILTERS, DashboardFilters } from '../../components/filter-panel/dashboard-filters';
import { DEMO_CAMPAIGNS, DEMO_USERS } from '../../config/demo-users';

type ClickToBasketPage = ApiResponse<ClickToBasketResult>;

export const POLL_EVERY_MS = 5_000;

/**
 * State and actions for the campaign dashboard. One call feeds both the summary card and the grid,
 * so the two always show the same snapshot.
 */
@Injectable()
export class CampaignDashboardViewModel {
  private readonly api = inject(ClickToBasketApi);
  private readonly invoker = signal<ApiInvoker<ClickToBasketPage> | null>(null);
  private readonly state = computed(() => this.invoker()?.state() ?? null);

  readonly users = DEMO_USERS;
  readonly campaigns = DEMO_CAMPAIGNS;
  readonly filters = signal<DashboardFilters>(DEFAULT_FILTERS);
  readonly actionMessage = signal<string | null>(null);

  readonly loading = computed(() => this.state()?.loading ?? false);
  readonly error = computed(() => this.state()?.error ?? null);
  readonly stale = computed(() => this.state()?.stale ?? false);
  readonly lastUpdated = computed(() => this.state()?.lastUpdated ?? null);
  readonly clickToBasketTotal = computed(
    () => this.state()?.data?.result.summary.clickToBasket ?? null,
  );
  readonly resultCount = computed(() => this.state()?.data?.resultCount ?? 0);
  // Newest bucket first. Every live window fits in one page (at most 60 buckets, page size 100).
  readonly rows = computed(() => [...(this.state()?.data?.result.data ?? [])].reverse());

  constructor() {
    inject(DestroyRef).onDestroy(() => this.invoker()?.stop());
    this.start();
  }

  applyFilters(filters: DashboardFilters): void {
    this.filters.set(filters);
    this.start();
  }

  ingestSample(): void {
    this.api.ingest(this.filters().campaignId, sampleMinutes(new Date()), this.userId()).subscribe({
      next: (response) => {
        this.actionMessage.set(
          `Ingested ${response.resultCount} minutes up to ${response.result[0].minute}.`,
        );
        this.invoker()?.refresh();
      },
      error: (error: ApiError) => this.actionMessage.set(error.message),
    });
  }

  private start(): void {
    this.invoker()?.stop();
    this.actionMessage.set(null);
    const { campaignId, breakdownBy } = this.filters();
    const userId = this.userId();
    // No from/to: the server applies its default window for the breakdown.
    const call = () => this.api.get(campaignId, { breakdownBy }, userId);
    this.invoker.set(ApiInvoker.poll(call, POLL_EVERY_MS));
  }

  private userId(): string {
    const user = this.users.find((u) => u.id === this.filters().userId) ?? this.users[0];
    return user.id;
  }
}

// Random counts for the last 5 minutes, standing in for the stream job. Re-ingesting a minute replaces it.
export function sampleMinutes(now: Date): MinuteCount[] {
  const currentMinute = Math.floor(now.getTime() / 60_000) * 60_000;
  return [0, 1, 2, 3, 4].map((minutesAgo) => {
    const clicks = 20 + Math.floor(Math.random() * 40);
    return {
      minute: new Date(currentMinute - minutesAgo * 60_000).toISOString().replace('.000Z', 'Z'),
      clicks,
      clickToBasket: Math.round(clicks * (0.1 + Math.random() * 0.2)),
    };
  });
}
