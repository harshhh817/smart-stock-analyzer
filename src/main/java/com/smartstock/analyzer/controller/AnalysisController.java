package com.smartstock.analyzer.controller;

import com.smartstock.analyzer.dto.AnalysisDto;
import com.smartstock.analyzer.dto.ApiResponse;
import com.smartstock.analyzer.dto.SignalDto;
import com.smartstock.analyzer.service.SignalEngineService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/analysis")
@RequiredArgsConstructor
@Slf4j
@Tag(name = "Analysis", description = "Technical analysis and BUY/SELL/HOLD trading signals")
@SecurityRequirement(name = "bearerAuth")
public class AnalysisController {

    private final SignalEngineService signalEngineService;

    @GetMapping("/{symbol}")
    @Operation(summary = "Run full analysis: RSI, MACD, SMA20/50, EMA12/26 → BUY / SELL / HOLD signal")
    public ResponseEntity<ApiResponse<AnalysisDto>> analyzeStock(
            @Parameter(description = "Ticker symbol, e.g. AAPL") @PathVariable String symbol) {
        log.info("Running technical analysis for: {}", symbol.toUpperCase());
        AnalysisDto result = signalEngineService.analyzeStock(symbol.toUpperCase());
        return ResponseEntity.ok(ApiResponse.ok(result,
                "Analysis complete — signal: " + result.getOverallSignal()));
    }

    @GetMapping("/{symbol}/signal")
    @Operation(summary = "Get the most recent persisted trading signal for a stock")
    public ResponseEntity<ApiResponse<SignalDto>> getLatestSignal(@PathVariable String symbol) {
        log.debug("Fetching latest signal for: {}", symbol.toUpperCase());
        return ResponseEntity.ok(ApiResponse.ok(signalEngineService.getLatestSignal(symbol.toUpperCase())));
    }

    @GetMapping("/{symbol}/signals")
    @Operation(summary = "Get full signal history for a stock (newest first)")
    public ResponseEntity<ApiResponse<List<SignalDto>>> getSignalHistory(@PathVariable String symbol) {
        log.debug("Fetching signal history for: {}", symbol.toUpperCase());
        List<SignalDto> signals = signalEngineService.getSignalHistory(symbol.toUpperCase());
        return ResponseEntity.ok(ApiResponse.ok(signals,
                signals.size() + " signal(s) found"));
    }
}
