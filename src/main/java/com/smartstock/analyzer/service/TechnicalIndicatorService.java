package com.smartstock.analyzer.service;

import com.smartstock.analyzer.model.StockHistory;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.MathContext;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;

/**
 * Technical Indicator Engine
 *
 * Implements:
 * - RSI (Relative Strength Index)
 * - MACD (Moving Average Convergence Divergence)
 * - SMA (Simple Moving Average)
 * - EMA (Exponential Moving Average)
 */
@Service
@Slf4j
public class TechnicalIndicatorService {

    private static final MathContext MC = new MathContext(10, RoundingMode.HALF_UP);
    private static final BigDecimal HUNDRED = BigDecimal.valueOf(100);

    // ──────────────────────────────────────────────────────────────
    // RSI – Relative Strength Index (Wilder's Smooth Method)
    // ──────────────────────────────────────────────────────────────

    /**
     * Calculates RSI for a given period (default 14).
     *
     * @param history Ordered list of stock history (oldest → newest)
     * @param period  RSI period (typically 14)
     * @return RSI value [0-100], or null if insufficient data
     */
    public BigDecimal calculateRSI(List<StockHistory> history, int period) {
        if (history == null || history.size() < period + 1) {
            log.warn("Insufficient data for RSI calculation. Need {} data points, got {}",
                    period + 1, history == null ? 0 : history.size());
            return null;
        }

        List<BigDecimal> closes = extractClosePrices(history);

        // Calculate initial average gains/losses
        BigDecimal avgGain = BigDecimal.ZERO;
        BigDecimal avgLoss = BigDecimal.ZERO;

        for (int i = 1; i <= period; i++) {
            BigDecimal change = closes.get(i).subtract(closes.get(i - 1));
            if (change.compareTo(BigDecimal.ZERO) > 0) {
                avgGain = avgGain.add(change);
            } else {
                avgLoss = avgLoss.add(change.abs());
            }
        }

        avgGain = avgGain.divide(BigDecimal.valueOf(period), MC);
        avgLoss = avgLoss.divide(BigDecimal.valueOf(period), MC);

        // Wilder's smoothing for remaining periods
        for (int i = period + 1; i < closes.size(); i++) {
            BigDecimal change = closes.get(i).subtract(closes.get(i - 1));
            BigDecimal gain = change.compareTo(BigDecimal.ZERO) > 0 ? change : BigDecimal.ZERO;
            BigDecimal loss = change.compareTo(BigDecimal.ZERO) < 0 ? change.abs() : BigDecimal.ZERO;

            avgGain = avgGain.multiply(BigDecimal.valueOf(period - 1))
                    .add(gain)
                    .divide(BigDecimal.valueOf(period), MC);
            avgLoss = avgLoss.multiply(BigDecimal.valueOf(period - 1))
                    .add(loss)
                    .divide(BigDecimal.valueOf(period), MC);
        }

        if (avgLoss.compareTo(BigDecimal.ZERO) == 0) {
            return HUNDRED;
        }

        BigDecimal rs = avgGain.divide(avgLoss, MC);
        BigDecimal rsi = HUNDRED.subtract(
                HUNDRED.divide(BigDecimal.ONE.add(rs), MC));

        return rsi.setScale(2, RoundingMode.HALF_UP);
    }

    // ──────────────────────────────────────────────────────────────
    // MACD
    // ──────────────────────────────────────────────────────────────

    public static class MacdResult {
        public final BigDecimal macd;
        public final BigDecimal signal;
        public final BigDecimal histogram;

        public MacdResult(BigDecimal macd, BigDecimal signal, BigDecimal histogram) {
            this.macd = macd;
            this.signal = signal;
            this.histogram = histogram;
        }
    }

