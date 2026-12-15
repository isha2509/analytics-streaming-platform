import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { ApiClient } from '../api-client';
import { ApiResponse } from '../api-envelope';

export type BreakdownBy = 'minute' | 'hour' | 'day';

export interface ClickToBasketRow {
  bucketStart: string;
  clicks: number;
  clickToBasket: number;
  clickToBasketRate: number;
}

export interface ClickToBasketResult {
  summary: { clickToBasket: number };
  data: ClickToBasketRow[];
}

export interface ClickToBasketFilters {
  breakdownBy?: BreakdownBy;
  from?: string;
  to?: string;
  cursor?: string;
}

export interface MinuteCount {
  minute: string;
  clicks: number;
  clickToBasket: number;
}

/** Typed calls for the click-to-basket endpoints. */
@Injectable({ providedIn: 'root' })
export class ClickToBasketApi {
  private readonly client = inject(ApiClient);

  get(
    campaignId: string,
    filters: ClickToBasketFilters,
    userId: string,
  ): Observable<ApiResponse<ClickToBasketResult>> {
    return this.client.get<ClickToBasketResult>(this.path(campaignId), definedOnly(filters), userId);
  }

  ingest(
    campaignId: string,
    rows: MinuteCount[],
    userId: string,
  ): Observable<ApiResponse<MinuteCount[]>> {
    return this.client.post<MinuteCount[]>(this.path(campaignId), { rows }, userId);
  }

  private path(campaignId: string): string {
    return `/v1/campaigns/${encodeURIComponent(campaignId)}/click-to-basket`;
  }
}

function definedOnly(filters: ClickToBasketFilters): Record<string, string> {
  return Object.fromEntries(
    Object.entries(filters)
      .filter(([, value]) => value !== undefined && value !== '')
      .map(([key, value]) => [key, String(value)]),
  );
}
