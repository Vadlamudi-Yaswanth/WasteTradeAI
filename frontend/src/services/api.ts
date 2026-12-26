import axios from 'axios';
import type { ErrorResponse } from '../types/api';

const TOKEN_STORAGE_KEY = 'wastetrade_access_token';

export const API_BASE_URL =
  (import.meta.env.VITE_API_BASE_URL as string | undefined)?.replace(/\/$/, '') ||
  'http://localhost:8080';

let unauthorizedHandler: (() => void) | null = null;

export function setUnauthorizedHandler(handler: (() => void) | null): void {
  unauthorizedHandler = handler;
}

export function getStoredToken(): string | null {
  try {
    return window.localStorage.getItem(TOKEN_STORAGE_KEY);
  } catch {
    return null;
  }
}

export function setStoredToken(token: string): void {
  try {
    window.localStorage.setItem(TOKEN_STORAGE_KEY, token);
  } catch {
    // Ignore storage errors in restricted browsing modes
  }
}

export function clearStoredToken(): void {
  try {
    window.localStorage.removeItem(TOKEN_STORAGE_KEY);
  } catch {
    // Ignore storage errors
  }
}

export const apiClient = axios.create({
  baseURL: API_BASE_URL,
  timeout: 10000,
  headers: {
    Accept: 'application/json',
  },
});

apiClient.interceptors.request.use((config) => {
  const token = getStoredToken();
  if (token) {
    config.headers.Authorization = `Bearer ${token}`;
  }
  return config;
});

apiClient.interceptors.response.use(
  (response) => response,
  (error) => {
    if (axios.isAxiosError(error) && error.response?.status === 401) {
      const requestUrl = error.config?.url ?? '';
      const isAuthEntry =
        requestUrl.includes('/auth/login') || requestUrl.includes('/auth/register');
      if (!isAuthEntry && getStoredToken()) {
        clearStoredToken();
        unauthorizedHandler?.();
      }
    }
    return Promise.reject(error);
  }
);

export function extractErrorMessage(error: unknown): string {
  if (axios.isAxiosError(error)) {
    const data = error.response?.data as Partial<ErrorResponse> | undefined;
    if (data?.message) {
      return data.message;
    }
    if (error.code === 'ERR_NETWORK') {
      return 'We could not connect right now. Please check your connection and try again.';
    }
    if (error.code === 'ECONNABORTED') {
      return 'The request took too long to respond. Please try again.';
    }
    return 'Something went wrong while completing your request. Please try again.';
  }
  return error instanceof Error
    ? 'Something went wrong. Please try again.'
    : 'An unexpected error occurred. Please try again.';
}

export function extractFieldErrors(error: unknown): Record<string, string> {
  if (axios.isAxiosError(error)) {
    const data = error.response?.data as Partial<ErrorResponse> | undefined;
    if (data?.fieldErrors && typeof data.fieldErrors === 'object') {
      return data.fieldErrors;
    }
  }
  return {};
}
