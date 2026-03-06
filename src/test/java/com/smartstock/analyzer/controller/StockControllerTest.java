package com.smartstock.analyzer.controller;

import com.smartstock.analyzer.config.TestSecurityConfig;
import com.smartstock.analyzer.dto.StockDto;
import com.smartstock.analyzer.model.StockHistory;
import com.smartstock.analyzer.security.JwtAuthenticationFilter;
import com.smartstock.analyzer.security.JwtTokenProvider;
import com.smartstock.analyzer.service.CustomUserDetailsService;
import com.smartstock.analyzer.service.StockService;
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
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(controllers = StockController.class, excludeAutoConfiguration = {
                org.springframework.boot.autoconfigure.cache.CacheAutoConfiguration.class,
                org.springframework.boot.autoconfigure.data.redis.RedisAutoConfiguration.class,
                org.springframework.boot.autoconfigure.data.redis.RedisRepositoriesAutoConfiguration.class
})
@Import(TestSecurityConfig.class)
class StockControllerTest {

        @Autowired
        MockMvc mockMvc;

        @MockBean
        StockService stockService;
        @MockBean
        com.smartstock.analyzer.security.JwtTokenProvider jwtTokenProvider;
        @MockBean
        com.smartstock.analyzer.service.CustomUserDetailsService customUserDetailsService;

        private StockDto sampleDto(String symbol) {
                return StockDto.builder()
                                .id(1L).symbol(symbol).companyName(symbol + " Corp")
                                .exchange("NASDAQ").currentPrice(new BigDecimal("150.00"))
                                .changePercent(new BigDecimal("1.25"))
                                .lastUpdated(LocalDateTime.now()).build();
        }

        @Test
        @WithMockUser
        @DisplayName("GET /api/stocks — authenticated returns 200 and stock list")
        void getAllStocks_authenticated_returns200() throws Exception {
                when(stockService.getAllStocks()).thenReturn(List.of(sampleDto("AAPL"), sampleDto("TSLA")));

                mockMvc.perform(get("/api/stocks").accept(MediaType.APPLICATION_JSON))
                                .andExpect(status().isOk())
                                .andExpect(jsonPath("$.success").value(true))
                                .andExpect(jsonPath("$.data.length()").value(2))
                                .andExpect(jsonPath("$.data[0].symbol").value("AAPL"));
        }

        @Test
        @DisplayName("GET /api/stocks — unauthenticated returns 401")
        void getAllStocks_unauthenticated_returns401() throws Exception {
                mockMvc.perform(get("/api/stocks"))
                                .andExpect(status().isForbidden());
        }

        @Test
        @WithMockUser
        @DisplayName("GET /api/stocks/{symbol} — returns stock info with price")
        void getStock_returns200() throws Exception {
                when(stockService.getStock("AAPL")).thenReturn(sampleDto("AAPL"));

                mockMvc.perform(get("/api/stocks/AAPL").accept(MediaType.APPLICATION_JSON))
                                .andExpect(status().isOk())
                                .andExpect(jsonPath("$.success").value(true))
                                .andExpect(jsonPath("$.data.symbol").value("AAPL"))
                                .andExpect(jsonPath("$.data.currentPrice").value(150.00));
        }

        @Test
        @DisplayName("GET /api/stocks/{symbol} — unauthenticated returns 401")
        void getStock_unauthenticated_returns401() throws Exception {
                mockMvc.perform(get("/api/stocks/AAPL"))
                                .andExpect(status().isForbidden());
        }

        @Test
        @WithMockUser
        @DisplayName("POST /api/stocks/{symbol}/refresh — triggers refresh")
        void refreshStock_returns200() throws Exception {
                doNothing().when(stockService).refreshStock("AAPL");

                mockMvc.perform(post("/api/stocks/AAPL/refresh"))
                                .andExpect(status().isOk())
                                .andExpect(jsonPath("$.success").value(true))
                                .andExpect(jsonPath("$.message").value("AAPL refreshed successfully"));

                verify(stockService).refreshStock("AAPL");
        }

        @Test
        @WithMockUser
        @DisplayName("GET /api/stocks/{symbol}/history — returns paginated history")
        void getHistory_returnsPaginatedData() throws Exception {
                StockHistory h = StockHistory.builder()
                                .id(1L).symbol("AAPL").tradeDate(LocalDate.now())
                                .closePrice(new BigDecimal("150.00")).intervalType("1d").build();
                when(stockService.getStockHistory("AAPL", 90)).thenReturn(List.of(h));

                mockMvc.perform(get("/api/stocks/AAPL/history?days=90&page=0&size=10"))
                                .andExpect(status().isOk())
                                .andExpect(jsonPath("$.success").value(true))
                                .andExpect(jsonPath("$.data.content.length()").value(1))
                                .andExpect(jsonPath("$.data.totalElements").value(1));
        }

        @Test
        @WithMockUser
        @DisplayName("GET /api/stocks/{symbol}/history — empty history returns empty page")
        void getHistory_emptyHistory_returnsEmptyPage() throws Exception {
                when(stockService.getStockHistory(anyString(), anyInt())).thenReturn(List.of());

                mockMvc.perform(get("/api/stocks/TSLA/history"))
                                .andExpect(status().isOk())
                                .andExpect(jsonPath("$.data.totalElements").value(0));
        }
}
