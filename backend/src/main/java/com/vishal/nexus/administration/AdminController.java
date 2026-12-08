package com.vishal.nexus.administration;

import com.vishal.nexus.common.*;
import com.vishal.nexus.security.AuthenticatedPrincipal;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController @RequestMapping(ApiPaths.ADMIN) @PreAuthorize("hasRole('ADMIN')")
public class AdminController {
    private final AdminService service;
    public AdminController(AdminService service) { this.service = service; }
    @GetMapping("/invitations")
    public ApiResponse<AdminDtos.Page<AdminDtos.InvitationSummary>> invitations(
        @RequestParam(defaultValue = "") String search, @RequestParam(defaultValue = "ALL") String status,
        @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size) {
        return ApiResponse.success(service.invitations(search, status, page, size));
    }
    @PostMapping("/invitations")
    public ApiResponse<AdminDtos.IssuedInvitation> issue(@AuthenticationPrincipal AuthenticatedPrincipal principal,
        @Valid @RequestBody AdminDtos.InviteRequest request) {
        return ApiResponse.success(service.issue(principal.subject(), request));
    }
    @PostMapping("/invitations/{id}/revoke")
    public ApiResponse<AdminDtos.InvitationSummary> revoke(@AuthenticationPrincipal AuthenticatedPrincipal principal, @PathVariable String id) {
        return ApiResponse.success(service.revoke(principal.subject(), id));
    }
    @GetMapping("/users")
    public ApiResponse<AdminDtos.Page<AdminDtos.UserSummary>> users(
        @RequestParam(defaultValue = "") String search, @RequestParam(defaultValue = "ALL") String role,
        @RequestParam(defaultValue = "ALL") String status,
        @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size) {
        return ApiResponse.success(service.users(search, role, status, page, size));
    }
    @ModelAttribute
    public void noStore(jakarta.servlet.http.HttpServletResponse response) {
        response.setHeader("Cache-Control", "no-store");
    }
}