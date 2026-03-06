package com.smartstock.analyzer.service;

import com.smartstock.analyzer.dto.WatchlistDto;
import com.smartstock.analyzer.dto.WatchlistRequest;
import com.smartstock.analyzer.model.User;
import com.smartstock.analyzer.model.Watchlist;
import com.smartstock.analyzer.repository.SignalRepository;
import com.smartstock.analyzer.repository.StockRepository;
import com.smartstock.analyzer.repository.WatchlistRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class WatchlistServiceTest {

    @Mock
    private WatchlistRepository watchlistRepository;
    @Mock
    private SignalRepository signalRepository;
    @Mock
    private StockRepository stockRepository;
    @Mock
    private SignalEngineService signalEngineService;

    @InjectMocks
    private WatchlistService watchlistService;

    private User mockUser;

    @BeforeEach
    void setUp() {
        mockUser = User.builder()
                .id(1L)
                .username("testuser")
                .email("test@example.com")
                .password("password")
                .role(User.Role.ROLE_USER)
                .enabled(true)
                .build();

        // Wire SecurityContext → mockUser
        Authentication authentication = mock(Authentication.class);
        when(authentication.getPrincipal()).thenReturn(mockUser);
        SecurityContext securityContext = mock(SecurityContext.class);
        when(securityContext.getAuthentication()).thenReturn(authentication);
        SecurityContextHolder.setContext(securityContext);
    }

    @Test
    @DisplayName("getWatchlist returns mapped DTOs for the current user")
    void getWatchlist_returnsMappedDtos() {
        Watchlist wl = Watchlist.builder()
                .id(1L).user(mockUser).symbol("AAPL")
                .alertEnabled(true).rsiAlertThreshold(70.0)
                .addedAt(LocalDateTime.now()).build();

        when(watchlistRepository.findByUserId(eq(1L), any(Pageable.class))).thenReturn(new PageImpl<>(List.of(wl)));
        when(stockRepository.findBySymbol("AAPL")).thenReturn(Optional.empty());
        when(signalRepository.findTopBySymbolOrderByCreatedAtDesc("AAPL")).thenReturn(Optional.empty());

        Page<WatchlistDto> result = watchlistService.getWatchlist(Pageable.unpaged());

        assertThat(result.getContent()).hasSize(1);
        assertThat(result.getContent().get(0).getSymbol()).isEqualTo("AAPL");
        verify(watchlistRepository).findByUserId(eq(1L), any(Pageable.class));
    }

    @Test
    @DisplayName("addToWatchlist saves a new watchlist entry")
    void addToWatchlist_savesEntry() {
        WatchlistRequest request = WatchlistRequest.builder()
                .symbol("tsla").alertEnabled(true).rsiAlertThreshold(70.0).build();

        when(watchlistRepository.existsByUserIdAndSymbol(1L, "TSLA")).thenReturn(false);
        Watchlist saved = Watchlist.builder()
                .id(2L).user(mockUser).symbol("TSLA")
                .alertEnabled(true).rsiAlertThreshold(70.0)
                .addedAt(LocalDateTime.now()).build();
        when(watchlistRepository.save(any(Watchlist.class))).thenReturn(saved);
        when(stockRepository.findBySymbol("TSLA")).thenReturn(Optional.empty());
        when(signalRepository.findTopBySymbolOrderByCreatedAtDesc("TSLA")).thenReturn(Optional.empty());

        WatchlistDto result = watchlistService.addToWatchlist(request);

        assertThat(result.getSymbol()).isEqualTo("TSLA");
        verify(watchlistRepository).save(any(Watchlist.class));
    }

    @Test
    @DisplayName("addToWatchlist throws RuntimeException when symbol already in watchlist")
    void addToWatchlist_duplicate_throwsException() {
        WatchlistRequest request = WatchlistRequest.builder()
                .symbol("AAPL").alertEnabled(true).build();

        when(watchlistRepository.existsByUserIdAndSymbol(1L, "AAPL")).thenReturn(true);

        assertThatThrownBy(() -> watchlistService.addToWatchlist(request))
                .isInstanceOf(RuntimeException.class)
                .hasMessageContaining("already in your watchlist");
    }

    @Test
    @DisplayName("removeFromWatchlist deletes the watchlist entry")
    void removeFromWatchlist_deletesEntry() {
        when(watchlistRepository.existsByUserIdAndSymbol(1L, "AAPL")).thenReturn(true);

        watchlistService.removeFromWatchlist("AAPL");

        verify(watchlistRepository).deleteByUserIdAndSymbol(1L, "AAPL");
    }

    @Test
    @DisplayName("removeFromWatchlist throws when symbol not in watchlist")
    void removeFromWatchlist_missing_throwsException() {
        when(watchlistRepository.existsByUserIdAndSymbol(1L, "MSFT")).thenReturn(false);

        assertThatThrownBy(() -> watchlistService.removeFromWatchlist("MSFT"))
                .isInstanceOf(RuntimeException.class)
                .hasMessageContaining("not found in your watchlist");
    }
}
