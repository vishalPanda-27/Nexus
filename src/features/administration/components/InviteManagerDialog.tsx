import { useState, type FormEvent } from "react";
import { MailPlus } from "lucide-react";
import { Button } from "@/components/ui/button";
import {
  Dialog,
  DialogContent,
  DialogDescription,
  DialogHeader,
  DialogTitle,
  DialogTrigger,
} from "@/components/ui/dialog";
import { Input } from "@/components/ui/input";
import { Label } from "@/components/ui/label";
import { EXPIRY_OPTIONS, validateInviteEmail } from "../contracts";

/** Stage 1: validated form only. Issuing is disabled until the admin invitation API exists. */
export function InviteManagerDialog() {
  const [open, setOpen] = useState(false);
  const [email, setEmail] = useState("");
  const [expiry, setExpiry] = useState<number>(72);
  const [error, setError] = useState<string | null>(null);
  const [checked, setChecked] = useState(false);
  function submit(e: FormEvent) {
    e.preventDefault();
    const problem = validateInviteEmail(email);
    setError(problem);
    setChecked(!problem);
  }
  return (
    <Dialog
      open={open}
      onOpenChange={(o) => {
        setOpen(o);
        if (!o) {
          setEmail("");
          setError(null);
          setChecked(false);
        }
      }}
    >
      <DialogTrigger asChild>
        <Button>
          <MailPlus aria-hidden="true" />
          Invite manager
        </Button>
      </DialogTrigger>
      <DialogContent>
        <DialogHeader>
          <DialogTitle className="font-display">Invite a manager</DialogTitle>
          <DialogDescription>
            The recipient uses a single-use code to create a manager account.
          </DialogDescription>
        </DialogHeader>
        <form onSubmit={submit} noValidate className="space-y-4">
          <div className="space-y-2">
            <Label htmlFor="invite-email">Manager email</Label>
            <Input
              id="invite-email"
              type="email"
              autoComplete="off"
              value={email}
              aria-invalid={!!error}
              aria-describedby={error ? "invite-email-error" : undefined}
              onChange={(e) => {
                setEmail(e.target.value);
                setChecked(false);
              }}
            />
            {error && (
              <p id="invite-email-error" className="text-sm text-destructive">
                {error}
              </p>
            )}
          </div>
          <fieldset className="space-y-2">
            <legend className="text-sm font-medium">Expires after</legend>
            <div className="grid grid-cols-3 gap-2">
              {EXPIRY_OPTIONS.map((h) => (
                <Button
                  key={h}
                  type="button"
                  variant={expiry === h ? "default" : "outline"}
                  aria-pressed={expiry === h}
                  onClick={() => setExpiry(h)}
                >
                  {h < 48 ? `${h} hours` : `${h / 24} days`}
                </Button>
              ))}
            </div>
          </fieldset>
          {checked && (
            <p
              role="status"
              className="border border-border bg-muted p-3 text-sm text-muted-foreground"
            >
              Details are valid. Issuing invitations will be enabled when the administration service
              is connected.
            </p>
          )}
          <Button type="submit" className="w-full">
            Check details
          </Button>
        </form>
      </DialogContent>
    </Dialog>
  );
}
