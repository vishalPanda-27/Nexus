import type { BoardTask, TaskStatus } from "./contracts";

export const BOARD_COLUMNS: TaskStatus[] = [
  "TODO",
  "IN_PROGRESS",
  "SUBMITTED",
  "REVISION",
  "COMPLETED",
];

export function filterTasks(
  tasks: BoardTask[],
  search: string,
  projectId: string,
  mine: boolean,
  userId?: string,
) {
  const term = search.trim().toLocaleLowerCase();
  return tasks.filter(
    (item) =>
      (!projectId || item.projectId === projectId) &&
      (!mine || item.task.assignees.some((person) => person.id === userId)) &&
      (!term ||
        [
          item.task.title,
          item.projectTitle,
          item.stageName,
          ...item.task.assignees.map((a) => a.name),
        ].some((text) => text.toLocaleLowerCase().includes(term))),
  );
}

export function workMetrics(tasks: BoardTask[]) {
  return {
    open: tasks.filter((t) => t.task.status !== "COMPLETED").length,
    review: tasks.filter((t) => t.task.status === "SUBMITTED").length,
    approved: tasks.filter((t) => t.task.status === "COMPLETED").length,
    locked: tasks.filter((t) => t.stageStatus === "LOCKED").length,
  };
}
