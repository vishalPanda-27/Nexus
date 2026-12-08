import { QueryClient } from "@tanstack/react-query";
import { createRouter } from "@tanstack/react-router";
import { describe, expect, it } from "vitest";
import { routeTree } from "@/routeTree.gen";

describe("Time subspaces inherit the existing workspace authentication gate", () => {
  it.each([
    ["/time", "/_workspace/time/"],
    ["/time/my-time", "/_workspace/time/my-time"],
    ["/time/meetings", "/_workspace/time/meetings"],
    ["/time/history", "/_workspace/time/history"],
  ])("matches %s inside the guarded workspace", (path, leaf) => {
    const router = createRouter({ routeTree, context: { queryClient: new QueryClient() } });
    const matches = router.matchRoutes(path);
    expect(matches.at(-1)?.routeId).toBe(leaf);
    expect(matches.map((match) => match.routeId)).toContain("/_workspace");
    expect(router.routesById["/_workspace"].options.beforeLoad).toBeTypeOf("function");
  });
});
