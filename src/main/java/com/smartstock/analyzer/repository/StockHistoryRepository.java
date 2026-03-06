package com.smartstock.analyzer.repository;

import com.smartstock.analyzer.model.StockHistory;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Repository
public interface StockHistoryRepository extends JpaRepository<StockHistory, Long> {

    List<StockHistory> findBySymbolOrderByTradeDateDesc(String symbol);

    List<StockHistory> findBySymbolAndTradeDateBetweenOrderByTradeDateAsc(
            String symbol, LocalDate from, LocalDate to);

    Optional<StockHistory> findTopBySymbolOrderByTradeDateDesc(String symbol);

    @Query("SELECT sh FROM StockHistory sh WHERE sh.symbol = :symbol ORDER BY sh.tradeDate DESC")
    List<StockHistory> findRecentBySymbol(@Param("symbol") String symbol,
            org.springframework.data.domain.Pageable pageable);

    @Query("SELECT sh FROM StockHistory sh WHERE sh.symbol = :symbol AND sh.intervalType = :interval ORDER BY sh.tradeDate DESC")
    List<StockHistory> findBySymbolAndInterval(@Param("symbol") String symbol,
            @Param("interval") String interval,
            org.springframework.data.domain.Pageable pageable);

    boolean existsBySymbolAndTradeDate(String symbol, LocalDate tradeDate);

    long countBySymbol(String symbol);
}
