import { queryOptions } from "@tanstack/react-query";
import { apiClient, ApiError } from "@/api/client";
import { authService } from "@/features/auth/service";
import type { ApiEnvelope } from "@/types/api";
import type {
  DirectoryPerson,
  MeetingCalendar,
  MeetingDetail,
  MeetingPage,
  MeetingSummary,
} from "./contracts";

export const meetingsKey = () => ["meetings", authService.getSession()?.user.id] as const;
export async function meetingRequest<T>(
  path: string,
  method: "GET" | "POST" | "PUT" = "GET",
  data?: unknown,
): Promise<T> {
  if (!(await authService.ensureSession()))
    throw new ApiError("Sign in to view meetings.", { status: 401 });
  const response = await apiClient.request<ApiEnvelope<T>>({
    url: `/meetings${path}`,
    method,
    data,
  });
  if (!response.data.success || response.data.data == null)
    throw new ApiError(response.data.message ?? "Request failed.", response.data.error);
  return response.data.data;
}
export const meetingCalendarOptions = (from: string, to: string) =>
  queryOptions({
    queryKey: [...meetingsKey(), "calendar", from, to],
    queryFn: () => meetingRequest<MeetingCalendar>(`?${new URLSearchParams({ from, to })}`),
    retry: false,
  });
export const meetingSummaryOptions = () =>
  queryOptions({
    queryKey: [...meetingsKey(), "summary"],
    queryFn: () => meetingRequest<MeetingSummary>("/summary"),
    retry: false,
  });
export const meetingHistoryOptions = (page: number) =>
  queryOptions({
    queryKey: [...meetingsKey(), "history", page],
    queryFn: () => meetingRequest<MeetingPage>(`/history?page=${page}&size=20`),
    retry: false,
  });
export const meetingDetailOptions = (id: string) =>
  queryOptions({
    queryKey: [...meetingsKey(), "detail", id],
    queryFn: () => meetingRequest<MeetingDetail>(`/${encodeURIComponent(id)}`),
    retry: false,
  });
export const directoryOptions = (q: string) =>
  queryOptions({
    queryKey: [...meetingsKey(), "directory", q],
    queryFn: () => meetingRequest<DirectoryPerson[]>(`/participants?${new URLSearchParams({ q })}`),
    enabled: q.trim().length >= 2,
    retry: false,
  });
