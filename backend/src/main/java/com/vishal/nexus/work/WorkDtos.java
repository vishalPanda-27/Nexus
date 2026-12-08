package com.vishal.nexus.work;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.time.*;
import java.util.List;
public final class WorkDtos {
 private WorkDtos(){}
 public record Person(String id,String name){}
 public record StageInput(@NotBlank @Size(max=120) String name,@Size(max=2000) String description){}
 public record ProjectInput(@NotBlank @Size(max=160) String title,@Size(max=4000) String description,@NotEmpty @Size(max=20) List<@Valid StageInput> stages){}
 public record TaskInput(@NotBlank String stageId,@NotBlank @Size(max=160) String title,@Size(max=4000) String description,LocalDate dueDate,@NotNull @Size(max=20) List<@NotBlank String> assigneeIds){}
 public record AssignInput(@NotNull @Size(max=20) List<@NotBlank String> assigneeIds){}
 public record SubmitInput(@NotBlank @Size(max=4000) String notes,@Size(max=500) String link){}
 public record ReviewInput(@NotNull @Min(1) @Max(5) Integer rating,@NotBlank @Pattern(regexp="APPROVED|REVISION") String decision,@Size(max=2000) String feedback){}
 public record Submission(String id,Person submitter,String notes,String link,Instant submittedAt){}
 public record Review(Person reviewer,int rating,String decision,String feedback,Instant reviewedAt){}
 public record Task(String id,String stageId,String title,String description,LocalDate dueDate,String status,List<Person> assignees,
  Submission latestSubmission,Review latestReview,List<Review> reviews,boolean canWork,boolean canReview,Instant updatedAt){}
 public record Stage(String id,int position,String name,String description,String status,int totalTasks,int completedTasks,Double averageRating,List<Task> tasks){}
 public record ProjectSummary(String id,String title,String description,String status,Person manager,int totalStages,int completedStages,String currentStage,int totalTasks,int completedTasks,boolean canManage,Instant updatedAt){}
 public record ProjectDetail(ProjectSummary project,List<Stage> stages){}
 public record BoardTask(String projectId,String projectTitle,String stageName,String stageStatus,boolean canManage,Task task){}
 public record MyTask(String projectId,String projectTitle,String stageName,String stageStatus,Task task){}
}
