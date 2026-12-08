package com.vishal.nexus.work;
import com.vishal.nexus.common.*;
import com.vishal.nexus.security.*;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
@RestController @RequestMapping(ApiPaths.API_V1+"/work") @PreAuthorize("hasRole('EMPLOYEE')")
public class


WorkController {
 private final WorkService service;
 public WorkController(WorkService service){this.service=service;}
 private static boolean admin(AuthenticatedPrincipal p){return p.roles().contains(Role.ADMIN);}
 @GetMapping("/projects") public ApiResponse<List<WorkDtos.ProjectSummary>> list(@AuthenticationPrincipal AuthenticatedPrincipal p){return ApiResponse.success(service.list(p.subject(),admin(p)));}
 @GetMapping("/projects/{id}") public ApiResponse<WorkDtos.ProjectDetail> detail(@AuthenticationPrincipal AuthenticatedPrincipal p,@PathVariable String id){return ApiResponse.success(service.detail(p.subject(),admin(p),id));}
 @PreAuthorize("hasRole('MANAGER')") @PostMapping("/projects") public ApiResponse<WorkDtos.ProjectDetail> create(@AuthenticationPrincipal AuthenticatedPrincipal p,@Valid @RequestBody WorkDtos.ProjectInput in){return ApiResponse.success(service.create(p.subject(),in));}
 @PreAuthorize("hasRole('MANAGER')") @PostMapping("/projects/{id}/stages") public ApiResponse<WorkDtos.ProjectDetail> stage(@AuthenticationPrincipal AuthenticatedPrincipal p,@PathVariable String id,@Valid @RequestBody WorkDtos.StageInput in){return ApiResponse.success(service.addStage(p.subject(),admin(p),id,in));}
 @PreAuthorize("hasRole('MANAGER')") @PostMapping("/projects/{id}/tasks") public ApiResponse<WorkDtos.ProjectDetail> task(@AuthenticationPrincipal AuthenticatedPrincipal p,@PathVariable String id,@Valid @RequestBody WorkDtos.TaskInput in){return ApiResponse.success(service.addTask(p.subject(),admin(p),id,in));}
 @PreAuthorize("hasRole('MANAGER')") @PutMapping("/tasks/{id}/assignees") public ApiResponse<WorkDtos.ProjectDetail> assign(@AuthenticationPrincipal AuthenticatedPrincipal p,@PathVariable String id,@Valid @RequestBody WorkDtos.AssignInput in){return ApiResponse.success(service.assign(p.subject(),admin(p),id,in));}
 @PreAuthorize("hasRole('MANAGER')") @PostMapping("/tasks/{id}/review") public ApiResponse<WorkDtos.ProjectDetail> review(@AuthenticationPrincipal AuthenticatedPrincipal p,@PathVariable String id,@Valid @RequestBody WorkDtos.ReviewInput in){return ApiResponse.success(service.review(p.subject(),admin(p),id,in));}
 @GetMapping("/tasks") public ApiResponse<List<WorkDtos.BoardTask>> board(@AuthenticationPrincipal AuthenticatedPrincipal p){return ApiResponse.success(service.board(p.subject(),admin(p)));}
 @GetMapping("/my-tasks") public ApiResponse<List<WorkDtos.MyTask>> mine(@AuthenticationPrincipal AuthenticatedPrincipal p){return ApiResponse.success(service.myTasks(p.subject()));}
 @PostMapping("/tasks/{id}/start") public ApiResponse<WorkDtos.MyTask> start(@AuthenticationPrincipal AuthenticatedPrincipal p,@PathVariable String id){return ApiResponse.success(service.start(p.subject(),id));}
 @PostMapping("/tasks/{id}/submit") public ApiResponse<WorkDtos.MyTask> submit(@AuthenticationPrincipal AuthenticatedPrincipal p,@PathVariable String id,@Valid @RequestBody WorkDtos.SubmitInput in){return ApiResponse.success(service.submit(p.subject(),id,in));}
}
