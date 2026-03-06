package com.smartstock.analyzer.dto;

import com.smartstock.analyzer.model.Signal;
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
public class SignalDto {
    private Long id;
    private String symbol;
    private Signal.SignalType signalType;
    private Signal.SignalStrength signalStrength;
    private BigDecimal rsiValue;
    private BigDecimal macdValue;
    private BigDecimal macdSignalValue;
    private BigDecimal sma20;
    private BigDecimal sma50;
    private BigDecimal ema12;
    private BigDecimal ema26;
    private BigDecimal currentPrice;
    private String reasoning;
    private LocalDateTime createdAt;
}
