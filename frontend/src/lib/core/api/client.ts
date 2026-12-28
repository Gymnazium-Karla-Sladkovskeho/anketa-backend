import { API_URL } from '$lib/core/constants';
import { accessTokenExpired, getAccessToken } from './token';

export class ApiError extends Error {
  constructor(
    public status: number,
    message: string
  ) {
    super(message);
    this.name = 'ApiError';
  }
}

/** HTTP status of a failed request, or 0 when no answer arrived (offline, CORS, bug). */
export function statusOf(error: unknown): number {
  return error instanceof ApiError ? error.status : 0;
}

let unauthorizedHandler: (() => void) | null = null;

/**
 * Called when a signed-in request is rejected with 401, e.g. after the token expired.
 * The auth feature uses it to ask for the password again; core cannot import auth.
 */
export function onUnauthorized(handler: () => void) {
  unauthorizedHandler = handler;
}

async function request(path: string, init: RequestInit): Promise<Response> {
  if (!path.startsWith('/') || path.startsWith('//')) {
    throw new Error('Expected an API-relative path');
  }

  const headers = new Headers(init.headers);
  if (typeof init.body === 'string' && !headers.has('Content-Type')) {
    headers.set('Content-Type', 'application/json');
  }
  const token = getAccessToken();
  if (token && !headers.has('Authorization')) {
    headers.set('Authorization', `Bearer ${token}`);
  }

  const base = API_URL.replace(/\/$/, '');
  const url = new URL(`${base}${path}`, globalThis.location?.origin ?? 'http://localhost');
  const response = await fetch(new Request(url, { ...init, headers }));
  if (!response.ok) {
    // A 401 without a session (a wrong password at login) stays a normal error.
    const signedIn = headers.has('Authorization') || accessTokenExpired();
    if (response.status === 401 && signedIn) unauthorizedHandler?.();
    const message = (await response.text()) || response.statusText || `HTTP ${response.status}`;
    throw new ApiError(response.status, message);
  }
  return response;
}

export async function api<T = void>(path: string, init: RequestInit = {}): Promise<T> {
  const response = await request(path, init);
  // Swagger also documents empty 201 responses, not only empty 204 responses.
  const text = await response.text();
  return text ? (JSON.parse(text) as T) : (undefined as T);
}

export async function apiBlob(path: string, init: RequestInit = {}): Promise<Blob> {
  return (await request(path, init)).blob();
}
