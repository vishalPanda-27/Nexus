import { describe, expect, it } from "vitest";
import { filterTasks, workMetrics } from "@/features/work/board";
import type { BoardTask } from "@/features/work/contracts";

const task = (
  id: string,
  status: BoardTask["task"]["status"],
  stageStatus: BoardTask["stageStatus"],
): BoardTask => ({
  projectId: id,
  projectTitle: `Project ${id}`,
  stageName: "Design",
  stageStatus,
  canManage: false,
  task: {
    id,
    stageId: id,
    title: `Task ${id}`,
    description: "",
    dueDate: null,
    status,
    assignees: [{ id, name: `Person ${id}` }],
    latestSubmission: null,
    latestReview: null,
    reviews: [],
    canWork: false,
    canReview: false,
    updatedAt: "2026-11-19T09:00:00Z",
  },
});
describe("Work board data", () => {
  const data = [
    task("a", "SUBMITTED", "ACTIVE"),
    task("b", "COMPLETED", "COMPLETED"),
    task("c", "REVISION", "ACTIVE"),
    task("d", "TODO", "LOCKED"),
  ];
  it("counts submitted as review, revisions as open and locked stages separately", () => {
    expect(workMetrics(data)).toEqual({ open: 3, review: 1, approved: 1, locked: 1 });
  });
  it("filters personal assignments without including another employee", () => {
    expect(filterTasks(data, "", "", true, "a").map((t) => t.task.id)).toEqual(["a"]);
  });
  it("combines project and case-insensitive person search", () => {
    expect(filterTasks(data, "PERSON B", "b", false).map((t) => t.task.id)).toEqual(["b"]);
    expect(filterTasks(data, "PERSON B", "a", false)).toEqual([]);
  });
});
