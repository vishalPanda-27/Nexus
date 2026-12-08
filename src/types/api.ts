/** Mirrors com.vishal.nexus.common.ApiResponse / ErrorDetails. */
export interface ApiErrorDetails {
  code: string;
  status: number;
  path?: string;
  fieldErrors?: Record<string, string>;
}

export interface ApiEnvelope<T> {
  success: boolean;
  message?: string;
  data?: T;
  error?: ApiErrorDetails;
  timestamp: string;
}

export interface HealthResponse {
  status: "UP" | "DOWN";
  application: string;
  database: "UP" | "DOWN";
  time: string;
}
