/** Browser-safe configuration. Only VITE_* values belong here. */
export const env = {
  apiBaseUrl:
    (import.meta.env["VITE_API_BASE_URL"] as string | undefined) ?? "/api/v1",
  workspaceId: (import.meta.env["VITE_WORKSPACE_ID"] as string | undefined) ?? "NX-DEV-01",
} as const;
