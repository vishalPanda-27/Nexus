import { createContext, useContext, useEffect, useRef, useState, type ReactNode } from "react";
import { useRouter } from "@tanstack/react-router";
import { useQueryClient } from "@tanstack/react-query";
import { authService } from "@/features/auth/service";

import type { SessionUser } from "@/types/auth";

/**
 * Server-issued sessions only. Tokens stay in memory, never browser storage.
 */
interface SessionContextValue {
  user: SessionUser | null;
  status: "unauthenticated" | "authenticated";
}

const SessionContext = createContext<SessionContextValue>({
  user: null,
  status: "unauthenticated",
});

export function SessionProvider({ children }: { children: ReactNode }) {
  const [session, setSession] = useState(authService.getSession());
  const hadSession = useRef(Boolean(authService.getSession()));
  const router = useRouter();
  const queryClient = useQueryClient();
  useEffect(() => authService.subscribe(() => {
    const next = authService.getSession();
    setSession(next);
    if (!next && hadSession.current) {
      void queryClient.cancelQueries().then(() => queryClient.clear());
      void router.navigate({ to: "/login", replace: true });
    }
    hadSession.current = Boolean(next);
    void router.invalidate();
  }), [router, queryClient]);
  useEffect(() => {
    if (!session) return;
    const timer = window.setTimeout(() => { void authService.refresh(); }, Math.max(1000, Date.parse(session.expiresAt) - Date.now() - 30_000));
    return () => window.clearTimeout(timer);
  }, [session]);
  return (
    <SessionContext.Provider value={{ user: session?.user ?? null, status: session ? "authenticated" : "unauthenticated" }}>
      {children}
    </SessionContext.Provider>
  );
}

export function useSession() {
  return useContext(SessionContext);
}
