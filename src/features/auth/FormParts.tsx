import type { ReactNode } from "react";
import { LoaderCircle, ArrowRight } from "lucide-react";
import { Label } from "@/components/ui/label";
import { Button } from "@/components/ui/button";

export function Field({ id, label, error, children }: { id: string; label: string; error?: string | undefined; children: ReactNode }) {
  return <div className="space-y-2"><Label htmlFor={id} className="text-xs font-medium">{label}</Label>{children}{error && <p id={`${id}-error`} role="alert" className="text-xs text-destructive">{error}</p>}</div>;
}
export function FormError({ message }: { message: string }) { return message ? <p role="alert" className="rounded-sm border border-destructive/40 bg-destructive/5 p-3 text-sm text-destructive">{message}</p> : null; }
export function SubmitButton({ pending, children }: { pending: boolean; children: ReactNode }) { return <Button type="submit" disabled={pending} className="h-11 w-full">{pending ? <LoaderCircle className="animate-spin" /> : null}{children}{!pending && <ArrowRight className="ml-auto" />}</Button>; }