package com.smartstock.analyzer.controller;

import com.smartstock.analyzer.config.TestSecurityConfig;
import com.smartstock.analyzer.dto.AnalysisDto;
import com.smartstock.analyzer.dto.SignalDto;
import com.smartstock.analyzer.model.Signal;
import com.smartstock.analyzer.security.JwtAuthenticationFilter;
import com.smartstock.analyzer.security.JwtTokenProvider;
import com.smartstock.analyzer.service.CustomUserDetailsService;
import com.smartstock.analyzer.service.SignalEngineService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(controllers = AnalysisController.class, excludeAutoConfiguration = {
                org.springframework.boot.autoconfigure.cache.CacheAutoConfiguration.class,
                org.springframework.boot.autoconfigure.data.redis.RedisAutoConfiguration.class,
                org.springframework.boot.autoconfigure.data.redis.RedisRepositoriesAutoConfiguration.class
})
@Import(TestSecurityConfig.class)
class AnalysisControllerTest {

        @Autowired
        MockMvc mockMvc;

        @MockBean
        SignalEngineService signalEngineService;
        @MockBean
        com.smartstock.analyzer.security.JwtTokenProvider jwtTokenProvider;
        @MockBean
        com.smartstock.analyzer.service.CustomUserDetailsService customUserDetailsService;

        private AnalysisDto sampleAnalysis(String symbol) {
                return AnalysisDto.builder()
                                .symbol(symbol).currentPrice(new BigDecimal("150.00"))
                                .rsi(new BigDecimal("45.50")).rsiSignal("NEUTRAL")
                                .macd(new BigDecimal("1.25")).macdSignal(new BigDecimal("0.80"))
                                .macdHistogram(new BigDecimal("0.45")).macdTrend("BULLISH")
                                .sma20(new BigDecimal("148.00")).sma50(new BigDecimal("145.00"))
                                .smaTrend("UPTREND").ema12(new BigDecimal("149.00"))
                                .ema26(new BigDecimal("147.00")).emaTrend("BULLISH")
                                .overallSignal("BUY").signalStrength("MODERATE")
                                .reasoning("MACD bullish; SMA uptrend")
                                .analysisTime(LocalDateTime.now()).build();
        }

        private SignalDto sampleSignal(String symbol) {
                return SignalDto.builder()
                                .id(1L).symbol(symbol).signalType(Signal.SignalType.BUY)
                                .signalStrength(Signal.SignalStrength.MODERATE)
                                .rsiValue(new BigDecimal("45.50"))
                                .currentPrice(new BigDecimal("150.00"))
                                .createdAt(LocalDateTime.now()).build();
        }

        @Test
        @WithMockUser
        @DisplayName("GET /api/analysis/{symbol} — returns full analysis with BUY signal")
        void analyzeStock_returns200() throws Exception {
                when(signalEngineService.analyzeStock("AAPL")).thenReturn(sampleAnalysis("AAPL"));

                mockMvc.perform(get("/api/analysis/AAPL").accept(MediaType.APPLICATION_JSON))
                                .andExpect(status().isOk())
                                .andExpect(jsonPath("$.success").value(true))
                                .andExpect(jsonPath("$.data.symbol").value("AAPL"))
                                .andExpect(jsonPath("$.data.overallSignal").value("BUY"))
                                .andExpect(jsonPath("$.data.rsiSignal").value("NEUTRAL"))
                                .andExpect(jsonPath("$.data.macdTrend").value("BULLISH"))
                                .andExpect(jsonPath("$.message").value("Analysis complete — signal: BUY"));
        }

        @Test
        @DisplayName("GET /api/analysis/{symbol} — unauthenticated returns 401")
        void analyzeStock_unauthenticated_returns401() throws Exception {
                mockMvc.perform(get("/api/analysis/AAPL"))
                                .andExpect(status().isForbidden());
        }

        @Test
        @WithMockUser
        @DisplayName("GET /api/analysis/{symbol} — no history returns 400 with error message")
        void analyzeStock_noHistory_returns400() throws Exception {
                when(signalEngineService.analyzeStock(anyString()))
                                .thenThrow(new RuntimeException("No historical data available for symbol: UNKNOWN"));

                mockMvc.perform(get("/api/analysis/UNKNOWN"))
                                .andExpect(status().isBadRequest())
                                .andExpect(jsonPath("$.success").value(false))
                                .andExpect(jsonPath("$.message")
                                                .value("No historical data available for symbol: UNKNOWN"));
        }

        @Test
        @WithMockUser
        @DisplayName("GET /api/analysis/{symbol}/signal — returns latest signal")
        void getLatestSignal_returns200() throws Exception {
                when(signalEngineService.getLatestSignal("AAPL")).thenReturn(sampleSignal("AAPL"));

                mockMvc.perform(get("/api/analysis/AAPL/signal").accept(MediaType.APPLICATION_JSON))
                                .andExpect(status().isOk())
                                .andExpect(jsonPath("$.success").value(true))
                                .andExpect(jsonPath("$.data.signalType").value("BUY"))
                                .andExpect(jsonPath("$.data.symbol").value("AAPL"));
        }

        @Test
        @WithMockUser
        @DisplayName("GET /api/analysis/{symbol}/signal — not found returns 400")
        void getLatestSignal_notFound_returns400() throws Exception {
                when(signalEngineService.getLatestSignal(anyString()))
                                .thenThrow(new RuntimeException("No signal found for symbol: UNKNOWN"));

                mockMvc.perform(get("/api/analysis/UNKNOWN/signal"))
                                .andExpect(status().isBadRequest())
                                .andExpect(jsonPath("$.success").value(false))
                                .andExpect(jsonPath("$.message").value("No signal found for symbol: UNKNOWN"));
        }

        @Test
        @WithMockUser
        @DisplayName("GET /api/analysis/{symbol}/signals — returns full signal history")
        void getSignalHistory_returns200() throws Exception {
                when(signalEngineService.getSignalHistory("TSLA"))
                                .thenReturn(List.of(sampleSignal("TSLA"), sampleSignal("TSLA")));

                mockMvc.perform(get("/api/analysis/TSLA/signals").accept(MediaType.APPLICATION_JSON))
                                .andExpect(status().isOk())
                                .andExpect(jsonPath("$.success").value(true))
                                .andExpect(jsonPath("$.data.length()").value(2));
        }

        @Test
        @WithMockUser
        @DisplayName("GET /api/analysis/{symbol}/signals — empty list returns 200")
        void getSignalHistory_empty_returns200() throws Exception {
                when(signalEngineService.getSignalHistory("MSFT")).thenReturn(List.of());

                mockMvc.perform(get("/api/analysis/MSFT/signals"))
                                .andExpect(status().isOk())
                                .andExpect(jsonPath("$.data.length()").value(0))
                                .andExpect(jsonPath("$.message").value("0 signal(s) found"));
        }
}
