import type { ReactNode } from "react";
import { Link } from "@tanstack/react-router";
import { ArrowUpRight, ShieldCheck, Zap } from "lucide-react";
import visual from "@/assets/nexus-time-network.jpg";

export function AuthLayout({ children }: { children: ReactNode }) {
  return <main className="grid min-h-svh lg:grid-cols-2">
    <section className="relative flex flex-col border-b border-border bg-panel px-7 py-7 lg:min-h-svh lg:border-b-0 lg:border-r lg:px-14 lg:py-10">
      <Link to="/" className="flex w-fit items-center gap-2.5" aria-label="NEXUS home"><Zap className="size-7 fill-primary text-primary" /><span className="font-display text-2xl font-bold">NEXUS</span></Link>
      <div className="mt-10 hidden lg:mt-16 lg:block"><p className="mb-5 font-mono text-xs text-primary">WORKFORCE COORDINATION</p><h1 className="font-display text-4xl leading-tight font-semibold lg:text-5xl">Your people.<br />Your time.<br /><span className="text-primary">In sync.</span></h1><p className="mt-5 max-w-sm text-sm leading-6 text-muted-foreground">One connected workspace for the people, schedules, and work that move your team forward.</p></div>
      <img src={visual} alt="Precision clock connected to team calendars by cyan pathways" width={1024} height={1024} className="mx-auto hidden aspect-square w-full max-w-[420px] object-contain lg:block" />
      <div className="mt-auto hidden items-center justify-between border-t border-border pt-6 text-xs text-muted-foreground lg:flex"><span className="flex items-center gap-2"><ShieldCheck className="size-4 text-primary" />Connected teams. Coordinated work.</span><ArrowUpRight className="size-4" /></div>
    </section>
    <section className="flex min-w-0 flex-col px-6 py-8 sm:px-12 lg:px-16 lg:py-10">
      <div className="mb-8 flex items-center justify-end gap-2 font-mono text-[11px] text-muted-foreground"><ShieldCheck className="size-3.5 text-primary" />NEXUS ACCOUNT</div>
      <div className="my-auto w-full max-w-[440px] self-center py-5 motion-safe:animate-in motion-safe:fade-in motion-safe:duration-300">{children}</div>
      <footer className="mt-8 flex flex-wrap justify-between gap-2 border-t border-border pt-5 text-[11px] text-muted-foreground"><span>© {new Date().getUTCFullYear()} NEXUS</span><span>Workforce coordination</span></footer>
    </section>
  </main>;
}