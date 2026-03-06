package com.smartstock.analyzer.controller;

import com.smartstock.analyzer.dto.ApiResponse;
import com.smartstock.analyzer.dto.WatchlistDto;
import com.smartstock.analyzer.dto.WatchlistRequest;
import com.smartstock.analyzer.service.WatchlistService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/watchlist")
@RequiredArgsConstructor
@Slf4j
@Tag(name = "Watchlist", description = "Manage the authenticated user's stock watchlist")
@SecurityRequirement(name = "bearerAuth")
public class WatchlistController {

    private final WatchlistService watchlistService;

    @GetMapping
    @Operation(summary = "Get the authenticated user's watchlist with latest signals attached (paginated)")
    public ResponseEntity<ApiResponse<Page<WatchlistDto>>> getWatchlist(
            @Parameter(description = "Page number (0-indexed)") @RequestParam(defaultValue = "0") int page,
            @Parameter(description = "Page size") @RequestParam(defaultValue = "10") int size) {

        log.debug("Fetching watchlist for current user (page={}, size={})", page, size);
        Page<WatchlistDto> watchlistPage = watchlistService
                .getWatchlist(PageRequest.of(page, size, Sort.by("addedAt").descending()));
        return ResponseEntity.ok(ApiResponse.ok(watchlistPage));
    }

    @PostMapping
    @Operation(summary = "Add a stock to the watchlist")
    public ResponseEntity<ApiResponse<WatchlistDto>> addToWatchlist(
            @Valid @RequestBody WatchlistRequest request) {
        log.info("Adding {} to watchlist", request.getSymbol());
        WatchlistDto added = watchlistService.addToWatchlist(request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok(added, request.getSymbol().toUpperCase() + " added to watchlist"));
    }

    @DeleteMapping("/{symbol}")
    @Operation(summary = "Remove a stock from the watchlist")
    public ResponseEntity<ApiResponse<Void>> removeFromWatchlist(@PathVariable String symbol) {
        log.info("Removing {} from watchlist", symbol.toUpperCase());
        watchlistService.removeFromWatchlist(symbol);
        return ResponseEntity.ok(ApiResponse.ok(null,
                symbol.toUpperCase() + " removed from watchlist"));
    }
}
