package com.vishal.nexus.attendance;

import com.vishal.nexus.common.ApiPaths;
import com.vishal.nexus.common.ApiResponse;
import com.vishal.nexus.security.AuthenticatedPrincipal;
import java.time.LocalDate;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController @RequestMapping(ApiPaths.API_V1)
@PreAuthorize("hasRole('EMPLOYEE')")
public class AttendanceController {
    private final AttendanceService service;
    public AttendanceController(AttendanceService service) { this.service = service; }
    @GetMapping("/time/settings")
    public ApiResponse<AttendanceDtos.Settings> settings() { return ApiResponse.success(service.settings()); }
    @GetMapping("/attendance/me/status")
    public ApiResponse<AttendanceDtos.Status> status(@AuthenticationPrincipal AuthenticatedPrincipal principal) {
        return ApiResponse.success(service.status(principal.subject()));
    }
    @PostMapping({"/attendance/me/check-in", "/attendance/me/check-out", "/attendance/me/breaks/start", "/attendance/me/breaks/end"})
    public ApiResponse<AttendanceDtos.Status> transition(@AuthenticationPrincipal AuthenticatedPrincipal principal,
                                                        jakarta.servlet.http.HttpServletRequest request) {
        String path = request.getRequestURI();
        String action = path.substring(path.indexOf("/attendance/me/") + "/attendance/me/".length());
        return ApiResponse.success("Attendance updated.", service.transition(principal.subject(), action));
    }
    @GetMapping("/attendance/me/history")
    public ApiResponse<AttendanceDtos.History> history(@AuthenticationPrincipal AuthenticatedPrincipal principal,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size) {
        return ApiResponse.success(service.history(principal.subject(), from, to, page, size));
    }
    @GetMapping("/attendance/me/summary")
    public ApiResponse<AttendanceDtos.Summary> summary(@AuthenticationPrincipal AuthenticatedPrincipal principal,
            @RequestParam(defaultValue = "weekly") String period,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return ApiResponse.success(service.summary(principal.subject(), period, date));
    }
    @GetMapping("/attendance/organization") @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<AttendanceDtos.History> organization(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size) {
        return ApiResponse.success(service.history(null, from, to, page, size));
    }
}