package com.smartstock.analyzer.repository;

import com.smartstock.analyzer.model.Stock;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface StockRepository extends JpaRepository<Stock, Long> {

    Optional<Stock> findBySymbol(String symbol);

    boolean existsBySymbol(String symbol);

    @Query("SELECT s FROM Stock s WHERE s.lastUpdated < CURRENT_TIMESTAMP - 15 MINUTE")
    List<Stock> findStaleStocks();

    List<Stock> findAllByOrderBySymbolAsc();
}
