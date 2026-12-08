import { Link } from "@tanstack/react-router";
import { Fragment, type ReactNode } from "react";

import {
  Breadcrumb,
  BreadcrumbItem,
  BreadcrumbLink,
  BreadcrumbList,
  BreadcrumbPage,
  BreadcrumbSeparator,
} from "@/components/ui/breadcrumb";

export interface Crumb {
  label: string;
  to?: "/dashboard";
}

interface WorkspaceHeaderProps {
  /** Technical eyebrow, e.g. "MODULE 01 / TIME" */
  eyebrow: string;
  title: string;
  description?: string;
  breadcrumbs?: Crumb[];
  actions?: ReactNode;
}

export function WorkspaceHeader({
  eyebrow,
  title,
  description,
  breadcrumbs,
  actions,
}: WorkspaceHeaderProps) {
  return (
    <header className="mb-10 border-b border-border pb-8">
      {breadcrumbs && breadcrumbs.length > 0 && (
        <Breadcrumb className="mb-6">
          <BreadcrumbList className="label-tech text-[10px]">
            {breadcrumbs.map((c, i) => (
              <Fragment key={c.label}>
                {i > 0 && <BreadcrumbSeparator />}
                <BreadcrumbItem>
                  {c.to ? (
                    <BreadcrumbLink asChild>
                      <Link to={c.to} className="hover:text-primary">
                        {c.label}
                      </Link>
                    </BreadcrumbLink>
                  ) : (
                    <BreadcrumbPage className="text-foreground">{c.label}</BreadcrumbPage>
                  )}
                </BreadcrumbItem>
              </Fragment>
            ))}
          </BreadcrumbList>
        </Breadcrumb>
      )}
      <div className="flex flex-wrap items-end justify-between gap-6">
        <div>
          <p className="label-tech flex items-center gap-3 text-primary">
            <span className="h-px w-10 bg-primary" />
            {eyebrow}
          </p>
          <h1 className="mt-4 font-display text-4xl font-bold uppercase leading-[0.95] tracking-tight text-foreground sm:text-5xl md:text-6xl">
            {title}
          </h1>
          {description && (
            <p className="mt-4 max-w-2xl text-base text-muted-foreground">{description}</p>
          )}
        </div>
        {actions}
      </div>
    </header>
  );
}
