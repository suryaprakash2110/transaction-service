package com.financial.transaction.controller;

import com.financial.transaction.dto.response.MetricsResponse;
import com.financial.transaction.service.MetricsService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/monitoring")
@RequiredArgsConstructor
@Slf4j
@Tag(name = "Monitoring", description = "APIs for system monitoring and metrics")
public class MonitoringController {

    private final MetricsService metricsService;

    @GetMapping("/metrics")
    @Operation(summary = "Get transaction metrics", description = "Retrieves transaction statistics and metrics")
    public ResponseEntity<MetricsResponse> getMetrics() {
        log.info("GET /api/v1/monitoring/metrics - Fetch metrics");
        MetricsResponse response = metricsService.getTransactionMetrics();
        return ResponseEntity.ok(response);
    }

    @GetMapping("/health")
    @Operation(summary = "Health check", description = "Checks system health status")
    public ResponseEntity<Map<String, Object>> healthCheck() {
        log.debug("GET /api/v1/monitoring/health - Health check");
        return ResponseEntity.ok(Map.of(
            "status", "UP",
            "timestamp", LocalDateTime.now().toString(),
            "service", "financial-transaction-service"
        ));
    }
}