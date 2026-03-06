package com.smartstock.analyzer.service;

import com.smartstock.analyzer.model.StockHistory;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.*;

/**
 * Pure unit tests for TechnicalIndicatorService.
 * No Spring context required — instantiated directly.
 */
class TechnicalIndicatorServiceTest {

    private TechnicalIndicatorService service;

    @BeforeEach
    void setUp() {
        service = new TechnicalIndicatorService();
    }

    // ── Helper ─────────────────────────────────────────────────────

    private List<StockHistory> buildHistory(double... closePrices) {
        List<StockHistory> list = new ArrayList<>();
        LocalDate date = LocalDate.of(2024, 1, 1);
        for (double price : closePrices) {
            StockHistory h = StockHistory.builder()
                    .symbol("TEST")
                    .tradeDate(date)
                    .closePrice(BigDecimal.valueOf(price))
                    .intervalType("1d")
                    .build();
            list.add(h);
            date = date.plusDays(1);
        }
        return list;
    }

    // ── RSI Tests ──────────────────────────────────────────────────

    @Test
    @DisplayName("RSI returns null when insufficient data")
    void rsi_insufficientData_returnsNull() {
        List<StockHistory> history = buildHistory(100, 101, 102); // only 3 points
        BigDecimal rsi = service.calculateRSI(history, 14);
        assertThat(rsi).isNull();
    }

    @Test
    @DisplayName("RSI returns 100 when all periods are gains")
    void rsi_allGains_returns100() {
        // 16 ascending prices → no losses
        double[] prices = new double[16];
        for (int i = 0; i < 16; i++)
            prices[i] = 100 + i;
        BigDecimal rsi = service.calculateRSI(buildHistory(prices), 14);
        assertThat(rsi).isEqualByComparingTo(new BigDecimal("100.00"));
    }

    @Test
    @DisplayName("RSI is between 0 and 100 for mixed data")
    void rsi_mixedData_isBetween0And100() {
        double[] prices = { 100, 102, 101, 103, 102, 104, 103, 105,
                104, 106, 103, 102, 101, 100, 102, 103 };
        BigDecimal rsi = service.calculateRSI(buildHistory(prices), 14);
        assertThat(rsi).isNotNull();
        assertThat(rsi.doubleValue()).isBetween(0.0, 100.0);
    }

    // ── SMA Tests ──────────────────────────────────────────────────

    @Test
    @DisplayName("SMA20 returns null when fewer than 20 data points")
    void sma_insufficientData_returnsNull() {
        List<StockHistory> history = buildHistory(100, 101, 102);
        assertThat(service.calculateSMA(history, 20)).isNull();
    }

    @Test
    @DisplayName("SMA of flat prices equals the flat price")
    void sma_flatPrices_equalsPrice() {
        double[] prices = new double[25];
        java.util.Arrays.fill(prices, 150.0);
        BigDecimal sma = service.calculateSMA(buildHistory(prices), 20);
        assertThat(sma).isNotNull();
        assertThat(sma.doubleValue()).isCloseTo(150.0, within(0.01));
    }

    // ── EMA Tests ──────────────────────────────────────────────────

    @Test
    @DisplayName("EMA12 returns null when fewer than 12 data points")
    void ema_insufficientData_returnsNull() {
        List<StockHistory> history = buildHistory(100, 101, 102);
        assertThat(service.calculateEMA(history, 12)).isNull();
    }

    @Test
    @DisplayName("EMA of flat prices equals the flat price")
    void ema_flatPrices_equalsPrice() {
        double[] prices = new double[20];
        java.util.Arrays.fill(prices, 200.0);
        BigDecimal ema = service.calculateEMA(buildHistory(prices), 12);
        assertThat(ema).isNotNull();
        assertThat(ema.doubleValue()).isCloseTo(200.0, within(0.01));
    }

    // ── MACD Tests ─────────────────────────────────────────────────

    @Test
    @DisplayName("MACD returns null when insufficient data")
    void macd_insufficientData_returnsNull() {
        List<StockHistory> history = buildHistory(100, 101, 102);
        assertThat(service.calculateMACD(history, 12, 26, 9)).isNull();
    }

    @Test
    @DisplayName("MACD result has macd, signal, and histogram for sufficient data")
    void macd_sufficientData_returnsResult() {
        // Need at least 26 + 9 = 35 data points
        double[] prices = new double[40];
        for (int i = 0; i < 40; i++)
            prices[i] = 100 + Math.sin(i) * 5;
        TechnicalIndicatorService.MacdResult result = service.calculateMACD(buildHistory(prices), 12, 26, 9);
        assertThat(result).isNotNull();
        assertThat(result.macd).isNotNull();
        assertThat(result.signal).isNotNull();
        assertThat(result.histogram).isNotNull();
        // histogram = macd - signal
        assertThat(result.histogram.doubleValue())
                .isCloseTo(result.macd.subtract(result.signal).doubleValue(), within(0.001));
    }

    // ── Signal Helpers ─────────────────────────────────────────────

    @Test
    @DisplayName("getRsiSignal returns OVERSOLD for RSI < 30")
    void getRsiSignal_oversold() {
        assertThat(service.getRsiSignal(new BigDecimal("25"), 30, 70)).isEqualTo("OVERSOLD");
    }

    @Test
    @DisplayName("getRsiSignal returns OVERBOUGHT for RSI > 70")
    void getRsiSignal_overbought() {
        assertThat(service.getRsiSignal(new BigDecimal("80"), 30, 70)).isEqualTo("OVERBOUGHT");
    }

    @Test
    @DisplayName("getRsiSignal returns NEUTRAL for RSI in normal range")
    void getRsiSignal_neutral() {
        assertThat(service.getRsiSignal(new BigDecimal("50"), 30, 70)).isEqualTo("NEUTRAL");
    }

    @Test
    @DisplayName("getSmaTrend returns UPTREND when SMA20 > SMA50")
    void getSmaTrend_uptrend() {
        assertThat(service.getSmaTrend(new BigDecimal("200"), new BigDecimal("180")))
                .isEqualTo("UPTREND");
    }

    @Test
    @DisplayName("getSmaTrend returns DOWNTREND when SMA20 < SMA50")
    void getSmaTrend_downtrend() {
        assertThat(service.getSmaTrend(new BigDecimal("150"), new BigDecimal("170")))
                .isEqualTo("DOWNTREND");
    }
}
