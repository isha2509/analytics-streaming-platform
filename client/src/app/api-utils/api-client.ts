import { HttpClient, HttpErrorResponse, HttpHeaders, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable, catchError, throwError } from 'rxjs';
import { ApiError, ApiResponse, ErrorResponse } from './api-envelope';

/** Common code for every API call: the user header, and one error type. */
@Injectable({ providedIn: 'root' })
export class ApiClient {
  private readonly http = inject(HttpClient);

  get<T>(path: string, params: Record<string, string>, userId: string): Observable<ApiResponse<T>> {
    return this.http
      .get<ApiResponse<T>>(path, {
        params: new HttpParams({ fromObject: params }),
        headers: this.headers(userId),
      })
      .pipe(catchError((error) => throwError(() => toApiError(error))));
  }

  post<T>(path: string, body: unknown, userId: string): Observable<ApiResponse<T>> {
    return this.http
      .post<ApiResponse<T>>(path, body, { headers: this.headers(userId) })
      .pipe(catchError((error) => throwError(() => toApiError(error))));
  }

  private headers(userId: string): HttpHeaders {
    return new HttpHeaders({ 'X-User-Id': userId });
  }
}

export function toApiError(error: unknown): ApiError {
  if (error instanceof ApiError) {
    return error;
  }
  if (error instanceof HttpErrorResponse && isErrorResponse(error.error)) {
    const { metadata, error: body } = error.error;
    return new ApiError(body.status, body.code, body.message, metadata.requestId, body.details);
  }
  if (error instanceof HttpErrorResponse && error.status === 0) {
    return new ApiError(0, 'NETWORK_ERROR', "Can't reach the server. Check that it's running.");
  }
  const status = error instanceof HttpErrorResponse ? error.status : 0;
  return new ApiError(status, 'UNEXPECTED_ERROR', 'Something went wrong. Try again.');
}

function isErrorResponse(body: unknown): body is ErrorResponse {
  return typeof body === 'object' && body !== null && 'error' in body && 'metadata' in body;
}
