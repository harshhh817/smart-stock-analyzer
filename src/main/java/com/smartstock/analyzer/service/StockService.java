package com.smartstock.analyzer.service;

import com.smartstock.analyzer.dto.StockDto;
import com.smartstock.analyzer.model.Stock;
import com.smartstock.analyzer.model.StockHistory;
import com.smartstock.analyzer.repository.StockHistoryRepository;
import com.smartstock.analyzer.repository.StockRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class StockService {

    private final StockRepository stockRepository;
    private final StockHistoryRepository historyRepository;
    private final StockDataFetcherService dataFetcherService;

    @Cacheable(value = "stockData", key = "#symbol")
    public StockDto getStock(String symbol) {
        String upperSymbol = symbol.toUpperCase();
        Stock stock = stockRepository.findBySymbol(upperSymbol)
                .orElseGet(() -> fetchAndSaveStock(upperSymbol));
        return toDto(stock);
    }

    @Transactional
    public Stock fetchAndSaveStock(String symbol) {
        log.info("Fetching stock data for: {}", symbol);
        Stock fetched = dataFetcherService.fetchStockInfo(symbol);

        return stockRepository.findBySymbol(symbol)
                .map(existing -> {
                    existing.setCurrentPrice(fetched.getCurrentPrice());
                    existing.setPreviousClose(fetched.getPreviousClose());
                    existing.setChangePercent(fetched.getChangePercent());
                    existing.setVolume(fetched.getVolume());
                    existing.setMarketCap(fetched.getMarketCap());
                    return stockRepository.save(existing);
                })
                .orElseGet(() -> stockRepository.save(fetched));
    }

    @Transactional
    @CacheEvict(value = "stockData", key = "#symbol")
    public void refreshStock(String symbol) {
        fetchAndSaveStock(symbol.toUpperCase());
        fetchAndSaveHistory(symbol.toUpperCase(), 90);
        log.info("Refreshed stock data for: {}", symbol);
    }

    @Transactional
    public void fetchAndSaveHistory(String symbol, int days) {
        log.info("Fetching {} days of history for: {}", days, symbol);
        LocalDate from = LocalDate.now().minusDays(days);
        LocalDate to = LocalDate.now();

        List<StockHistory> history = dataFetcherService.fetchStockHistory(symbol, from, to);
        for (StockHistory record : history) {
            if (!historyRepository.existsBySymbolAndTradeDate(record.getSymbol(), record.getTradeDate())) {
                historyRepository.save(record);
            }
        }
        log.info("Saved {} history records for {}", history.size(), symbol);
    }

    public List<StockHistory> getStockHistory(String symbol, int days) {
        LocalDate from = LocalDate.now().minusDays(days);
        return historyRepository.findBySymbolAndTradeDateBetweenOrderByTradeDateAsc(
                symbol.toUpperCase(), from, LocalDate.now());
    }

    public List<StockDto> getAllStocks() {
        return stockRepository.findAllByOrderBySymbolAsc()
                .stream().map(this::toDto).toList();
    }

    private StockDto toDto(Stock stock) {
        return StockDto.builder()
                .id(stock.getId())
                .symbol(stock.getSymbol())
                .companyName(stock.getCompanyName())
                .exchange(stock.getExchange())
                .sector(stock.getSector())
                .currentPrice(stock.getCurrentPrice())
                .previousClose(stock.getPreviousClose())
                .changePercent(stock.getChangePercent())
                .volume(stock.getVolume())
                .marketCap(stock.getMarketCap())
                .lastUpdated(stock.getLastUpdated())
                .build();
    }
}
