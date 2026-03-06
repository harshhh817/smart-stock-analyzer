package com.smartstock.analyzer.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class WatchlistDto {
    private Long id;
    private String symbol;
    private String companyName;
    private boolean alertEnabled;
    private Double rsiAlertThreshold;
    private String notes;
    private LocalDateTime addedAt;
    // Embedded latest signal
    private SignalDto latestSignal;
}
