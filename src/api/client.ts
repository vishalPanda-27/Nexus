import axios, { AxiosError } from "axios";

import { env } from "@/lib/env";
import type { ApiEnvelope, ApiErrorDetails } from "@/types/api";

/** Normalized error thrown by every API call. */
export class ApiError extends Error {
  readonly status: number;
  readonly code: string;
  readonly fieldErrors: Record<string, string>;
  requestUrl: string | undefined;

  constructor(message: string, details: Partial<ApiErrorDetails> = {}) {
    super(message);
    this.name = "ApiError";
    this.status = details.status ?? 0;
    this.code = details.code ?? "NETWORK_ERROR";
    this.fieldErrors = details.fieldErrors ?? {};
  }
}

/** Token source is registered by the auth feature in Phase 1; null until then. */
let tokenProvider: () => string | null = () => null;
export function setTokenProvider(fn: () => string | null) {
  tokenProvider = fn;
}

export const apiClient = axios.create({
  baseURL: env.apiBaseUrl,
  timeout: 10_000,
  headers: { "Content-Type": "application/json" },
});

apiClient.interceptors.request.use((config) => {
  const token = tokenProvider();
  if (token) config.headers.set("Authorization", `Bearer ${token}`);
  return config;
});

apiClient.interceptors.response.use(
  (res) => res,
  (err: AxiosError<ApiEnvelope<unknown>>) => {
    const body = err.response?.data;
    const message = body?.message ?? (err.response ? "Request failed" : "Backend unreachable");
    const normalized = new ApiError(message, { ...body?.error, status: err.response?.status ?? 0 });
    normalized.requestUrl = err.config?.url;
    return Promise.reject(normalized);
  },
);

/** Unwraps the ApiResponse envelope. */
export async function apiGet<T>(url: string): Promise<T> {
  const res = await apiClient.get<ApiEnvelope<T>>(url, { validateStatus: (s) => s < 600 });
  if (res.data?.data !== undefined) return res.data.data;
  throw new ApiError(res.data?.message ?? "Request failed", {
    ...res.data?.error,
    status: res.status,
  });
}
