package com.smartstock.analyzer.controller;

import com.smartstock.analyzer.dto.ApiResponse;
import com.smartstock.analyzer.dto.StockDto;
import com.smartstock.analyzer.model.StockHistory;
import com.smartstock.analyzer.service.StockService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/stocks")
@RequiredArgsConstructor
@Slf4j
@Tag(name = "Stocks", description = "Stock data and OHLCV history endpoints")
@SecurityRequirement(name = "bearerAuth")
public class StockController {

    private final StockService stockService;

    @GetMapping
    @Operation(summary = "List all tracked stocks in the system")
    public ResponseEntity<ApiResponse<List<StockDto>>> getAllStocks() {
        log.debug("Fetching all stocks");
        List<StockDto> stocks = stockService.getAllStocks();
        return ResponseEntity.ok(ApiResponse.ok(stocks,
                stocks.size() + " stock(s) found"));
    }

    @GetMapping("/{symbol}")
    @Operation(summary = "Get real-time stock info by ticker symbol")
    public ResponseEntity<ApiResponse<StockDto>> getStock(
            @Parameter(description = "Ticker symbol, e.g. AAPL, TSLA") @PathVariable String symbol) {
        log.info("Fetching stock info for symbol: {}", symbol.toUpperCase());
        return ResponseEntity.ok(ApiResponse.ok(stockService.getStock(symbol)));
    }

    @PostMapping("/{symbol}/refresh")
    @Operation(summary = "Force-refresh a stock's real-time price from the external API")
    public ResponseEntity<ApiResponse<Void>> refreshStock(@PathVariable String symbol) {
        log.info("Force-refreshing stock: {}", symbol.toUpperCase());
        stockService.refreshStock(symbol);
        return ResponseEntity.ok(ApiResponse.ok(null, symbol.toUpperCase() + " refreshed successfully"));
    }

    @GetMapping("/{symbol}/history")
    @Operation(summary = "Paginated OHLCV history for a stock")
    public ResponseEntity<ApiResponse<Page<StockHistory>>> getHistory(
            @PathVariable String symbol,
            @Parameter(description = "Number of past days") @RequestParam(defaultValue = "90") int days,
            @Parameter(description = "Page number (0-indexed)") @RequestParam(defaultValue = "0") int page,
            @Parameter(description = "Page size") @RequestParam(defaultValue = "30") int size) {

        log.debug("Fetching history for {} (last {} days, page={}, size={})", symbol, days, page, size);
        List<StockHistory> allHistory = stockService.getStockHistory(symbol, days);

        // Apply in-memory pagination
        int fromIndex = Math.min(page * size, allHistory.size());
        int toIndex = Math.min(fromIndex + size, allHistory.size());
        List<StockHistory> pageContent = allHistory.subList(fromIndex, toIndex);
        Page<StockHistory> historyPage = new PageImpl<>(pageContent,
                PageRequest.of(page, size, Sort.by("tradeDate").descending()),
                allHistory.size());

        return ResponseEntity.ok(ApiResponse.ok(historyPage));
    }

    @PostMapping("/{symbol}/history/fetch")
    @Operation(summary = "Fetch and persist historical OHLCV data from external API")
    public ResponseEntity<ApiResponse<Void>> fetchHistory(
            @PathVariable String symbol,
            @RequestParam(defaultValue = "90") int days) {
        log.info("Fetching {} days history for stock: {}", days, symbol.toUpperCase());
        stockService.fetchAndSaveHistory(symbol, days);
        return ResponseEntity.ok(ApiResponse.ok(null,
                "Historical data fetched for " + symbol.toUpperCase()));
    }
}
