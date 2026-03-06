package com.smartstock.analyzer.controller;

import com.smartstock.analyzer.dto.ApiResponse;
import com.smartstock.analyzer.model.Alert;
import com.smartstock.analyzer.model.User;
import com.smartstock.analyzer.service.AlertService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/alerts")
@RequiredArgsConstructor
@Slf4j
@Tag(name = "Alerts", description = "View triggered RSI/MACD alerts for the authenticated user")
@SecurityRequirement(name = "bearerAuth")
public class AlertController {

    private final AlertService alertService;

    @GetMapping
    @Operation(summary = "Get a paginated list of alerts triggered for the authenticated user")
    public ResponseEntity<ApiResponse<Page<Alert>>> getMyAlerts(
            @AuthenticationPrincipal User user,
            @Parameter(description = "Page number (0-indexed)") @RequestParam(defaultValue = "0") int page,
            @Parameter(description = "Page size") @RequestParam(defaultValue = "10") int size) {

        log.debug("Fetching alerts for user: {} (page={}, size={})", user.getUsername(), page, size);
        Page<Alert> alertsPage = alertService.getUserAlerts(user.getId(),
                PageRequest.of(page, size, Sort.by("triggeredAt").descending()));
        return ResponseEntity.ok(ApiResponse.ok(alertsPage));
    }

    @PostMapping("/check")
    @Operation(summary = "Manually trigger an alert scan across all watchlisted symbols")
    public ResponseEntity<ApiResponse<Void>> triggerAlertCheck() {
        log.info("Manual alert check triggered");
        alertService.checkAndGenerateAlerts();
        return ResponseEntity.ok(ApiResponse.ok(null, "Alert check completed"));
    }
}
