import { useState } from "react";
import { Link, useNavigate } from "@tanstack/react-router";
import { useForm } from "react-hook-form";
import { zodResolver } from "@hookform/resolvers/zod";
import { Input } from "@/components/ui/input";
import { Checkbox } from "@/components/ui/checkbox";
import { loginSchema, dashboardFor, type LoginRequest } from "./contracts";
import { authService } from "./service";
import { PasswordInput } from "./PasswordInput";
import { Field, FormError, SubmitButton } from "./FormParts";

export function LoginForm() {
  const navigate = useNavigate();
  const [error, setError] = useState("");
  const { register, handleSubmit, setValue, watch, formState: { errors, isSubmitting } } = useForm<LoginRequest>({ resolver: zodResolver(loginSchema), defaultValues: { email: "", password: "", rememberMe: false } });
  return <><p className="mb-3 font-mono text-xs text-primary">WELCOME BACK</p><h2 className="font-display text-3xl font-semibold">Sign in to NEXUS</h2><p className="mt-3 mb-8 text-sm text-muted-foreground">Good to have you back. Let’s get in sync.</p>
    <form noValidate className="space-y-5" onSubmit={handleSubmit(async (values) => { setError(""); try { const session = await authService.login(values); await navigate({ to: dashboardFor(session.user.roles) }); } catch (err) { setError(err instanceof Error ? err.message : "Unable to sign in."); } })}>
      <Field id="email" label="Email address" error={errors.email?.message}><Input id="email" autoComplete="username" type="email" maxLength={254} placeholder="you@company.com" className="h-11 bg-panel" aria-invalid={Boolean(errors.email)} aria-describedby={errors.email ? "email-error" : undefined} {...register("email")} /></Field>
      <Field id="password" label="Password" error={errors.password?.message}><PasswordInput id="password" autoComplete="current-password" maxLength={72} placeholder="Enter your password" aria-invalid={Boolean(errors.password)} aria-describedby={errors.password ? "password-error" : undefined} {...register("password")} /></Field>
      <div className="flex flex-wrap items-center justify-between gap-3 text-xs"><label className="flex items-center gap-2"><Checkbox checked={watch("rememberMe")} onCheckedChange={(value) => setValue("rememberMe", value === true)} />Remember me</label><Link to="/forgot-password" className="text-primary hover:underline">Forgot password?</Link></div>
      <FormError message={error} /><SubmitButton pending={isSubmitting}>{isSubmitting ? "Signing in…" : "Sign in"}</SubmitButton>
    </form><p className="mt-6 text-center text-sm text-muted-foreground">New to NEXUS? <Link to="/signup" className="font-medium text-primary hover:underline">Create an account</Link></p>
  </>;
}