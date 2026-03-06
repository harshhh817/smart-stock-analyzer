package com.smartstock.analyzer.repository;

import com.smartstock.analyzer.model.Signal;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface SignalRepository extends JpaRepository<Signal, Long> {

    Optional<Signal> findTopBySymbolOrderByCreatedAtDesc(String symbol);

    List<Signal> findBySymbolOrderByCreatedAtDesc(String symbol);

    List<Signal> findBySignalTypeOrderByCreatedAtDesc(Signal.SignalType signalType);

    @Query("SELECT s FROM Signal s WHERE s.symbol = :symbol AND s.createdAt >= :since ORDER BY s.createdAt DESC")
    List<Signal> findRecentSignals(@Param("symbol") String symbol,
            @Param("since") LocalDateTime since);

    @Query("SELECT s FROM Signal s WHERE s.createdAt = " +
            "(SELECT MAX(s2.createdAt) FROM Signal s2 WHERE s2.symbol = s.symbol) " +
            "AND s.symbol IN :symbols")
    List<Signal> findLatestSignalsForSymbols(@Param("symbols") List<String> symbols);
}
