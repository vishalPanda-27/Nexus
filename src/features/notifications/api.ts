import { queryOptions } from "@tanstack/react-query";
import { apiClient, ApiError } from "@/api/client";
import { authService } from "@/features/auth/service";
import type { ApiEnvelope } from "@/types/api";
import type {
  NotificationFilter,
  NotificationItem,
  NotificationPage,
  NotificationPreferences,
} from "./contracts";

export const notificationsKey = () => ["notifications", authService.getSession()?.user.id] as const;
export async function notificationRequest<T>(
  path: string,
  method: "GET" | "POST" | "PUT" | "DELETE" = "GET",
  data?: unknown,
): Promise<T> {
  if (!(await authService.ensureSession()))
    throw new ApiError("Sign in to view notifications.", { status: 401 });
  const response = await apiClient.request<ApiEnvelope<T>>({
    url: `/notifications${path}`,
    method,
    data,
  });
  if (!response.data.success || response.data.data == null)
    throw new ApiError(response.data.message ?? "Request failed.", response.data.error);
  return response.data.data;
}
export const unreadCountOptions = (interval: number | false) =>
  queryOptions({
    queryKey: [...notificationsKey(), "unread"],
    queryFn: () => notificationRequest<{ unread: number }>("/unread-count"),
    refetchInterval: interval,
    retry: false,
  });
export const notificationListOptions = (filter: NotificationFilter, page: number, size = 20) =>
  queryOptions({
    queryKey: [...notificationsKey(), "list", filter, page, size],
    queryFn: () =>
      notificationRequest<NotificationPage>(
        `?${new URLSearchParams({ filter, page: String(page), size: String(size) })}`,
      ),
    retry: false,
  });
export const preferencesOptions = () =>
  queryOptions({
    queryKey: [...notificationsKey(), "preferences"],
    queryFn: () => notificationRequest<NotificationPreferences>("/preferences"),
    retry: false,
  });
export const markRead = (id: string) =>
  notificationRequest<NotificationItem>(`/${id}/read`, "POST");
export const markAllRead = () => notificationRequest<{ unread: number }>("/read-all", "POST");
export const deleteNotification = (id: string) =>
  notificationRequest<{ unread: number }>(`/${id}`, "DELETE");
export const savePreferences = (p: NotificationPreferences) =>
  notificationRequest<NotificationPreferences>("/preferences", "PUT", p);
