package com.smartstock.analyzer.repository;

import com.smartstock.analyzer.model.Alert;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface AlertRepository extends JpaRepository<Alert, Long> {
    Page<Alert> findByUserId(Long userId, Pageable pageable);

    List<Alert> findByUserIdAndSymbol(Long userId, String symbol);

    List<Alert> findBySymbolAndTriggeredFalse(String symbol);

    List<Alert> findByTriggeredFalse();

    void deleteByUserIdAndId(Long userId, Long alertId);
}
