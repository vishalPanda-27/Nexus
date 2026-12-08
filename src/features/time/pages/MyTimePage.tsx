import { Tabs, TabsContent, TabsList, TabsTrigger } from "@/components/ui/tabs";
import { AvailabilitySection } from "../availability/AvailabilitySection";
import { AttendancePanel } from "../components/AttendancePanel";
import { AttendanceSummary } from "../components/AttendanceSummary";

export function MyTimePage() {
  return (
    <div className="space-y-10">
      <section>
        <div className="flex flex-wrap items-center justify-between gap-4">
          <h2 className="font-display text-2xl font-semibold">My Time</h2>
        </div>
        <div className="mt-6">
          <AttendancePanel />
        </div>
      </section>
      <section className="border-t border-border pt-6">
        <h3 className="mb-4 font-display text-lg">Attendance summary</h3>
        <Tabs defaultValue="daily">
          <TabsList aria-label="Attendance summary period">
            <TabsTrigger value="daily">Daily</TabsTrigger>
            <TabsTrigger value="weekly">Weekly</TabsTrigger>
            <TabsTrigger value="monthly">Monthly</TabsTrigger>
          </TabsList>
          {["daily", "weekly", "monthly"].map((period) => (
            <TabsContent key={period} value={period}>
              <AttendanceSummary period={period} />
            </TabsContent>
          ))}
        </Tabs>
      </section>
      <section className="border-t border-border pt-6">
        <AvailabilitySection />
      </section>
    </div>
  );
}
