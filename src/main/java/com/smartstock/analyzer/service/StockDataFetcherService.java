package com.smartstock.analyzer.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.smartstock.analyzer.model.Stock;
import com.smartstock.analyzer.model.StockHistory;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.util.UriComponentsBuilder;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;

/**
 * Fetches real-time and historical stock data from Alpha Vantage API.
 *
 * Replace API_KEY in application.yml with your free key:
 * https://www.alphavantage.co/support/#api-key
 *
 * Alternative: Set stock.api.provider=yahoo-finance to use Yahoo Finance
 * (no API key needed but less reliable).
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class StockDataFetcherService {

    private final RestTemplate restTemplate;
    private final ObjectMapper objectMapper;

    @Value("${stock.api.alpha-vantage.base-url:https://www.alphavantage.co/query}")
    private String alphaVantageBaseUrl;

    @Value("${stock.api.alpha-vantage.api-key:demo}")
    private String alphaVantageApiKey;

    @Value("${stock.api.yahoo-finance.base-url:https://query1.finance.yahoo.com/v8/finance/chart}")
    private String yahooBaseUrl;

    @Value("${stock.api.provider:alpha-vantage}")
    private String provider;

    // ──────────────────────────────────────────────────────
    // Fetch real-time quote
    // ──────────────────────────────────────────────────────

    public Stock fetchStockInfo(String symbol) {
        if ("yahoo-finance".equalsIgnoreCase(provider)) {
            return fetchFromYahooFinance(symbol);
        }
        return fetchFromAlphaVantage(symbol);
    }

    private Stock fetchFromAlphaVantage(String symbol) {
        try {
            String url = UriComponentsBuilder.fromHttpUrl(alphaVantageBaseUrl)
                    .queryParam("function", "GLOBAL_QUOTE")
                    .queryParam("symbol", symbol)
                    .queryParam("apikey", alphaVantageApiKey)
                    .toUriString();

            String response = restTemplate.getForObject(url, String.class);
            JsonNode root = objectMapper.readTree(response);
            JsonNode quote = root.path("Global Quote");

            if (quote.isMissingNode() || quote.isEmpty()) {
                log.warn("Alpha Vantage returned empty data for {}", symbol);
                return buildDemoStock(symbol);
            }

            BigDecimal price = safeDecimal(quote.path("05. price").asText());
            BigDecimal prev = safeDecimal(quote.path("08. previous close").asText());
            BigDecimal change = safeDecimal(quote.path("10. change percent").asText().replace("%", ""));
            BigDecimal volume = safeDecimal(quote.path("06. volume").asText());

            return Stock.builder()
                    .symbol(symbol)
                    .companyName(symbol + " Inc.")
                    .exchange("NASDAQ")
                    .currentPrice(price)
                    .previousClose(prev)
                    .changePercent(change)
                    .volume(volume)
                    .build();

        } catch (Exception e) {
            log.error("Error fetching from Alpha Vantage for {}: {}", symbol, e.getMessage());
            return buildDemoStock(symbol);
        }
    }

    private Stock fetchFromYahooFinance(String symbol) {
        try {
            String url = yahooBaseUrl + "/" + symbol + "?interval=1d&range=1d";
            String response = restTemplate.getForObject(url, String.class);
            JsonNode root = objectMapper.readTree(response);
            JsonNode meta = root.path("chart").path("result").get(0).path("meta");

            BigDecimal price = safeDecimal(meta.path("regularMarketPrice").asText());
            BigDecimal prev = safeDecimal(meta.path("previousClose").asText());
            BigDecimal change = price != null && prev != null && prev.compareTo(BigDecimal.ZERO) > 0
                    ? price.subtract(prev).divide(prev, new java.math.MathContext(5)).multiply(BigDecimal.valueOf(100))
                    : BigDecimal.ZERO;

            return Stock.builder()
                    .symbol(symbol)
                    .companyName(meta.path("longName").asText(symbol))
                    .exchange(meta.path("exchangeName").asText("NASDAQ"))
                    .currentPrice(price)
                    .previousClose(prev)
                    .changePercent(change)
                    .marketCap(safeDecimal(meta.path("marketCap").asText()))
                    .build();

        } catch (Exception e) {
            log.error("Error fetching from Yahoo Finance for {}: {}", symbol, e.getMessage());
            return buildDemoStock(symbol);
        }
    }

    // ──────────────────────────────────────────────────────
    // Fetch historical data (Alpha Vantage TIME_SERIES_DAILY)
    // ──────────────────────────────────────────────────────

    public List<StockHistory> fetchStockHistory(String symbol, LocalDate from, LocalDate to) {
        if ("yahoo-finance".equalsIgnoreCase(provider)) {
            return fetchHistoryFromYahoo(symbol, from, to);
        }
        return fetchHistoryFromAlphaVantage(symbol, from, to);
    }

    private List<StockHistory> fetchHistoryFromAlphaVantage(String symbol, LocalDate from, LocalDate to) {
        List<StockHistory> result = new ArrayList<>();
        try {
            String url = UriComponentsBuilder.fromHttpUrl(alphaVantageBaseUrl)
                    .queryParam("function", "TIME_SERIES_DAILY_ADJUSTED")
                    .queryParam("symbol", symbol)
                    .queryParam("outputsize", "full")
                    .queryParam("apikey", alphaVantageApiKey)
                    .toUriString();

            String response = restTemplate.getForObject(url, String.class);
            JsonNode root = objectMapper.readTree(response);
            JsonNode timeSeries = root.path("Time Series (Daily)");

            timeSeries.fields().forEachRemaining(entry -> {
                LocalDate date = LocalDate.parse(entry.getKey());
                if (!date.isBefore(from) && !date.isAfter(to)) {
                    JsonNode day = entry.getValue();
                    StockHistory history = StockHistory.builder()
                            .symbol(symbol)
                            .tradeDate(date)
                            .openPrice(safeDecimal(day.path("1. open").asText()))
                            .highPrice(safeDecimal(day.path("2. high").asText()))
                            .lowPrice(safeDecimal(day.path("3. low").asText()))
                            .closePrice(safeDecimal(day.path("4. close").asText()))
                            .adjClosePrice(safeDecimal(day.path("5. adjusted close").asText()))
                            .volume(safeDecimal(day.path("6. volume").asText()))
                            .intervalType("1d")
                            .build();
                    result.add(history);
                }
            });

        } catch (Exception e) {
            log.error("Error fetching history from Alpha Vantage for {}: {}", symbol, e.getMessage());
        }
        return result;
    }

    private List<StockHistory> fetchHistoryFromYahoo(String symbol, LocalDate from, LocalDate to) {
        List<StockHistory> result = new ArrayList<>();
        try {
            long fromEpoch = from.atStartOfDay(ZoneId.systemDefault()).toEpochSecond();
            long toEpoch = to.atStartOfDay(ZoneId.systemDefault()).toEpochSecond();

            String url = yahooBaseUrl + "/" + symbol
                    + "?interval=1d&period1=" + fromEpoch + "&period2=" + toEpoch;

            String response = restTemplate.getForObject(url, String.class);
            JsonNode root = objectMapper.readTree(response);
            JsonNode chartResult = root.path("chart").path("result").get(0);
            JsonNode timestamps = chartResult.path("timestamp");
            JsonNode indicators = chartResult.path("indicators").path("quote").get(0);
            JsonNode adjClose = chartResult.path("indicators").path("adjclose").get(0)
                    .path("adjclose");

            for (int i = 0; i < timestamps.size(); i++) {
                long ts = timestamps.get(i).asLong();
                LocalDate date = Instant.ofEpochSecond(ts)
                        .atZone(ZoneId.systemDefault()).toLocalDate();

                StockHistory history = StockHistory.builder()
                        .symbol(symbol)
                        .tradeDate(date)
                        .openPrice(safeDecimal(indicators.path("open").get(i).asText()))
                        .highPrice(safeDecimal(indicators.path("high").get(i).asText()))
                        .lowPrice(safeDecimal(indicators.path("low").get(i).asText()))
                        .closePrice(safeDecimal(indicators.path("close").get(i).asText()))
                        .adjClosePrice(i < adjClose.size()
                                ? safeDecimal(adjClose.get(i).asText())
                                : null)
                        .volume(safeDecimal(indicators.path("volume").get(i).asText()))
                        .intervalType("1d")
                        .build();
                result.add(history);
            }

        } catch (Exception e) {
            log.error("Error fetching history from Yahoo Finance for {}: {}", symbol, e.getMessage());
        }
        return result;
    }

    // ──────────────────────────────────────────────────────
    // Helpers
    // ──────────────────────────────────────────────────────

    private BigDecimal safeDecimal(String value) {
        try {
            if (value == null || value.isBlank() || "null".equalsIgnoreCase(value))
                return null;
            return new BigDecimal(value.trim());
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private Stock buildDemoStock(String symbol) {
        // Fallback demo data when API is unavailable
        return Stock.builder()
                .symbol(symbol)
                .companyName(symbol + " Corporation")
                .exchange("NASDAQ")
                .currentPrice(new BigDecimal("150.00"))
                .previousClose(new BigDecimal("148.50"))
                .changePercent(new BigDecimal("1.01"))
                .volume(new BigDecimal("1000000"))
                .build();
    }
}
