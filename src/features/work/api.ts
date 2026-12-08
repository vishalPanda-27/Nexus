import { queryOptions } from "@tanstack/react-query";
import { apiClient, ApiError } from "@/api/client";
import { authService } from "@/features/auth/service";
import type { ApiEnvelope } from "@/types/api";
import type { BoardTask, MyTask, ProjectDetail, ProjectSummary } from "./contracts";

export const workKey = () => ["work", authService.getSession()?.user.id] as const;
export async function workRequest<T>(
  path: string,
  method: "GET" | "POST" | "PUT" = "GET",
  data?: unknown,
): Promise<T> {
  if (!(await authService.ensureSession()))
    throw new ApiError("Sign in to view work.", { status: 401 });
  const response = await apiClient.request<ApiEnvelope<T>>({ url: `/work${path}`, method, data });
  if (!response.data.success || response.data.data == null)
    throw new ApiError(response.data.message ?? "Request failed.", response.data.error);
  return response.data.data;
}
export const projectsOptions = () =>
  queryOptions({
    queryKey: [...workKey(), "projects"],
    queryFn: () => workRequest<ProjectSummary[]>("/projects"),
    retry: false,
  });
export const projectOptions = (id: string) =>
  queryOptions({
    queryKey: [...workKey(), "project", id],
    queryFn: () => workRequest<ProjectDetail>(`/projects/${encodeURIComponent(id)}`),
    retry: false,
  });
export const myTasksOptions = () =>
  queryOptions({
    queryKey: [...workKey(), "mine"],
    queryFn: () => workRequest<MyTask[]>("/my-tasks"),
    retry: false,
  });
export const tasksOptions = () =>
  queryOptions({
    queryKey: [...workKey(), "board"],
    queryFn: () => workRequest<BoardTask[]>("/tasks"),
    refetchInterval: 30_000,
    retry: false,
  });
