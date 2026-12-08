import { useMutation, useQueryClient } from "@tanstack/react-query";
import { toast } from "sonner";
import { deleteNotification, markAllRead, markRead } from "./api";

export function useNotificationActions() {
  const client = useQueryClient();
  const done = () => client.invalidateQueries({ queryKey: ["notifications"] });
  const onError = (e: Error) => toast.error(e.message);
  return {
    read: useMutation({ mutationFn: markRead, onSuccess: done, onError, retry: false }),
    readAll: useMutation({
      mutationFn: markAllRead,
      onSuccess: () => {
        void done();
        toast.success("All notifications marked as read.");
      },
      onError,
      retry: false,
    }),
    remove: useMutation({
      mutationFn: deleteNotification,
      onSuccess: () => {
        void done();
        toast.success("Notification deleted.");
      },
      onError,
      retry: false,
    }),
  };
}