    /**
     * Calculates MACD (12-period EMA - 26-period EMA) with 9-period signal line.
     *
     * @param history      Ordered list of stock history (oldest → newest)
     * @param fastPeriod   Fast EMA period (default 12)
     * @param slowPeriod   Slow EMA period (default 26)
     * @param signalPeriod Signal EMA period (default 9)
     * @return MacdResult with macd, signal, and histogram values
     */
    public MacdResult calculateMACD(List<StockHistory> history,
            int fastPeriod, int slowPeriod, int signalPeriod) {
        if (history == null || history.size() < slowPeriod + signalPeriod) {
            log.warn("Insufficient data for MACD calculation");
            return null;
        }

        List<BigDecimal> closes = extractClosePrices(history);

        // Compute EMA series for fast and slow periods
        List<BigDecimal> fastEma = computeEMASeries(closes, fastPeriod);
        List<BigDecimal> slowEma = computeEMASeries(closes, slowPeriod);

        // MACD line = fastEMA - slowEMA (aligned from end)
        List<BigDecimal> macdLine = new ArrayList<>();
        int offset = fastEma.size() - slowEma.size();
        for (int i = 0; i < slowEma.size(); i++) {
            macdLine.add(fastEma.get(i + offset).subtract(slowEma.get(i)));
        }

        // Signal line = 9-period EMA of MACD line
        List<BigDecimal> signalLine = computeEMASeries(macdLine, signalPeriod);

        BigDecimal latestMacd = macdLine.get(macdLine.size() - 1);
        BigDecimal latestSignal = signalLine.get(signalLine.size() - 1);
        BigDecimal histogram = latestMacd.subtract(latestSignal);

        return new MacdResult(
                latestMacd.setScale(4, RoundingMode.HALF_UP),
                latestSignal.setScale(4, RoundingMode.HALF_UP),
                histogram.setScale(4, RoundingMode.HALF_UP));
    }

    // ──────────────────────────────────────────────────────────────
    // SMA – Simple Moving Average
    // ──────────────────────────────────────────────────────────────

    /**
     * Calculates the SMA for the most recent `period` data points.
     */
    public BigDecimal calculateSMA(List<StockHistory> history, int period) {
        if (history == null || history.size() < period) {
            return null;
        }
        List<BigDecimal> closes = extractClosePrices(history);
        int size = closes.size();

        BigDecimal sum = BigDecimal.ZERO;
        for (int i = size - period; i < size; i++) {
            sum = sum.add(closes.get(i));
        }
        return sum.divide(BigDecimal.valueOf(period), MC).setScale(4, RoundingMode.HALF_UP);
    }

    // ──────────────────────────────────────────────────────────────
    // EMA – Exponential Moving Average
    // ──────────────────────────────────────────────────────────────

    /**
     * Calculates the latest EMA for the given period.
     */
    public BigDecimal calculateEMA(List<StockHistory> history, int period) {
        if (history == null || history.size() < period) {
            return null;
        }
        List<BigDecimal> closes = extractClosePrices(history);
        List<BigDecimal> emaSeries = computeEMASeries(closes, period);
        return emaSeries.get(emaSeries.size() - 1).setScale(4, RoundingMode.HALF_UP);
    }

    // ──────────────────────────────────────────────────────────────
    // Private Helpers
    // ──────────────────────────────────────────────────────────────

    private List<BigDecimal> computeEMASeries(List<BigDecimal> prices, int period) {
        List<BigDecimal> emaValues = new ArrayList<>();

        // Seed with SMA of first `period` items
        BigDecimal sum = BigDecimal.ZERO;
        for (int i = 0; i < period; i++) {
            sum = sum.add(prices.get(i));
        }
        BigDecimal ema = sum.divide(BigDecimal.valueOf(period), MC);
        emaValues.add(ema);

        // Multiplier: 2 / (period + 1)
        BigDecimal multiplier = BigDecimal.valueOf(2.0 / (period + 1));

        for (int i = period; i < prices.size(); i++) {
            ema = prices.get(i).subtract(ema).multiply(multiplier, MC).add(ema);
            emaValues.add(ema);
        }

        return emaValues;
    }

    private List<BigDecimal> extractClosePrices(List<StockHistory> history) {
        List<BigDecimal> prices = new ArrayList<>();
        for (StockHistory h : history) {
            if (h.getClosePrice() != null) {
                prices.add(h.getClosePrice());
            }
        }
        return prices;
    }

    // ──────────────────────────────────────────────────────────────
    // Utility Signal Helpers
    // ──────────────────────────────────────────────────────────────

    public String getRsiSignal(BigDecimal rsi, double oversold, double overbought) {
        if (rsi == null)
            return "UNKNOWN";
        if (rsi.doubleValue() < oversold)
            return "OVERSOLD";
        if (rsi.doubleValue() > overbought)
            return "OVERBOUGHT";
        return "NEUTRAL";
    }

    public String getMacdTrend(MacdResult result) {
        if (result == null)
            return "UNKNOWN";
        return result.histogram.compareTo(BigDecimal.ZERO) > 0 ? "BULLISH" : "BEARISH";
    }

    public String getSmaTrend(BigDecimal sma20, BigDecimal sma50) {
        if (sma20 == null || sma50 == null)
            return "UNKNOWN";
        return sma20.compareTo(sma50) > 0 ? "UPTREND" : "DOWNTREND";
    }
}
