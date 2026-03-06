package com.smartstock.analyzer.service;

import com.smartstock.analyzer.dto.WatchlistDto;
import com.smartstock.analyzer.dto.WatchlistRequest;
import com.smartstock.analyzer.model.User;
import com.smartstock.analyzer.model.Watchlist;
import com.smartstock.analyzer.repository.SignalRepository;
import com.smartstock.analyzer.repository.StockRepository;
import com.smartstock.analyzer.repository.WatchlistRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class WatchlistService {

    private final WatchlistRepository watchlistRepository;
    private final SignalRepository signalRepository;
    private final StockRepository stockRepository;
    private final SignalEngineService signalEngineService;

    public Page<WatchlistDto> getWatchlist(Pageable pageable) {
        Long userId = getCurrentUser().getId();
        return watchlistRepository.findByUserId(userId, pageable)
                .map(this::toDto);
    }

    @Transactional
    public WatchlistDto addToWatchlist(WatchlistRequest request) {
        User user = getCurrentUser();
        String symbol = request.getSymbol().toUpperCase();

        if (watchlistRepository.existsByUserIdAndSymbol(user.getId(), symbol)) {
            throw new RuntimeException("Stock " + symbol + " is already in your watchlist");
        }

        Watchlist watchlist = Watchlist.builder()
                .user(user)
                .symbol(symbol)
                .alertEnabled(request.isAlertEnabled())
                .rsiAlertThreshold(request.getRsiAlertThreshold() != null
                        ? request.getRsiAlertThreshold()
                        : 70.0)
                .notes(request.getNotes())
                .build();

        Watchlist saved = watchlistRepository.save(watchlist);
        log.info("Added {} to watchlist for user {}", symbol, user.getUsername());
        return toDto(saved);
    }

    @Transactional
    public void removeFromWatchlist(String symbol) {
        Long userId = getCurrentUser().getId();
        if (!watchlistRepository.existsByUserIdAndSymbol(userId, symbol.toUpperCase())) {
            throw new RuntimeException("Stock " + symbol + " not found in your watchlist");
        }
        watchlistRepository.deleteByUserIdAndSymbol(userId, symbol.toUpperCase());
        log.info("Removed {} from watchlist for user {}", symbol, userId);
    }

    private WatchlistDto toDto(Watchlist wl) {
        String companyName = stockRepository.findBySymbol(wl.getSymbol())
                .map(s -> s.getCompanyName())
                .orElse(wl.getSymbol());

        var latestSignal = signalRepository.findTopBySymbolOrderByCreatedAtDesc(wl.getSymbol())
                .map(s -> com.smartstock.analyzer.dto.SignalDto.builder()
                        .id(s.getId())
                        .symbol(s.getSymbol())
                        .signalType(s.getSignalType())
                        .signalStrength(s.getSignalStrength())
                        .rsiValue(s.getRsiValue())
                        .currentPrice(s.getCurrentPrice())
                        .reasoning(s.getReasoning())
                        .createdAt(s.getCreatedAt())
                        .build())
                .orElse(null);

        return WatchlistDto.builder()
                .id(wl.getId())
                .symbol(wl.getSymbol())
                .companyName(companyName)
                .alertEnabled(wl.isAlertEnabled())
                .rsiAlertThreshold(wl.getRsiAlertThreshold())
                .notes(wl.getNotes())
                .addedAt(wl.getAddedAt())
                .latestSignal(latestSignal)
                .build();
    }

    private User getCurrentUser() {
        return (User) SecurityContextHolder.getContext().getAuthentication().getPrincipal();
    }
}
