package com.vishal.nexus.meeting;
import com.vishal.nexus.common.*;
import com.vishal.nexus.security.*;
import jakarta.validation.Valid;
import java.time.LocalDate;
import java.util.List;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
@RestController @RequestMapping(ApiPaths.API_V1+"/meetings") @PreAuthorize("hasRole('EMPLOYEE')")
public class MeetingController {
 private final MeetingService service;
 public MeetingController(MeetingService service){this.service=service;}
 private static boolean admin(AuthenticatedPrincipal p){return p.roles().contains(Role.ADMIN);}
 @GetMapping public ApiResponse<MeetingDtos.Calendar> calendar(@AuthenticationPrincipal AuthenticatedPrincipal p,
  @RequestParam @DateTimeFormat(iso=DateTimeFormat.ISO.DATE) LocalDate from,@RequestParam @DateTimeFormat(iso=DateTimeFormat.ISO.DATE) LocalDate to){return ApiResponse.success(service.calendar(p.subject(),admin(p),from,to));}
 @GetMapping("/summary") public ApiResponse<MeetingDtos.Summary> summary(@AuthenticationPrincipal AuthenticatedPrincipal p){return ApiResponse.success(service.summary(p.subject(),admin(p)));}
 @GetMapping("/history") public ApiResponse<MeetingDtos.Page> history(@AuthenticationPrincipal AuthenticatedPrincipal p,@RequestParam(defaultValue="0")int page,@RequestParam(defaultValue="20")int size){return ApiResponse.success(service.past(p.subject(),admin(p),page,size));}
 @GetMapping("/participants") public ApiResponse<List<MeetingDtos.Directory>> directory(@AuthenticationPrincipal AuthenticatedPrincipal p,@RequestParam(defaultValue="") String q){return ApiResponse.success(service.directory(p.subject(),q));}
 @PostMapping("/conflicts") public ApiResponse<MeetingDtos.ConflictCheck> check(@AuthenticationPrincipal AuthenticatedPrincipal p,@RequestParam(required=false) String meetingId,@Valid @RequestBody MeetingDtos.MeetingInput in){return ApiResponse.success(service.check(p.subject(),admin(p),meetingId,in));}
 @GetMapping("/{id}") public ApiResponse<MeetingDtos.Detail> detail(@AuthenticationPrincipal AuthenticatedPrincipal p,@PathVariable String id){return ApiResponse.success(service.detail(p.subject(),admin(p),id));}
 @PostMapping public ApiResponse<MeetingDtos.Detail> create(@AuthenticationPrincipal AuthenticatedPrincipal p,@Valid @RequestBody MeetingDtos.MeetingInput in){return ApiResponse.success(service.create(p.subject(),admin(p),in));}
 @PutMapping("/{id}") public ApiResponse<MeetingDtos.Detail> update(@AuthenticationPrincipal AuthenticatedPrincipal p,@PathVariable String id,@Valid @RequestBody MeetingDtos.MeetingInput in){return ApiResponse.success(service.update(p.subject(),admin(p),id,in));}
 @PostMapping("/{id}/cancel") public ApiResponse<MeetingDtos.Detail> cancel(@AuthenticationPrincipal AuthenticatedPrincipal p,@PathVariable String id,@Valid @RequestBody(required=false) MeetingDtos.CancelInput in){return ApiResponse.success(service.cancel(p.subject(),admin(p),id,in));}
 @PostMapping("/{id}/response") public ApiResponse<MeetingDtos.Detail> respond(@AuthenticationPrincipal AuthenticatedPrincipal p,@PathVariable String id,@Valid @RequestBody MeetingDtos.ResponseInput in){return ApiResponse.success(service.respond(p.subject(),admin(p),id,in));}
}
