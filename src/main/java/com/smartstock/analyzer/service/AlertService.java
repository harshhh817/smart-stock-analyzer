package com.smartstock.analyzer.service;

import com.smartstock.analyzer.model.Alert;
import com.smartstock.analyzer.model.Watchlist;
import com.smartstock.analyzer.model.StockHistory;
import com.smartstock.analyzer.repository.AlertRepository;
import com.smartstock.analyzer.repository.StockHistoryRepository;
import com.smartstock.analyzer.repository.WatchlistRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class AlertService {

    private final AlertRepository alertRepository;
    private final WatchlistRepository watchlistRepository;
    private final StockHistoryRepository historyRepository;
    private final TechnicalIndicatorService indicatorService;

    @Value("${indicators.rsi.oversold:30}")
    private double rsiOversold;

    @Value("${indicators.rsi.overbought:70}")
    private double rsiOverbought;

    @Value("${indicators.rsi.period:14}")
    private int rsiPeriod;

    @Value("${indicators.macd.fast-period:12}")
    private int macdFast;

    @Value("${indicators.macd.slow-period:26}")
    private int macdSlow;

    @Value("${indicators.macd.signal-period:9}")
    private int macdSignalPeriod;

    @Transactional
    public void checkAndGenerateAlerts() {
        List<String> symbols = watchlistRepository.findAllWatchedSymbols();
        log.info("Checking alerts for {} symbols", symbols.size());
        for (String symbol : symbols) {
            try {
                checkSymbolAlerts(symbol);
            } catch (Exception e) {
                log.error("Error checking alerts for {}: {}", symbol, e.getMessage());
            }
        }
    }

    private void checkSymbolAlerts(String symbol) {
        List<StockHistory> history = historyRepository.findBySymbolAndInterval(
                symbol, "1d", PageRequest.of(0, 60));
        if (history.size() < rsiPeriod + 1)
            return;

        List<StockHistory> ordered = history.stream()
                .sorted((a, b) -> a.getTradeDate().compareTo(b.getTradeDate()))
                .toList();

        BigDecimal rsi = indicatorService.calculateRSI(ordered, rsiPeriod);
        TechnicalIndicatorService.MacdResult macd = indicatorService.calculateMACD(ordered, macdFast, macdSlow,
                macdSignalPeriod);

        List<Watchlist> watchedBy = watchlistRepository.findAlertEnabledBySymbol(symbol);
        for (Watchlist wl : watchedBy) {
            generateRsiAlerts(wl, symbol, rsi);
        }
        if (macd != null)
            generateMacdAlerts(symbol, macd);
    }

    private void generateRsiAlerts(Watchlist wl, String symbol, BigDecimal rsi) {
        if (rsi == null)
            return;
        double threshold = wl.getRsiAlertThreshold() != null ? wl.getRsiAlertThreshold() : rsiOverbought;
        double rsiVal = rsi.doubleValue();

        if (rsiVal > threshold) {
            createAlert(wl.getUser(), symbol, Alert.AlertType.RSI_OVERBOUGHT, threshold, rsiVal,
                    String.format("RSI %.2f crossed above %.2f for %s", rsiVal, threshold, symbol));
        } else if (rsiVal < rsiOversold) {
            createAlert(wl.getUser(), symbol, Alert.AlertType.RSI_OVERSOLD, rsiOversold, rsiVal,
                    String.format("RSI %.2f dropped below oversold %.2f for %s", rsiVal, rsiOversold, symbol));
        }
    }

    private void generateMacdAlerts(String symbol, TechnicalIndicatorService.MacdResult macd) {
        boolean bullish = macd.macd.compareTo(macd.signal) > 0 && macd.histogram.compareTo(BigDecimal.ZERO) > 0;
        boolean bearish = macd.macd.compareTo(macd.signal) < 0 && macd.histogram.compareTo(BigDecimal.ZERO) < 0;

        List<Watchlist> watchers = watchlistRepository.findAlertEnabledBySymbol(symbol);
        for (Watchlist wl : watchers) {
            if (bullish) {
                createAlert(wl.getUser(), symbol, Alert.AlertType.MACD_BULLISH_CROSSOVER, 0.0,
                        macd.histogram.doubleValue(),
                        "MACD bullish crossover for " + symbol + " (histogram=" + macd.histogram + ")");
            } else if (bearish) {
                createAlert(wl.getUser(), symbol, Alert.AlertType.MACD_BEARISH_CROSSOVER, 0.0,
                        macd.histogram.doubleValue(),
                        "MACD bearish crossover for " + symbol + " (histogram=" + macd.histogram + ")");
            }
        }
    }

    private void createAlert(com.smartstock.analyzer.model.User user, String symbol,
            Alert.AlertType type, double threshold, double triggered, String message) {
        Alert alert = Alert.builder()
                .user(user).symbol(symbol).alertType(type)
                .thresholdValue(threshold).triggeredValue(triggered)
                .triggered(true).message(message).triggeredAt(LocalDateTime.now())
                .build();
        alertRepository.save(alert);
        log.info("Alert generated: {}", message);
    }

    public Page<Alert> getUserAlerts(Long userId, Pageable pageable) {
        return alertRepository.findByUserId(userId, pageable);
    }
}
