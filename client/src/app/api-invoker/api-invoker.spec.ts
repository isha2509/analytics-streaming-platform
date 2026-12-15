import { Observable, of, throwError } from 'rxjs';
import { ApiError } from '../api-utils/api-envelope';
import { ApiInvoker } from './api-invoker';

describe('ApiInvoker', () => {
  let calls: number;
  let failWith: ApiError | null;
  const call = (): Observable<number> => {
    calls++;
    return failWith ? throwError(() => failWith) : of(calls);
  };

  beforeEach(() => {
    vi.useFakeTimers();
    calls = 0;
    failWith = null;
  });

  afterEach(() => vi.useRealTimers());

  it('calls at once and then on every interval', () => {
    const invoker = ApiInvoker.poll(call, 5_000);

    vi.advanceTimersByTime(0);
    expect(invoker.state().data).toBe(1);

    vi.advanceTimersByTime(10_000);
    expect(calls).toBe(3);
    expect(invoker.state().lastUpdated).not.toBeNull();
    invoker.stop();
  });

  it('keeps the last data, marks it stale and keeps polling after a server error', () => {
    const invoker = ApiInvoker.poll(call, 5_000);
    vi.advanceTimersByTime(0);

    failWith = new ApiError(500, 'INTERNAL_ERROR', 'Server down');
    vi.advanceTimersByTime(5_000);

    expect(invoker.state().data).toBe(1);
    expect(invoker.state().stale).toBe(true);
    expect(invoker.state().error?.code).toBe('INTERNAL_ERROR');

    vi.advanceTimersByTime(5_000);
    expect(calls).toBe(3);
    invoker.stop();
  });

  it('stops polling when the user is not entitled', () => {
    failWith = new ApiError(403, 'NOT_ENTITLED', 'No access');
    const invoker = ApiInvoker.poll(call, 5_000);

    vi.advanceTimersByTime(20_000);

    expect(calls).toBe(1);
    expect(invoker.state().error?.status).toBe(403);
  });

  it('calls once without polling, and again on refresh', () => {
    const invoker = ApiInvoker.once(call);

    vi.advanceTimersByTime(20_000);
    expect(calls).toBe(1);

    invoker.refresh();
    expect(invoker.state().data).toBe(2);
    invoker.stop();
  });
});
