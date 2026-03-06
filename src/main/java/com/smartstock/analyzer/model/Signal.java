package com.smartstock.analyzer.model;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "signals", indexes = {
        @Index(name = "idx_signals_symbol", columnList = "symbol"),
        @Index(name = "idx_signals_created_at", columnList = "created_at")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Signal {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 20)
    private String symbol;

    @Enumerated(EnumType.STRING)
    @Column(name = "signal_type", nullable = false, length = 10)
    private SignalType signalType;

    @Enumerated(EnumType.STRING)
    @Column(name = "signal_strength", length = 10)
    private SignalStrength signalStrength;

    @Column(name = "rsi_value", precision = 10, scale = 4)
    private BigDecimal rsiValue;

    @Column(name = "macd_value", precision = 10, scale = 4)
    private BigDecimal macdValue;

    @Column(name = "macd_signal_value", precision = 10, scale = 4)
    private BigDecimal macdSignalValue;

    @Column(name = "sma_20", precision = 18, scale = 4)
    private BigDecimal sma20;

    @Column(name = "sma_50", precision = 18, scale = 4)
    private BigDecimal sma50;

    @Column(name = "ema_12", precision = 18, scale = 4)
    private BigDecimal ema12;

    @Column(name = "ema_26", precision = 18, scale = 4)
    private BigDecimal ema26;

    @Column(name = "current_price", precision = 18, scale = 4)
    private BigDecimal currentPrice;

    @Column(length = 500)
    private String reasoning;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
    }

    public enum SignalType {
        BUY, SELL, HOLD
    }

    public enum SignalStrength {
        STRONG, MODERATE, WEAK
    }
}
