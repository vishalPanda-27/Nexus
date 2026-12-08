import { Link } from "@tanstack/react-router";
import { formatDistanceToNow } from "date-fns";
import {
  CalendarClock,
  Check,
  ShieldAlert,
  Timer,
  Trash2,
  Megaphone,
  Briefcase,
} from "lucide-react";
import { Button } from "@/components/ui/button";
import { cn } from "@/lib/utils";
import { safeLink, type NotificationItem } from "../contracts";

const icons = { MEETING: CalendarClock, ATTENDANCE: Timer, SYSTEM: Megaphone, WORK: Briefcase };

export function NotificationRow({
  item,
  onRead,
  onDelete,
  onOpen,
  compact,
}: {
  item: NotificationItem;
  onRead: (id: string) => void;
  onDelete?: (id: string) => void;
  onOpen?: () => void;
  compact?: boolean;
}) {
  const Icon = item.critical ? ShieldAlert : icons[item.category];
  const link = safeLink(item.link);
  const open = () => {
    if (!item.read) onRead(item.id);
    onOpen?.();
  };
  return (
    <li
      className={cn(
        "flex gap-3 border-b border-border px-3 py-3 last:border-0",
        !item.read && "bg-primary/5",
      )}
    >
      <Icon
        className={cn(
          "mt-0.5 size-4 shrink-0",
          item.critical ? "text-destructive" : "text-primary",
        )}
        aria-hidden
      />
      <div className="min-w-0 flex-1">
        <div className="flex items-start gap-2">
          {link ? (
            <Link
              to={link}
              onClick={open}
              className="text-sm font-medium text-foreground hover:text-primary"
            >
              {item.title}
            </Link>
          ) : (
            <p className="text-sm font-medium text-foreground">{item.title}</p>
          )}
          {!item.read && (
            <span
              className="mt-1.5 size-1.5 shrink-0 rounded-full bg-primary"
              aria-label="Unread"
            />
          )}
        </div>
        <p className={cn("mt-0.5 text-sm text-muted-foreground", compact && "line-clamp-2")}>
          {item.body}
        </p>
        <p className="label-tech mt-1 text-muted-foreground">
          {item.category} · {formatDistanceToNow(new Date(item.createdAt), { addSuffix: true })}
        </p>
      </div>
      <div className="flex shrink-0 items-start gap-1">
        {!item.read && (
          <Button
            size="icon"
            variant="ghost"
            className="size-7"
            aria-label={`Mark "${item.title}" as read`}
            onClick={() => onRead(item.id)}
          >
            <Check className="size-3.5" />
          </Button>
        )}
        {onDelete && (
          <Button
            size="icon"
            variant="ghost"
            className="size-7"
            aria-label={`Delete "${item.title}"`}
            onClick={() => onDelete(item.id)}
          >
            <Trash2 className="size-3.5" />
          </Button>
        )}
      </div>
    </li>
  );
}
