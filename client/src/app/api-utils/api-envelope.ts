/** Mirrors the server's response envelope, shared by every API. */
export interface ApiResponse<T> {
  metadata: { requestId: string; appliedFilters: Record<string, string> };
  resultCount: number;
  result: T;
  nextCursor: string | null;
}

export interface FieldError {
  field: string;
  issue: string;
}

/** Mirrors the server's error envelope. */
export interface ErrorResponse {
  metadata: { requestId: string };
  error: { status: number; code: string; message: string; details: FieldError[] };
}

/** The one error type the UI sees, whether the server answered with an error or could not be reached. */
export class ApiError extends Error {
  constructor(
    readonly status: number,
    readonly code: string,
    message: string,
    readonly requestId: string | null = null,
    readonly details: FieldError[] = [],
  ) {
    super(message);
  }
}
