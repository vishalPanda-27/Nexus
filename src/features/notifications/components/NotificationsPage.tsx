import { useState } from "react";
import { useQuery } from "@tanstack/react-query";
import { RefreshCw } from "lucide-react";
import { Button } from "@/components/ui/button";
import { Tabs, TabsList, TabsTrigger } from "@/components/ui/tabs";
import { notificationListOptions } from "../api";
import { notificationFilters, type NotificationFilter } from "../contracts";
import { useNotificationActions } from "../useNotificationActions";
import { NotificationRow } from "./NotificationRow";
import { PreferencesPanel } from "./PreferencesPanel";

const SIZE = 20;
export function NotificationsPage() {
  const [filter, setFilter] = useState<NotificationFilter>("ALL");
  const [page, setPage] = useState(0);
  const list = useQuery(notificationListOptions(filter, page, SIZE));
  const actions = useNotificationActions();
  const pages = list.data ? Math.max(1, Math.ceil(list.data.totalElements / SIZE)) : 1;
  return (
    <div className="grid gap-6 lg:grid-cols-[1fr_20rem]">
      <section className="min-w-0 border border-border bg-surface">
        <div className="flex flex-wrap items-center justify-between gap-3 border-b border-border p-3">
          <Tabs
            value={filter}
            onValueChange={(v) => {
              setFilter(v as NotificationFilter);
              setPage(0);
            }}
          >
            <TabsList className="h-auto flex-wrap justify-start gap-1">
              {notificationFilters.map((f) => (
                <TabsTrigger key={f.value} value={f.value}>
                  {f.label}
                </TabsTrigger>
              ))}
            </TabsList>
          </Tabs>
          <Button
            variant="outline"
            size="sm"
            disabled={!list.data?.unread || actions.readAll.isPending}
            onClick={() => actions.readAll.mutate()}
          >
            Mark all read{list.data?.unread ? ` (${list.data.unread})` : ""}
          </Button>
        </div>
        {list.isPending ? (
          <p className="p-6 text-sm text-muted-foreground" role="status">
            Loading notifications…
          </p>
        ) : list.error ? (
          <div className="p-6" role="alert">
            <p className="text-sm text-destructive">{list.error.message}</p>
            <Button variant="outline" className="mt-3" onClick={() => void list.refetch()}>
              <RefreshCw />
              Retry
            </Button>
          </div>
        ) : list.data.items.length === 0 ? (
          <p className="p-6 text-sm text-muted-foreground">No notifications here.</p>
        ) : (
          <ul>
            {list.data.items.map((n) => (
              <NotificationRow
                key={n.id}
                item={n}
                onRead={(id) => actions.read.mutate(id)}
                onDelete={(id) => actions.remove.mutate(id)}
              />
            ))}
          </ul>
        )}
        {pages > 1 && (
          <div className="flex items-center justify-between border-t border-border p-3">
            <Button
              size="sm"
              variant="outline"
              disabled={page === 0}
              onClick={() => setPage((p) => p - 1)}
            >
              Previous
            </Button>
            <span className="label-tech text-muted-foreground">
              Page {page + 1} / {pages}
            </span>
            <Button
              size="sm"
              variant="outline"
              disabled={page + 1 >= pages}
              onClick={() => setPage((p) => p + 1)}
            >
              Next
            </Button>
          </div>
        )}
      </section>
      <PreferencesPanel />
    </div>
  );
}
