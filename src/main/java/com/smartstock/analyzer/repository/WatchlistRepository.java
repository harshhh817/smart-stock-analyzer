package com.smartstock.analyzer.repository;

import com.smartstock.analyzer.model.Watchlist;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface WatchlistRepository extends JpaRepository<Watchlist, Long> {
    Page<Watchlist> findByUserId(Long userId, Pageable pageable);

    Optional<Watchlist> findByUserIdAndSymbol(Long userId, String symbol);

    boolean existsByUserIdAndSymbol(Long userId, String symbol);

    void deleteByUserIdAndSymbol(Long userId, String symbol);

    @Query("SELECT DISTINCT w.symbol FROM Watchlist w")
    List<String> findAllDistinctSymbols();

    @Query("SELECT DISTINCT w.symbol FROM Watchlist w WHERE w.alertEnabled = true")
    List<String> findAllWatchedSymbols();

    @Query("SELECT w FROM Watchlist w JOIN FETCH w.user WHERE w.symbol = :symbol AND w.alertEnabled = true")
    List<Watchlist> findAlertEnabledBySymbol(@Param("symbol") String symbol);
}
