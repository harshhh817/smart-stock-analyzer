package com.smartstock.analyzer.service;

import com.smartstock.analyzer.model.Alert;
import com.smartstock.analyzer.model.StockHistory;
import com.smartstock.analyzer.model.User;
import com.smartstock.analyzer.model.Watchlist;
import com.smartstock.analyzer.repository.AlertRepository;
import com.smartstock.analyzer.repository.StockHistoryRepository;
import com.smartstock.analyzer.repository.WatchlistRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AlertServiceTest {

    @Mock
    private AlertRepository alertRepository;
    @Mock
    private WatchlistRepository watchlistRepository;
    @Mock
    private StockHistoryRepository historyRepository;
    @Mock
    private TechnicalIndicatorService indicatorService;

    @InjectMocks
    private AlertService alertService;

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(alertService, "rsiOversold", 30.0);
        ReflectionTestUtils.setField(alertService, "rsiOverbought", 70.0);
        ReflectionTestUtils.setField(alertService, "rsiPeriod", 14);
        ReflectionTestUtils.setField(alertService, "macdFast", 12);
        ReflectionTestUtils.setField(alertService, "macdSlow", 26);
        ReflectionTestUtils.setField(alertService, "macdSignalPeriod", 9);
    }

    private List<StockHistory> buildHistory(int count) {
        List<StockHistory> list = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            list.add(StockHistory.builder()
                    .symbol("AAPL")
                    .tradeDate(LocalDate.now().minusDays(count - i))
                    .closePrice(BigDecimal.valueOf(150 + i))
                    .intervalType("1d")
                    .build());
        }
        return list;
    }

    @Test
    @DisplayName("getUserAlerts delegates to alertRepository")
    void getUserAlerts_delegatesToRepository() {
        Alert a = Alert.builder().id(1L).symbol("AAPL")
                .alertType(Alert.AlertType.RSI_OVERBOUGHT).build();
        when(alertRepository.findByUserId(eq(1L), any(Pageable.class))).thenReturn(new PageImpl<>(List.of(a)));

        Page<Alert> result = alertService.getUserAlerts(1L, Pageable.unpaged());

        assertThat(result.getContent()).hasSize(1);
        assertThat(result.getContent().get(0).getSymbol()).isEqualTo("AAPL");
    }

    @Test
    @DisplayName("checkAndGenerateAlerts skips symbols with insufficient history")
    void checkAndGenerateAlerts_insufficientHistory_skipsAlerts() {
        when(watchlistRepository.findAllWatchedSymbols()).thenReturn(List.of("AAPL"));
        // fewer than rsiPeriod+1 data points
        when(historyRepository.findBySymbolAndInterval(eq("AAPL"), eq("1d"), any(Pageable.class)))
                .thenReturn(buildHistory(5));

        alertService.checkAndGenerateAlerts();

        verify(alertRepository, never()).save(any());
    }

    @Test
    @DisplayName("RSI overbought generates alert")
    void checkAndGenerateAlerts_rsiOverbought_createsAlert() {
        User user = User.builder().id(1L).username("u").email("u@e.com")
                .password("x").role(User.Role.ROLE_USER).enabled(true).build();
        Watchlist wl = Watchlist.builder()
                .user(user).symbol("AAPL").alertEnabled(true).rsiAlertThreshold(70.0).build();

        when(watchlistRepository.findAllWatchedSymbols()).thenReturn(List.of("AAPL"));
        when(historyRepository.findBySymbolAndInterval(eq("AAPL"), eq("1d"), any(Pageable.class)))
                .thenReturn(buildHistory(60));
        when(indicatorService.calculateRSI(anyList(), eq(14))).thenReturn(new BigDecimal("80")); // overbought
        when(indicatorService.calculateMACD(anyList(), eq(12), eq(26), eq(9))).thenReturn(null);
        when(watchlistRepository.findAlertEnabledBySymbol("AAPL")).thenReturn(List.of(wl));

        alertService.checkAndGenerateAlerts();

        ArgumentCaptor<Alert> captor = ArgumentCaptor.forClass(Alert.class);
        verify(alertRepository, atLeastOnce()).save(captor.capture());
        assertThat(captor.getValue().getAlertType()).isEqualTo(Alert.AlertType.RSI_OVERBOUGHT);
    }

    @Test
    @DisplayName("RSI oversold generates alert")
    void checkAndGenerateAlerts_rsiOversold_createsAlert() {
        User user = User.builder().id(1L).username("u").email("u@e.com")
                .password("x").role(User.Role.ROLE_USER).enabled(true).build();
        Watchlist wl = Watchlist.builder()
                .user(user).symbol("AAPL").alertEnabled(true).rsiAlertThreshold(70.0).build();

        when(watchlistRepository.findAllWatchedSymbols()).thenReturn(List.of("AAPL"));
        when(historyRepository.findBySymbolAndInterval(eq("AAPL"), eq("1d"), any(Pageable.class)))
                .thenReturn(buildHistory(60));
        when(indicatorService.calculateRSI(anyList(), eq(14))).thenReturn(new BigDecimal("20")); // oversold
        when(indicatorService.calculateMACD(anyList(), eq(12), eq(26), eq(9))).thenReturn(null);
        when(watchlistRepository.findAlertEnabledBySymbol("AAPL")).thenReturn(List.of(wl));

        alertService.checkAndGenerateAlerts();

        ArgumentCaptor<Alert> captor = ArgumentCaptor.forClass(Alert.class);
        verify(alertRepository, atLeastOnce()).save(captor.capture());
        assertThat(captor.getValue().getAlertType()).isEqualTo(Alert.AlertType.RSI_OVERSOLD);
    }

    @Test
    @DisplayName("checkAndGenerateAlerts with no watched symbols does nothing")
    void checkAndGenerateAlerts_emptyWatchlist_doesNothing() {
        when(watchlistRepository.findAllWatchedSymbols()).thenReturn(List.of());
        alertService.checkAndGenerateAlerts();
        verifyNoInteractions(historyRepository, alertRepository, indicatorService);
    }
}
