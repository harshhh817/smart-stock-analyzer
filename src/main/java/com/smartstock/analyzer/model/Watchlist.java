package com.smartstock.analyzer.model;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "watchlist", indexes = {
        @Index(name = "idx_watchlist_user_symbol", columnList = "user_id, symbol", unique = true)
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Watchlist {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Column(nullable = false, length = 20)
    private String symbol;

    @Column(name = "alert_enabled")
    @Builder.Default
    private boolean alertEnabled = true;

    @Column(name = "rsi_alert_threshold", columnDefinition = "DECIMAL(5,2) DEFAULT 70.00")
    @Builder.Default
    private Double rsiAlertThreshold = 70.0;

    @Column(name = "added_at", nullable = false, updatable = false)
    private LocalDateTime addedAt;

    @Column(name = "notes", length = 500)
    private String notes;

    @PrePersist
    protected void onCreate() {
        addedAt = LocalDateTime.now();
    }
}
