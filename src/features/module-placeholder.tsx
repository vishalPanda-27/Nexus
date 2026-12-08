import { ComingSoon } from "@/components/layout/ComingSoon";
import { PageContainer } from "@/components/layout/PageContainer";
import { WorkspaceHeader } from "@/components/layout/WorkspaceHeader";

export interface ModuleDefinition {
  code: string;
  title: string;
  description: string;
  phase: string;
  capabilities: string[];
}

/** Shared placeholder page used by every not-yet-built feature module. */
export function ModulePlaceholderPage({ module }: { module: ModuleDefinition }) {
  return (
    <PageContainer>
      <WorkspaceHeader
        eyebrow={`Module ${module.code} / ${module.title}`}
        title={module.title}
        description={module.description}
        breadcrumbs={[{ label: "Nexus", to: "/dashboard" }, { label: module.title }]}
      />
      <ComingSoon phase={module.phase} capabilities={module.capabilities} />
    </PageContainer>
  );
}
