import { forwardRef, useState, type ComponentProps } from "react";
import { Eye, EyeOff } from "lucide-react";
import { Input } from "@/components/ui/input";
import { Button } from "@/components/ui/button";

export const PasswordInput = forwardRef<HTMLInputElement, ComponentProps<typeof Input>>(function PasswordInput(props, ref) {
  const [visible, setVisible] = useState(false);
  return <div className="relative"><Input {...props} ref={ref} type={visible ? "text" : "password"} className="h-11 bg-panel pr-12" /><Button type="button" variant="ghost" size="icon" onClick={() => setVisible(!visible)} aria-label={visible ? "Hide password" : "Show password"} title={visible ? "Hide password" : "Show password"} aria-pressed={visible} className="absolute top-1 right-1 text-muted-foreground">{visible ? <EyeOff /> : <Eye />}</Button></div>;
});