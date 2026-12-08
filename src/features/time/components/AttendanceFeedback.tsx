import { Button } from "@/components/ui/button";
import { RefreshCw } from "lucide-react";

export function AttendanceFeedback({ error, retry }: { error?: Error | null; retry?: () => void }) {
  return (
    <div className="py-6" role={error ? "alert" : "status"}>
      <p className={error ? "text-sm text-destructive" : "text-sm text-muted-foreground"}>
        {error ? error.message : "Loading attendance…"}
      </p>
      {error && retry && (
        <Button variant="outline" className="mt-3" onClick={retry}>
          <RefreshCw />
          Retry
        </Button>
      )}
    </div>
  );
}
