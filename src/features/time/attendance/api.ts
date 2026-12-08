import { queryOptions } from "@tanstack/react-query";
import { apiClient, ApiError } from "@/api/client";
import { authService } from "@/features/auth/service";
import type { ApiEnvelope } from "@/types/api";
import type {
  AttendanceAction,
  AttendanceHistory,
  AttendanceStatus,
  AttendanceSummary,
} from "./contracts";

export async function attendanceRequest<T>(path: string, action?: AttendanceAction): Promise<T> {
  if (!(await authService.ensureSession()))
    throw new ApiError("Sign in to view attendance.", { status: 401 });
  const response = action
    ? await apiClient.post<ApiEnvelope<T>>(path, {})
    : await apiClient.get<ApiEnvelope<T>>(path);
  if (!response.data.success || response.data.data == null)
    throw new ApiError(response.data.message ?? "Attendance request failed.", response.data.error);
  return response.data.data;
}
export const attendanceKey = () => ["attendance", authService.getSession()?.user.id] as const;
export const statusOptions = () =>
  queryOptions({
    queryKey: [...attendanceKey(), "status"],
    queryFn: () => attendanceRequest<AttendanceStatus>("/attendance/me/status"),
    refetchInterval: 15_000,
    staleTime: 0,
    retry: false,
  });
export const summaryOptions = (period: string) =>
  queryOptions({
    queryKey: [...attendanceKey(), "summary", period],
    queryFn: () => attendanceRequest<AttendanceSummary>(`/attendance/me/summary?period=${period}`),
    refetchInterval: 15_000,
    retry: false,
  });
export const historyOptions = (from: string, to: string, page: number, size = 20) => {
  const params = new URLSearchParams({ page: String(page), size: String(size) });
  if (from) params.set("from", from);
  if (to) params.set("to", to);
  return queryOptions({
    queryKey: [...attendanceKey(), "history", from, to, page, size],
    queryFn: () => attendanceRequest<AttendanceHistory>(`/attendance/me/history?${params}`),
    retry: false,
  });
};
