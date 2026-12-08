import { UserRound, UsersRound } from "lucide-react";
import { RadioGroup, RadioGroupItem } from "@/components/ui/radio-group";

export function RoleSelector({ value, onChange }: { value: "EMPLOYEE" | "MANAGER"; onChange: (role: "EMPLOYEE" | "MANAGER") => void }) {
  return <RadioGroup aria-label="Account role" value={value} onValueChange={(role) => { if (role === "EMPLOYEE" || role === "MANAGER") onChange(role); }} className="grid grid-cols-2 gap-3">
    {(["EMPLOYEE", "MANAGER"] as const).map((role) => <label key={role} htmlFor={`role-${role}`} className={`flex cursor-pointer items-center gap-3 rounded-sm border p-3 ${value === role ? "border-primary bg-primary/5" : "border-border bg-panel"}`}>
      <RadioGroupItem id={`role-${role}`} value={role} />{role === "EMPLOYEE" ? <UserRound className="size-4 text-primary" /> : <UsersRound className="size-4 text-muted-foreground" />}<span className="min-w-0"><span className="block text-sm">{role === "EMPLOYEE" ? "Employee" : "Manager"}</span><span className="block text-[10px] text-muted-foreground">{role === "EMPLOYEE" ? "Standard account" : "Invitation only"}</span></span>
    </label>)}
  </RadioGroup>;
}