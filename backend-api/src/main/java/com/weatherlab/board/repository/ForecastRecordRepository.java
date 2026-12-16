package com.weatherlab.board.repository;

import com.weatherlab.board.entity.ForecastRecordEntity;
import java.time.Instant;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ForecastRecordRepository extends JpaRepository<ForecastRecordEntity, Long> {
    List<ForecastRecordEntity> findAllByOrderByIssuedAtUtcDesc();
    List<ForecastRecordEntity> findByRegionCodeOrderByIssuedAtUtcDesc(String regionCode);
    boolean existsByRegionCodeAndIssuedAtUtc(String regionCode, Instant issuedAtUtc);
}