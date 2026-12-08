import { apiClient, ApiError, setTokenProvider } from "@/api/client";
import type { ApiEnvelope } from "@/types/api";
import { sessionSchema, type AuthSession, type LoginRequest, type RegisterRequest } from "./contracts";

let current: AuthSession | null = null;
let refreshPromise: Promise<AuthSession | null> | null = null;
let initialized = false;
let revision = 0;
const listeners = new Set<() => void>();
function publish(session: AuthSession | null) { current = session; initialized = true; listeners.forEach((listener) => listener()); }
setTokenProvider(() => current?.accessToken ?? null);
export async function authPost<T>(path: string, body: unknown): Promise<T> {
  const response = await apiClient.post<ApiEnvelope<T>>(`/auth/${path}`, body, { withCredentials: true });
  if (!response.data.success) throw new ApiError(response.data.message ?? "Unable to complete this request.", response.data.error);
  return response.data.data as T;
}
export const authService = {
  getSession: () => current,
  isInitialized: () => initialized,
  subscribe(listener: () => void) { listeners.add(listener); return () => { listeners.delete(listener); }; },
  async login(values: LoginRequest) { const session = sessionSchema.parse(await authPost("login", values)); revision++; publish(session); return session; },
  register: (values: RegisterRequest) => authPost<unknown>("register", values),
  verify: (token: string) => authPost<unknown>("verify", { token }),
  resend: (email: string) => authPost<unknown>("resend-verification", { email }),
  forgot: (email: string) => authPost<unknown>("forgot-password", { email }),
  reset: (token: string, password: string) => authPost<unknown>("reset-password", { token, password }),
  refresh() {
    if (refreshPromise) return refreshPromise;
    const startedRevision = revision;
    refreshPromise = authPost("refresh", {}).then((data) => {
      const session = sessionSchema.parse(data);
      if (startedRevision === revision) publish(session);
      return current;
    }).catch(() => { if (startedRevision === revision) publish(null); return current; }).finally(() => { refreshPromise = null; });
    return refreshPromise;
  },
  async ensureSession() {
    if (initialized && !current) return null;
    if (current && Date.parse(current.expiresAt) > Date.now() + 30_000) return current;
    return this.refresh();
  },
  async logout() { revision++; try { await authPost("logout", {}); } finally { publish(null); } },
};

apiClient.interceptors.response.use((response) => response, async (error: unknown) => {
  if (!(error instanceof ApiError) || error.status !== 401) throw error;
  // Never retry a mutation automatically; clear the session and require re-authentication.
  if (current && !error.requestUrl?.startsWith("/auth/")) { revision++; publish(null); }
  throw error;
});