package com.vishal.nexus.notification;
import com.vishal.nexus.common.*;
import com.vishal.nexus.security.AuthenticatedPrincipal;
import jakarta.validation.Valid;
import org.springframework.http.MediaType;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;
@RestController @RequestMapping(ApiPaths.API_V1+"/notifications") @PreAuthorize("hasRole('EMPLOYEE')")
public class NotificationController {
 private final NotificationService service;private final NotificationStreams streams;
 public NotificationController(NotificationService service,NotificationStreams streams){this.service=service;this.streams=streams;}
 @GetMapping public ApiResponse<NotificationDtos.Page> list(@AuthenticationPrincipal AuthenticatedPrincipal p,@RequestParam(defaultValue="ALL") String filter,@RequestParam(defaultValue="0")int page,@RequestParam(defaultValue="20")int size){return ApiResponse.success(service.list(p.subject(),filter,page,size));}
 @GetMapping("/unread-count") public ApiResponse<NotificationDtos.UnreadCount> unread(@AuthenticationPrincipal AuthenticatedPrincipal p){return ApiResponse.success(service.unread(p.subject()));}
 /** Authenticated with the normal Authorization header (fetch streaming); tokens never travel in URLs. */
 @GetMapping(value="/stream",produces=MediaType.TEXT_EVENT_STREAM_VALUE) public SseEmitter stream(@AuthenticationPrincipal AuthenticatedPrincipal p){return streams.open(p.subject());}
 @PostMapping("/{id}/read") public ApiResponse<NotificationDtos.Item> read(@AuthenticationPrincipal AuthenticatedPrincipal p,@PathVariable String id){return ApiResponse.success(service.markRead(p.subject(),id));}
 @PostMapping("/read-all") public ApiResponse<NotificationDtos.UnreadCount> readAll(@AuthenticationPrincipal AuthenticatedPrincipal p){return ApiResponse.success(service.markAllRead(p.subject()));}
 @DeleteMapping("/{id}") public ApiResponse<NotificationDtos.UnreadCount> delete(@AuthenticationPrincipal AuthenticatedPrincipal p,@PathVariable String id){service.delete(p.subject(),id);return ApiResponse.success(service.unread(p.subject()));}
 @GetMapping("/preferences") public ApiResponse<NotificationDtos.Preferences> prefs(@AuthenticationPrincipal AuthenticatedPrincipal p){return ApiResponse.success(service.preferences(p.subject()));}
 @PutMapping("/preferences") public ApiResponse<NotificationDtos.Preferences> savePrefs(@AuthenticationPrincipal AuthenticatedPrincipal p,@Valid @RequestBody NotificationDtos.Preferences in){return ApiResponse.success(service.save(p.subject(),in));}
 @PostMapping("/announcements") @PreAuthorize("hasRole('ADMIN')") public ApiResponse<NotificationDtos.Sent> announce(@AuthenticationPrincipal AuthenticatedPrincipal p,@Valid @RequestBody NotificationDtos.Announcement in){return ApiResponse.success(service.announce(p.subject(),in));}
}
