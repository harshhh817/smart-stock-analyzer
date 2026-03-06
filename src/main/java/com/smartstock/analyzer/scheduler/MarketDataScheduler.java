package com.smartstock.analyzer.scheduler;

import com.smartstock.analyzer.repository.WatchlistRepository;
import com.smartstock.analyzer.service.AlertService;
import com.smartstock.analyzer.service.StockService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Scheduled tasks that auto-refresh stock data and generate alerts
 * during market hours (Mon-Fri, 9 AM – 3:30 PM, every 15 minutes).
 *
 * Cron is configurable via application.yml → stock.scheduler.cron
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class MarketDataScheduler {

    private final StockService stockService;
    private final AlertService alertService;
    private final WatchlistRepository watchlistRepository;

    @Value("${stock.scheduler.enabled:true}")
    private boolean schedulerEnabled;

    /**
     * Refresh all watchlisted stocks every 15 min during market hours.
     */
    @Scheduled(cron = "${stock.scheduler.cron:0 */15 9-15 * * MON-FRI}")
    public void refreshWatchlistedStocks() {
        if (!schedulerEnabled) {
            log.debug("Market data scheduler is disabled.");
            return;
        }

        List<String> symbols = watchlistRepository.findAllDistinctSymbols();
        if (symbols.isEmpty()) {
            log.debug("No watchlisted symbols to refresh.");
            return;
        }

        log.info("Scheduler: refreshing {} watchlisted symbol(s)", symbols.size());
        for (String symbol : symbols) {
            try {
                stockService.refreshStock(symbol);
                log.debug("Refreshed: {}", symbol);
            } catch (Exception e) {
                log.error("Scheduler error refreshing {}: {}", symbol, e.getMessage());
            }
        }

        // After refresh, check for alerts
        alertService.checkAndGenerateAlerts();
        log.info("Scheduler: alert check complete.");
    }
}
