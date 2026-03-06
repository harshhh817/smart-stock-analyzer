package com.smartstock.analyzer.model;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "stocks")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Stock {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 20)
    private String symbol;

    @Column(nullable = false)
    private String companyName;

    @Column(length = 50)
    private String exchange;

    @Column(length = 50)
    private String sector;

    @Column(precision = 18, scale = 4)
    private BigDecimal currentPrice;

    @Column(precision = 18, scale = 4)
    private BigDecimal previousClose;

    @Column(precision = 10, scale = 2)
    private BigDecimal changePercent;

    @Column(precision = 18, scale = 4)
    private BigDecimal volume;

    @Column(precision = 18, scale = 4)
    private BigDecimal marketCap;

    @Column(name = "last_updated")
    private LocalDateTime lastUpdated;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
        lastUpdated = LocalDateTime.now();
    }

    @PreUpdate
    protected void onUpdate() {
        lastUpdated = LocalDateTime.now();
    }
}
