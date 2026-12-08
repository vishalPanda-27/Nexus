package com.vishal.nexus.availability;
import com.vishal.nexus.common.*;
import com.vishal.nexus.security.AuthenticatedPrincipal;
import jakarta.validation.Valid;
import java.time.LocalDate;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
@RestController @RequestMapping(ApiPaths.API_V1) @PreAuthorize("hasRole('EMPLOYEE')")
public class AvailabilityController {
 private final AvailabilityService service;
 public AvailabilityController(AvailabilityService service){this.service=service;}
 @GetMapping("/availability/me") public ApiResponse<AvailabilityDtos.Calendar> calendar(@AuthenticationPrincipal AuthenticatedPrincipal p,
  @RequestParam @DateTimeFormat(iso=DateTimeFormat.ISO.DATE) LocalDate from,@RequestParam @DateTimeFormat(iso=DateTimeFormat.ISO.DATE) LocalDate to){return ApiResponse.success(service.calendar(p.subject(),from,to));}
 @PostMapping("/availability/me") public ApiResponse<AvailabilityDtos.Entry> create(@AuthenticationPrincipal AuthenticatedPrincipal p,@Valid @RequestBody AvailabilityDtos.EntryInput input){return ApiResponse.success(service.save(p.subject(),null,input));}
 @PutMapping("/availability/me/{id}") public ApiResponse<AvailabilityDtos.Entry> update(@AuthenticationPrincipal AuthenticatedPrincipal p,@PathVariable String id,@Valid @RequestBody AvailabilityDtos.EntryInput input){return ApiResponse.success(service.save(p.subject(),id,input));}
 @PostMapping("/attendance/corrections") public ApiResponse<AvailabilityDtos.Correction> submit(@AuthenticationPrincipal AuthenticatedPrincipal p,@Valid @RequestBody AvailabilityDtos.CorrectionInput input){return ApiResponse.success(service.submit(p.subject(),input));}
 @GetMapping("/attendance/corrections/me") public ApiResponse<AvailabilityDtos.Corrections> own(@AuthenticationPrincipal AuthenticatedPrincipal p,@RequestParam(defaultValue="0")int page,@RequestParam(defaultValue="20")int size){return ApiResponse.success(service.list(p.subject(),false,page,size));}
 @GetMapping("/attendance/corrections/pending") @PreAuthorize("hasRole('ADMIN')") public ApiResponse<AvailabilityDtos.Corrections> pending(@AuthenticationPrincipal AuthenticatedPrincipal p,@RequestParam(defaultValue="0")int page,@RequestParam(defaultValue="20")int size){return ApiResponse.success(service.list(p.subject(),true,page,size));}
 @PostMapping("/attendance/corrections/{id}/review") @PreAuthorize("hasRole('ADMIN')") public ApiResponse<AvailabilityDtos.Correction> review(@AuthenticationPrincipal AuthenticatedPrincipal p,@PathVariable String id,@Valid @RequestBody AvailabilityDtos.Decision input){return ApiResponse.success(service.review(p.subject(),id,input));}
}
