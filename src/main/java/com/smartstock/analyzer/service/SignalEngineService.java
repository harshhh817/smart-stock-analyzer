package com.smartstock.analyzer.service;

import com.smartstock.analyzer.dto.AnalysisDto;
import com.smartstock.analyzer.dto.SignalDto;
import com.smartstock.analyzer.model.Signal;
import com.smartstock.analyzer.model.StockHistory;
import com.smartstock.analyzer.repository.SignalRepository;
import com.smartstock.analyzer.repository.StockHistoryRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class SignalEngineService {

    private final TechnicalIndicatorService indicatorService;
    private final StockHistoryRepository historyRepository;
    private final SignalRepository signalRepository;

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

    @Value("${indicators.sma.short-period:20}")
    private int smaShort;

    @Value("${indicators.sma.long-period:50}")
    private int smaLong;

    @Value("${indicators.ema.short-period:12}")
    private int emaShort;

    @Value("${indicators.ema.long-period:26}")
    private int emaLong;

    /**
     * Analyse a stock symbol and return an AnalysisDto with all indicators +
     * signal.
     */
    @Transactional
    @Cacheable(value = "stockAnalysis", key = "#symbol")
    public AnalysisDto analyzeStock(String symbol) {
        log.info("Analyzing stock: {}", symbol);

        // Need at least 60 days of history for reliable indicators
        List<StockHistory> history = historyRepository.findBySymbolAndInterval(
                symbol, "1d", PageRequest.of(0, 100));

        if (history.isEmpty()) {
            throw new RuntimeException("No historical data available for symbol: " + symbol);
        }

        // Reverse to oldest→newest for indicator calculations
        List<StockHistory> ordered = new ArrayList<>(history);
        ordered.sort((a, b) -> a.getTradeDate().compareTo(b.getTradeDate()));

        // Compute indicators
        BigDecimal rsi = indicatorService.calculateRSI(ordered, rsiPeriod);
        BigDecimal sma20 = indicatorService.calculateSMA(ordered, smaShort);
        BigDecimal sma50 = indicatorService.calculateSMA(ordered, smaLong);
        BigDecimal ema12 = indicatorService.calculateEMA(ordered, emaShort);
        BigDecimal ema26 = indicatorService.calculateEMA(ordered, emaLong);
        TechnicalIndicatorService.MacdResult macdResult = indicatorService.calculateMACD(ordered, macdFast, macdSlow,
                macdSignalPeriod);

        BigDecimal currentPrice = ordered.get(ordered.size() - 1).getClosePrice();

        // Derive signal
        SignalDecision decision = generateSignal(rsi, macdResult, sma20, sma50, ema12, ema26, currentPrice);

        // Persist signal
        persistSignal(symbol, decision, rsi, macdResult, sma20, sma50, ema12, ema26, currentPrice);

        String rsiSignal = indicatorService.getRsiSignal(rsi, rsiOversold, rsiOverbought);
        String macdTrend = indicatorService.getMacdTrend(macdResult);
        String smaTrend = indicatorService.getSmaTrend(sma20, sma50);

        return AnalysisDto.builder()
                .symbol(symbol)
                .currentPrice(currentPrice)
                .rsi(rsi)
                .rsiSignal(rsiSignal)
                .macd(macdResult != null ? macdResult.macd : null)
                .macdSignal(macdResult != null ? macdResult.signal : null)
                .macdHistogram(macdResult != null ? macdResult.histogram : null)
                .macdTrend(macdTrend)
                .sma20(sma20)
                .sma50(sma50)
                .smaTrend(smaTrend)
                .ema12(ema12)
                .ema26(ema26)
                .emaTrend(ema12 != null && ema26 != null
                        ? (ema12.compareTo(ema26) > 0 ? "BULLISH" : "BEARISH")
                        : "UNKNOWN")
                .overallSignal(decision.signalType.name())
                .signalStrength(decision.strength.name())
                .reasoning(decision.reasoning)
                .analysisTime(LocalDateTime.now())
                .build();
    }

    public SignalDto getLatestSignal(String symbol) {
        return signalRepository.findTopBySymbolOrderByCreatedAtDesc(symbol)
                .map(this::toSignalDto)
                .orElseThrow(() -> new RuntimeException("No signal found for symbol: " + symbol));
    }

    public List<SignalDto> getSignalHistory(String symbol) {
        return signalRepository.findBySymbolOrderByCreatedAtDesc(symbol)
                .stream().map(this::toSignalDto).toList();
    }

    // ──────────────────────────────────────────────────────────────────────
    // Signal Generation Logic
    // ──────────────────────────────────────────────────────────────────────

    private static class SignalDecision {
        Signal.SignalType signalType;
        Signal.SignalStrength strength;
        String reasoning;

        SignalDecision(Signal.SignalType type, Signal.SignalStrength strength, String reasoning) {
            this.signalType = type;
            this.strength = strength;
            this.reasoning = reasoning;
        }
    }

    private SignalDecision generateSignal(BigDecimal rsi,
            TechnicalIndicatorService.MacdResult macd,
            BigDecimal sma20, BigDecimal sma50,
            BigDecimal ema12, BigDecimal ema26,
            BigDecimal price) {
        int bullPoints = 0;
        int bearPoints = 0;
        List<String> reasons = new ArrayList<>();

        // RSI scoring
        if (rsi != null) {
            double rsiVal = rsi.doubleValue();
            if (rsiVal < rsiOversold) {
                bullPoints += 2;
                reasons.add("RSI=" + rsi + " is OVERSOLD (<" + rsiOversold + ") → bullish");
            } else if (rsiVal > rsiOverbought) {
                bearPoints += 2;
                reasons.add("RSI=" + rsi + " is OVERBOUGHT (>" + rsiOverbought + ") → bearish");
            } else if (rsiVal < 45) {
                bullPoints++;
                reasons.add("RSI=" + rsi + " trending toward oversold");
            } else if (rsiVal > 55) {
                bearPoints++;
                reasons.add("RSI=" + rsi + " trending toward overbought");
            }
        }

        // MACD scoring
        if (macd != null) {
            if (macd.histogram.compareTo(BigDecimal.ZERO) > 0 &&
                    macd.macd.compareTo(macd.signal) > 0) {
                bullPoints += 2;
                reasons.add("MACD bullish crossover (histogram=" + macd.histogram + ")");
            } else if (macd.histogram.compareTo(BigDecimal.ZERO) < 0 &&
                    macd.macd.compareTo(macd.signal) < 0) {
                bearPoints += 2;
                reasons.add("MACD bearish crossover (histogram=" + macd.histogram + ")");
            }
        }

        // SMA trend scoring
        if (sma20 != null && sma50 != null) {
            if (sma20.compareTo(sma50) > 0) {
                bullPoints++;
                reasons.add("SMA20 > SMA50 → uptrend");
            } else {
                bearPoints++;
                reasons.add("SMA20 < SMA50 → downtrend");
            }
            // Price vs SMA50
            if (price != null && price.compareTo(sma50) > 0) {
                bullPoints++;
                reasons.add("Price above SMA50 → bullish");
            } else if (price != null) {
                bearPoints++;
                reasons.add("Price below SMA50 → bearish");
            }
        }

        // EMA scoring
        if (ema12 != null && ema26 != null) {
            if (ema12.compareTo(ema26) > 0) {
                bullPoints++;
                reasons.add("EMA12 > EMA26 → bullish momentum");
            } else {
                bearPoints++;
                reasons.add("EMA12 < EMA26 → bearish momentum");
            }
        }

        String reasoning = String.join("; ", reasons);
        int total = bullPoints + bearPoints;
        if (total == 0) {
            return new SignalDecision(Signal.SignalType.HOLD, Signal.SignalStrength.WEAK,
                    "Insufficient data to determine signal");
        }

        double bullRatio = (double) bullPoints / total;

        if (bullRatio >= 0.70) {
            Signal.SignalStrength strength = bullPoints >= 6 ? Signal.SignalStrength.STRONG
                    : Signal.SignalStrength.MODERATE;
            return new SignalDecision(Signal.SignalType.BUY, strength, "BUY: " + reasoning);
        } else if (bullRatio <= 0.30) {
            Signal.SignalStrength strength = bearPoints >= 6 ? Signal.SignalStrength.STRONG
                    : Signal.SignalStrength.MODERATE;
            return new SignalDecision(Signal.SignalType.SELL, strength, "SELL: " + reasoning);
        } else {
            return new SignalDecision(Signal.SignalType.HOLD, Signal.SignalStrength.WEAK,
                    "HOLD (mixed signals): " + reasoning);
        }
    }

    @CacheEvict(value = "stockAnalysis", key = "#symbol")
    private void persistSignal(String symbol, SignalDecision decision,
            BigDecimal rsi, TechnicalIndicatorService.MacdResult macd,
            BigDecimal sma20, BigDecimal sma50,
            BigDecimal ema12, BigDecimal ema26, BigDecimal price) {
        Signal signal = Signal.builder()
                .symbol(symbol)
                .signalType(decision.signalType)
                .signalStrength(decision.strength)
                .rsiValue(rsi)
                .macdValue(macd != null ? macd.macd : null)
                .macdSignalValue(macd != null ? macd.signal : null)
                .sma20(sma20)
                .sma50(sma50)
                .ema12(ema12)
                .ema26(ema26)
                .currentPrice(price)
                .reasoning(decision.reasoning)
                .build();
        signalRepository.save(signal);
    }

    private SignalDto toSignalDto(Signal s) {
        return SignalDto.builder()
                .id(s.getId())
                .symbol(s.getSymbol())
                .signalType(s.getSignalType())
                .signalStrength(s.getSignalStrength())
                .rsiValue(s.getRsiValue())
                .macdValue(s.getMacdValue())
                .macdSignalValue(s.getMacdSignalValue())
                .sma20(s.getSma20())
                .sma50(s.getSma50())
                .ema12(s.getEma12())
                .ema26(s.getEma26())
                .currentPrice(s.getCurrentPrice())
                .reasoning(s.getReasoning())
                .createdAt(s.getCreatedAt())
                .build();
    }
}
