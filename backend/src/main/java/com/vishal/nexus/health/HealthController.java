package com.vishal.nexus.health;

import com.vishal.nexus.common.ApiPaths;
import com.vishal.nexus.common.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "System")
@RestController
@RequiredArgsConstructor
public class HealthController {

    private final HealthService healthService;

    @Operation(summary = "Backend and database health")
    @SecurityRequirements
    @GetMapping(ApiPaths.HEALTH)
    public ResponseEntity<ApiResponse<HealthResponse>> health() {
        HealthResponse body = healthService.check();
        HttpStatus status = body.database().equals(HealthResponse.UP) ? HttpStatus.OK : HttpStatus.SERVICE_UNAVAILABLE;
        return ResponseEntity.status(status).body(ApiResponse.success(body));
    }
}
