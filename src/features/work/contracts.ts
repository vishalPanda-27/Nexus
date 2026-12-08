export type StageStatus = "LOCKED" | "ACTIVE" | "COMPLETED";
export type TaskStatus = "TODO" | "IN_PROGRESS" | "SUBMITTED" | "REVISION" | "COMPLETED";
export type ReviewDecision = "APPROVED" | "REVISION";
export interface WorkPerson {
  id: string;
  name: string;
}
export interface WorkSubmission {
  id: string;
  submitter: WorkPerson;
  notes: string;
  link: string;
  submittedAt: string;
}
export interface WorkReview {
  reviewer: WorkPerson;
  rating: number;
  decision: ReviewDecision;
  feedback: string;
  reviewedAt: string;
}
export interface WorkTask {
  id: string;
  stageId: string;
  title: string;
  description: string;
  dueDate: string | null;
  status: TaskStatus;
  assignees: WorkPerson[];
  latestSubmission: WorkSubmission | null;
  latestReview: WorkReview | null;
  reviews: WorkReview[];
  canWork: boolean;
  canReview: boolean;
  updatedAt: string;
}
export interface WorkStage {
  id: string;
  position: number;
  name: string;
  description: string;
  status: StageStatus;
  totalTasks: number;
  completedTasks: number;
  averageRating: number | null;
  tasks: WorkTask[];
}
export interface ProjectSummary {
  id: string;
  title: string;
  description: string;
  status: "ACTIVE" | "COMPLETED";
  manager: WorkPerson;
  totalStages: number;
  completedStages: number;
  currentStage: string | null;
  totalTasks: number;
  completedTasks: number;
  canManage: boolean;
  updatedAt: string;
}
export interface ProjectDetail {
  project: ProjectSummary;
  stages: WorkStage[];
}
export interface MyTask {
  projectId: string;
  projectTitle: string;
  stageName: string;
  stageStatus: StageStatus;
  task: WorkTask;
}
export interface BoardTask extends MyTask {
  canManage: boolean;
}

export const TASK_LABEL: Record<TaskStatus, string> = {
  TODO: "To do",
  IN_PROGRESS: "In progress",
  SUBMITTED: "In review",
  REVISION: "Needs revision",
  COMPLETED: "Approved",
};
