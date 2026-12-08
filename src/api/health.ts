import { queryOptions } from "@tanstack/react-query";

import { apiGet } from "@/api/client";
import type { HealthResponse } from "@/types/api";

export const healthQueryOptions = queryOptions({
  queryKey: ["system", "health"],
  queryFn: () => apiGet<HealthResponse>("/health"),
  refetchInterval: 30_000,
  retry: false,
});
