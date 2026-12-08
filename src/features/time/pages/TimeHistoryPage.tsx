import { useState } from "react";
import { Input } from "@/components/ui/input";
import { Tabs, TabsContent, TabsList, TabsTrigger } from "@/components/ui/tabs";
import { MeetingHistory } from "@/features/meetings/components/MeetingHistory";
import { AttendanceHistory } from "../components/AttendanceHistory";

export function TimeHistoryPage() {
  const [from, setFrom] = useState("");
  const [to, setTo] = useState("");
  return (
    <section>
      <h2 className="mb-6 font-display text-2xl font-semibold">History</h2>
      <div className="mb-6 flex flex-wrap gap-4">
        <label className="grid gap-2 text-xs text-muted-foreground">
          From
          <Input
            type="date"
            value={from}
            max={to || undefined}
            onChange={(event) => setFrom(event.target.value)}
          />
        </label>
        <label className="grid gap-2 text-xs text-muted-foreground">
          To
          <Input
            type="date"
            value={to}
            min={from || undefined}
            onChange={(event) => setTo(event.target.value)}
          />
        </label>
      </div>
      <Tabs defaultValue="attendance">
        <TabsList aria-label="History category">
          <TabsTrigger value="attendance">Attendance</TabsTrigger>
          <TabsTrigger value="meetings">Meetings</TabsTrigger>
        </TabsList>
        {(["attendance", "meetings"] as const).map((category) => (
          <TabsContent key={category} value={category} className="mt-6">
            {category === "attendance" ? (
              <AttendanceHistory key={`${from}:${to}`} from={from} to={to} />
            ) : (
              <MeetingHistory />
            )}
          </TabsContent>
        ))}
      </Tabs>
    </section>
  );
}
