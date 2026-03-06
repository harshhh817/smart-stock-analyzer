package com.smartstock.analyzer.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AnalysisDto {
    private String symbol;
    private String companyName;
    private BigDecimal currentPrice;
    private BigDecimal changePercent;

    // Technical Indicators
    private BigDecimal rsi;
    private String rsiSignal; // Overbought / Oversold / Neutral

    private BigDecimal macd;
    private BigDecimal macdSignal;
    private BigDecimal macdHistogram;
    private String macdTrend; // Bullish / Bearish / Neutral

    private BigDecimal sma20;
    private BigDecimal sma50;
    private String smaTrend; // Uptrend / Downtrend / Sideways

    private BigDecimal ema12;
    private BigDecimal ema26;
    private String emaTrend;

    // Overall Signal
    private String overallSignal; // BUY / SELL / HOLD
    private String signalStrength; // STRONG / MODERATE / WEAK
    private String reasoning;

    private LocalDateTime analysisTime;
}
