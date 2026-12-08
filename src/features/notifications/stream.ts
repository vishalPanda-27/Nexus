import { useEffect, useState } from "react";
import { useQueryClient } from "@tanstack/react-query";
import { authService } from "@/features/auth/service";
import { env } from "@/lib/env";

/** Server-sent events over fetch so the access token stays in the Authorization header, never the URL.
 * Returns whether the stream is live; callers poll when it is not. */
export function useNotificationStream(): boolean {
  const client = useQueryClient();
  const [connected, setConnected] = useState(false);
  useEffect(() => {
    let stopped = false;
    let controller: AbortController | null = null;
    let retry: ReturnType<typeof setTimeout> | undefined;
    const refresh = (kind: string | undefined) => {
      void client.invalidateQueries({ queryKey: ["notifications"] });
      if (kind?.startsWith("MEETING")) void client.invalidateQueries({ queryKey: ["meetings"] });
      if (kind?.startsWith("CORRECTION")) {
        void client.invalidateQueries({ queryKey: ["attendance"] });
        void client.invalidateQueries({ queryKey: ["availability"] });
      }
    };
    const connect = async (delay: number) => {
      if (stopped) return;
      const session = await authService.ensureSession();
      if (!session || stopped) return;
      controller = new AbortController();
      try {
        const res = await fetch(`${env.apiBaseUrl}/notifications/stream`, {
          headers: { Authorization: `Bearer ${session.accessToken}`, Accept: "text/event-stream" },
          signal: controller.signal,
        });
        if (!res.ok || !res.body) throw new Error(`stream ${res.status}`);
        setConnected(true);
        const reader = res.body.pipeThrough(new TextDecoderStream()).getReader();
        let buffer = "";
        for (;;) {
          const { value, done } = await reader.read();
          if (done) break;
          buffer += value;
          let end;
          while ((end = buffer.indexOf("\n\n")) >= 0) {
            const block = buffer.slice(0, end);
            buffer = buffer.slice(end + 2);
            const event = /^event:\s*(.*)$/m.exec(block)?.[1];
            const data = block
              .split("\n")
              .filter((l) => l.startsWith("data:"))
              .map((l) => l.slice(5))
              .join("\n");
            if (event === "notification") {
              let kind: string | undefined;
              try {
                kind = (JSON.parse(data) as { kind?: string }).kind;
              } catch {
                kind = undefined;
              }
              refresh(kind);
            }
          }
        }
        delay = 1000;
      } catch {
        delay = Math.min(delay * 2, 60_000);
      }
      setConnected(false);
      if (!stopped) retry = setTimeout(() => void connect(delay), delay);
    };
    void connect(2000);
    return () => {
      stopped = true;
      controller?.abort();
      clearTimeout(retry);
    };
  }, [client]);
  return connected;
}
