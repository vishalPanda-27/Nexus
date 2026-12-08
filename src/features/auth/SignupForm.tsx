import { useState } from "react";
import { Link, useNavigate } from "@tanstack/react-router";
import { useForm } from "react-hook-form";
import { zodResolver } from "@hookform/resolvers/zod";
import { Input } from "@/components/ui/input";
import { Checkbox } from "@/components/ui/checkbox";
import { signupSchema, type SignupValues } from "./contracts";
import { authService } from "./service";
import { PasswordInput } from "./PasswordInput";
import { RoleSelector } from "./RoleSelector";
import { Field, FormError, SubmitButton } from "./FormParts";

export function SignupForm() {
  const navigate = useNavigate(); const [error, setError] = useState("");
  const { register, handleSubmit, watch, setValue, formState: { errors, isSubmitting } } = useForm<SignupValues>({ resolver: zodResolver(signupSchema), defaultValues: { fullName: "", email: "", password: "", confirmPassword: "", role: "EMPLOYEE", invitationCode: "", terms: false } });
  return <><p className="mb-3 font-mono text-xs text-primary">YOUR NEXT CHAPTER</p><h2 className="font-display text-3xl font-semibold">Create your account</h2><p className="mt-3 mb-7 text-sm text-muted-foreground">Join your team’s connected workspace.</p><form noValidate className="space-y-4" onSubmit={handleSubmit(async ({ confirmPassword: _confirmPassword, terms: _terms, ...values }) => { setError(""); try { await authService.register({ ...values, termsAccepted: true }); await navigate({ to: "/verification-pending" }); } catch (err) { setError(err instanceof Error ? err.message : "Unable to create your account."); } })}>
    <Field id="fullName" label="Full name" error={errors.fullName?.message}><Input className="h-11 bg-panel" id="fullName" placeholder="Your full name" autoComplete="name" maxLength={100} {...register("fullName")} aria-invalid={Boolean(errors.fullName)} /></Field>
    <Field id="email" label="Work email" error={errors.email?.message}><Input className="h-11 bg-panel" id="email" type="email" placeholder="you@company.com" autoComplete="username" maxLength={254} {...register("email")} aria-invalid={Boolean(errors.email)} /></Field>
    <div className="grid gap-4 sm:grid-cols-2"><Field id="password" label="Password" error={errors.password?.message}><PasswordInput id="password" placeholder="12+ characters" autoComplete="new-password" maxLength={72} {...register("password")} aria-invalid={Boolean(errors.password)} /></Field><Field id="confirmPassword" label="Confirm password" error={errors.confirmPassword?.message}><PasswordInput id="confirmPassword" placeholder="Repeat password" autoComplete="new-password" maxLength={72} {...register("confirmPassword")} aria-invalid={Boolean(errors.confirmPassword)} /></Field></div>
    <div className="space-y-2"><p className="text-xs font-medium">Account type</p><RoleSelector value={watch("role")} onChange={(role) => setValue("role", role, { shouldValidate: true })} /></div>
    {watch("role") === "MANAGER" && <Field id="invitationCode" label="Manager invitation code" error={errors.invitationCode?.message}><Input id="invitationCode" className="h-11 bg-panel" maxLength={128} placeholder="Code from your administrator" {...register("invitationCode")} /><p className="text-xs text-muted-foreground">Your administrator must authorize manager access.</p></Field>}
    <div><label className="flex items-start gap-2 text-xs leading-5 text-muted-foreground"><Checkbox className="mt-0.5" checked={watch("terms")} onCheckedChange={(value) => setValue("terms", value === true, { shouldValidate: true })} />I agree to the terms and conditions.</label>{errors.terms && <p role="alert" className="mt-2 text-xs text-destructive">{errors.terms.message}</p>}</div>
    <FormError message={error} /><SubmitButton pending={isSubmitting}>{isSubmitting ? "Creating account…" : "Create account"}</SubmitButton>
  </form><p className="mt-6 text-center text-sm text-muted-foreground">Already have an account? <Link to="/login" className="text-primary hover:underline">Sign in</Link></p></>;
}