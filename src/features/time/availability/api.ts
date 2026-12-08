import { queryOptions } from "@tanstack/react-query";
import { apiClient, ApiError } from "@/api/client";
import { authService } from "@/features/auth/service";
import type { ApiEnvelope } from "@/types/api";
import type { AvailabilityCalendar, CorrectionPage } from "./contracts";
export const availabilityKey = () => ["availability", authService.getSession()?.user.id] as const;
export async function availabilityRequest<T>(
  path: string,
  method: "GET" | "POST" | "PUT" = "GET",
  data?: unknown,
): Promise<T> {
  if (!(await authService.ensureSession()))
    throw new ApiError("Sign in to view availability.", { status: 401 });
  const response = await apiClient.request<ApiEnvelope<T>>({ url: path, method, data });
  if (!response.data.success || response.data.data == null)
    throw new ApiError(response.data.message ?? "Request failed.", response.data.error);
  return response.data.data;
}
export const calendarOptions = (from: string, to: string) =>
  queryOptions({
    queryKey: [...availabilityKey(), "calendar", from, to],
    queryFn: () =>
      availabilityRequest<AvailabilityCalendar>(
        `/availability/me?${new URLSearchParams({ from, to })}`,
      ),
    retry: false,
  });
export const correctionOptions = (pending: boolean, page: number) =>
  queryOptions({
    queryKey: [...availabilityKey(), "corrections", pending, page],
    queryFn: () =>
      availabilityRequest<CorrectionPage>(
        `/attendance/corrections/${pending ? "pending" : "me"}?page=${page}&size=20`,
      ),
    retry: false,
  });
