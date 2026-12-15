import { Signal, signal } from '@angular/core';
import {
  EMPTY,
  Observable,
  Subject,
  Subscription,
  catchError,
  filter,
  merge,
  of,
  switchMap,
  tap,
  timer,
} from 'rxjs';
import { ApiError } from '../api-utils/api-envelope';
import { toApiError } from '../api-utils/api-client';

export interface InvokerState<T> {
  data: T | null;
  error: ApiError | null;
  loading: boolean;
  lastUpdated: Date | null;
  stale: boolean;
}

// Retrying these cannot succeed until the user or the filters change.
const STOP_ON_STATUS = [401, 403];

/**
 * Runs an API call once or every few seconds and exposes the outcome as one signal.
 * A newer call cancels one still in flight; on failure the last good data is kept and marked stale.
 */
export class ApiInvoker<T> {
  private readonly stateSignal = signal<InvokerState<T>>({
    data: null,
    error: null,
    loading: false,
    lastUpdated: null,
    stale: false,
  });
  private readonly refreshes = new Subject<void>();
  private readonly subscription: Subscription;

  readonly state: Signal<InvokerState<T>> = this.stateSignal.asReadonly();

  private constructor(call: () => Observable<T>, everyMs: number | null) {
    this.subscription = merge(this.ticks(everyMs), this.refreshes)
      .pipe(switchMap(() => this.run(call)))
      .subscribe();
  }

  static poll<T>(call: () => Observable<T>, everyMs: number): ApiInvoker<T> {
    return new ApiInvoker(call, everyMs);
  }

  static once<T>(call: () => Observable<T>): ApiInvoker<T> {
    return new ApiInvoker(call, null);
  }

  refresh(): void {
    this.refreshes.next();
  }

  stop(): void {
    this.subscription.unsubscribe();
  }

  // Skips ticks while the browser tab is hidden.
  private ticks(everyMs: number | null): Observable<unknown> {
    return everyMs === null
      ? of(0)
      : timer(0, everyMs).pipe(filter(() => document.visibilityState !== 'hidden'));
  }

  private run(call: () => Observable<T>): Observable<T> {
    this.stateSignal.update((state) => ({ ...state, loading: true }));
    return call().pipe(
      tap((data) => this.onSuccess(data)),
      catchError((error) => {
        this.onError(toApiError(error));
        return EMPTY;
      }),
    );
  }

  private onSuccess(data: T): void {
    this.stateSignal.set({
      data,
      error: null,
      loading: false,
      lastUpdated: new Date(),
      stale: false,
    });
  }

  private onError(error: ApiError): void {
    this.stateSignal.update((state) => ({
      ...state,
      error,
      loading: false,
      stale: state.data !== null,
    }));
    if (STOP_ON_STATUS.includes(error.status)) {
      this.stop();
    }
  }
}
