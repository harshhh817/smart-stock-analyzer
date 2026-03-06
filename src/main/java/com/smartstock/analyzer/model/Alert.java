package com.smartstock.analyzer.model;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "alerts", indexes = {
        @Index(name = "idx_alerts_user_symbol", columnList = "user_id, symbol"),
        @Index(name = "idx_alerts_triggered", columnList = "is_triggered")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Alert {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Column(nullable = false, length = 20)
    private String symbol;

    @Enumerated(EnumType.STRING)
    @Column(name = "alert_type", nullable = false, length = 30)
    private AlertType alertType;

    @Column(name = "threshold_value")
    private Double thresholdValue;

    @Column(name = "triggered_value")
    private Double triggeredValue;

    @Column(name = "is_triggered")
    @Builder.Default
    private boolean triggered = false;

    @Column(name = "message", length = 500)
    private String message;

    @Column(name = "triggered_at")
    private LocalDateTime triggeredAt;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
    }

    public enum AlertType {
        RSI_OVERBOUGHT, // RSI > threshold (e.g., 70)
        RSI_OVERSOLD, // RSI < threshold (e.g., 30)
        MACD_BULLISH_CROSSOVER,
        MACD_BEARISH_CROSSOVER,
        PRICE_ABOVE,
        PRICE_BELOW
    }
}
