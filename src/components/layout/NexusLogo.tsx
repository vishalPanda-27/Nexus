import { Link } from "@tanstack/react-router";
import { Zap } from "lucide-react";

export function NexusLogo() {
  return (
    <Link to="/dashboard" className="flex items-center gap-2" aria-label="NEXUS home">
      <Zap className="size-5 fill-primary text-primary" />
      <span className="font-display text-lg font-bold tracking-tight text-foreground">NEXUS</span>
    </Link>
  );
}
