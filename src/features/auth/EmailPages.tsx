import { useEffect, useRef, useState } from "react";
import { Link } from "@tanstack/react-router";
import { MailCheck, ShieldCheck } from "lucide-react";
import { useForm } from "react-hook-form";
import { zodResolver } from "@hookform/resolvers/zod";
import { z } from "zod";
import { Input } from "@/components/ui/input";
import { Button } from "@/components/ui/button";
import { emailSchema, passwordSchema } from "./contracts";
import { authService } from "./service";
import { Field, FormError, SubmitButton } from "./FormParts";
import { PasswordInput } from "./PasswordInput";

const schema = z.object({ email: emailSchema });
export function EmailRequestPage({ mode }: { mode: "forgot" | "pending" }) {
  const [error, setError] = useState(""); const [success, setSuccess] = useState(false);
  const { register, handleSubmit, formState: { errors, isSubmitting } } = useForm<{ email: string }>({ resolver: zodResolver(schema) });
  return <><MailCheck className="mb-6 size-9 text-primary" /><h2 className="font-display text-3xl font-semibold">{mode === "forgot" ? "Forgot your password?" : "Check your inbox"}</h2><p className="mt-3 mb-7 text-sm leading-6 text-muted-foreground">{mode === "forgot" ? "Enter your email to request a password reset link." : "After account creation, verify your email before signing in. Manager access also requires administrator authorization."}</p>
    {success ? <div role="status" className="border border-primary/30 bg-primary/5 p-4 text-sm leading-6">{mode === "forgot" ? "If an eligible account exists, a password reset link will be sent to that address." : "If the account is eligible, a verification email will be sent. Check your inbox and spam folder."}</div> : <form noValidate className="space-y-5" onSubmit={handleSubmit(async ({ email }) => { setError(""); try { if (mode === "forgot") await authService.forgot(email); else await authService.resend(email); setSuccess(true); } catch (err) { setError(err instanceof Error ? err.message : "Unable to send email."); } })}><Field id="email" label="Email address" error={errors.email?.message}><Input id="email" type="email" autoComplete="email" placeholder="you@company.com" className="h-11 bg-panel" maxLength={254} {...register("email")} /></Field><FormError message={error} /><SubmitButton pending={isSubmitting}>{isSubmitting ? "Sending…" : mode === "forgot" ? "Send reset link" : "Resend verification email"}</SubmitButton></form>}
    {success && <Button variant="link" className="mt-3 px-0" onClick={() => setSuccess(false)}>Use another email</Button>}<p className="mt-7 text-sm"><Link to="/login" className="text-primary hover:underline">Back to sign in</Link></p></>;
}

export function VerifyEmailPage({ token }: { token?: string | undefined }) {
  const started = useRef(false); const [state, setState] = useState<"pending" | "success" | "error">("pending"); const [error, setError] = useState("");
  useEffect(() => { if (started.current) return; started.current = true; if (!token) { setState("error"); setError("This verification link is missing a token."); return; } authService.verify(token).then(() => setState("success")).catch((err: unknown) => { setState("error"); setError(err instanceof Error ? err.message : "This verification link is invalid or expired."); }); }, [token]);
  return <><ShieldCheck className="mb-6 size-9 text-primary" /><h2 className="font-display text-3xl font-semibold">{state === "pending" ? "Verifying your email…" : state === "success" ? "Email verified" : "Verification unsuccessful"}</h2><div className="mt-5" role="status">{state === "success" ? <p className="text-sm text-muted-foreground">Your email is verified. Sign in once your account is enabled.</p> : <FormError message={error} />}</div><div className="mt-7 flex flex-wrap gap-3"><Button asChild><Link to="/login">Back to sign in</Link></Button>{state === "error" && <Button asChild variant="outline"><Link to="/verification-pending">Request a new link</Link></Button>}</div></>;
}

const resetSchema = z.object({ password: passwordSchema, confirmPassword: z.string() }).refine((values) => values.password === values.confirmPassword, { path: ["confirmPassword"], message: "Passwords do not match." });
export function ResetPasswordPage({ token }: { token?: string | undefined }) {
  const [success, setSuccess] = useState(false); const [error, setError] = useState("");
  const { register, handleSubmit, formState: { errors, isSubmitting } } = useForm<z.infer<typeof resetSchema>>({ resolver: zodResolver(resetSchema) });
  return <><h2 className="font-display text-3xl font-semibold">Set a new password</h2><p className="mt-3 mb-7 text-sm text-muted-foreground">Choose a strong password for your NEXUS account.</p>{success ? <p role="status">Password updated. You can now sign in.</p> : !token ? <FormError message="This reset link is missing a token. Request a new password reset email." /> : <form noValidate className="space-y-5" onSubmit={handleSubmit(async ({ password }) => { setError(""); try { await authService.reset(token, password); setSuccess(true); } catch (err) { setError(err instanceof Error ? err.message : "Unable to reset password."); } })}><Field id="password" label="New password" error={errors.password?.message}><PasswordInput id="password" autoComplete="new-password" maxLength={72} {...register("password")} /></Field><Field id="confirmPassword" label="Confirm password" error={errors.confirmPassword?.message}><PasswordInput id="confirmPassword" autoComplete="new-password" maxLength={72} {...register("confirmPassword")} /></Field><FormError message={error} /><SubmitButton pending={isSubmitting}>Update password</SubmitButton></form>}<Link to="/login" className="mt-7 block text-sm text-primary hover:underline">Back to sign in</Link></>;
}