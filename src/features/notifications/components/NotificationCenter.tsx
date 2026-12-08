import { useState } from "react";
import { Link } from "@tanstack/react-router";
import { useQuery } from "@tanstack/react-query";
import { Bell } from "lucide-react";
import { Popover, PopoverContent, PopoverTrigger } from "@/components/ui/popover";
import { Button } from "@/components/ui/button";
import { notificationListOptions, unreadCountOptions } from "../api";
import { pollInterval } from "../contracts";
import { useNotificationStream } from "../stream";
import { useNotificationActions } from "../useNotificationActions";
import { NotificationRow } from "./NotificationRow";

export function NotificationCenter() {
  const live = useNotificationStream();
  const [open, setOpen] = useState(false);
  const unread = useQuery(unreadCountOptions(pollInterval(live)));
  const recent = useQuery({ ...notificationListOptions("ALL", 0, 6), enabled: open });
  const actions = useNotificationActions();
  const count = unread.data?.unread ?? 0;
  return (
    <Popover open={open} onOpenChange={setOpen}>
      <PopoverTrigger
        aria-label={count ? `Notifications, ${count} unread` : "Notifications"}
        className="relative grid size-9 place-items-center border border-transparent text-muted-foreground transition-colors hover:border-border hover:text-foreground"
      >
        <Bell className="size-4" />
        {count > 0 && (
          <span className="absolute -right-0.5 -top-0.5 grid min-w-4 place-items-center rounded-full bg-primary px-1 font-mono text-[10px] font-semibold leading-4 text-primary-foreground">
            {count > 99 ? "99+" : count}
          </span>
        )}
      </PopoverTrigger>
      <PopoverContent
        align="end"
        className="w-[min(22rem,calc(100vw-1.5rem))] rounded-sm border-border bg-surface p-0"
      >
        <div className="flex items-center justify-between border-b border-border px-3 py-2.5">
          <p className="label-tech text-primary">Signal feed {live ? "· live" : ""}</p>
          <Button
            size="sm"
            variant="ghost"
            disabled={!count || actions.readAll.isPending}
            onClick={() => actions.readAll.mutate()}
          >
            Mark all read
          </Button>
        </div>
        {recent.isPending ? (
          <p className="p-4 text-sm text-muted-foreground" role="status">
            Loading notifications…
          </p>
        ) : recent.error ? (
          <p className="p-4 text-sm text-destructive" role="alert">
            {recent.error.message}
          </p>
        ) : recent.data.items.length === 0 ? (
          <p className="p-4 text-sm text-muted-foreground">You're all caught up.</p>
        ) : (
          <ul className="max-h-96 overflow-y-auto">
            {recent.data.items.map((n) => (
              <NotificationRow
                key={n.id}
                item={n}
                compact
                onRead={(id) => actions.read.mutate(id)}
                onOpen={() => setOpen(false)}
              />
            ))}
          </ul>
        )}
        <Link
          to="/notifications"
          onClick={() => setOpen(false)}
          className="label-tech block border-t border-border px-3 py-2.5 text-center text-primary hover:bg-panel"
        >
          View all notifications
        </Link>
      </PopoverContent>
    </Popover>
  );
}
