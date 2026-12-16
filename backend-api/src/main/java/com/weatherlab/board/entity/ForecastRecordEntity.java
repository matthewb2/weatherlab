package com.weatherlab.board.entity;

import com.weatherlab.board.enums.VerificationStatus;
import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "forecast_records")
public class ForecastRecordEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "region_code", nullable = false, length = 32)
    private String regionCode;

    @Column(name = "region_name", nullable = false, length = 100)
    private String regionName;

    @Column(name = "grid_nx")
    private Integer gridNx;

    @Column(name = "grid_ny")
    private Integer gridNy;

    @Column(name = "forecast_summary", nullable = false, length = 255)
    private String forecastSummary;

    @Column(name = "forecast_detail", columnDefinition = "TEXT")
    private String forecastDetail;

    @Column(name = "issued_at_utc", nullable = false)
    private Instant issuedAtUtc;

    @Column(name = "target_window_start_utc")
    private Instant targetWindowStartUtc;

    @Column(name = "target_window_end_utc")
    private Instant targetWindowEndUtc;

    @Enumerated(EnumType.STRING)
    @Column(name = "verification_status", nullable = false, length = 24)
    private VerificationStatus verificationStatus = VerificationStatus.COLLECTING;

    @Column(name = "created_at_utc", nullable = false, updatable = false)
    private Instant createdAtUtc;

    @Column(name = "updated_at_utc", nullable = false)
    private Instant updatedAtUtc;

    @PrePersist
    protected void onCreate() {
        Instant now = Instant.now();
        if (issuedAtUtc == null) {
            issuedAtUtc = now;
        }
        createdAtUtc = now;
        updatedAtUtc = now;
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAtUtc = Instant.now();
    }

    // Getters & Setters
    public Long getId() { return id; }
    public String getRegionCode() { return regionCode; }
    public void setRegionCode(String regionCode) { this.regionCode = regionCode; }
    public String getRegionName() { return regionName; }
    public void setRegionName(String regionName) { this.regionName = regionName; }
    public Integer getGridNx() { return gridNx; }
    public void setGridNx(Integer gridNx) { this.gridNx = gridNx; }
    public Integer getGridNy() { return gridNy; }
    public void setGridNy(Integer gridNy) { this.gridNy = gridNy; }
    public String getForecastSummary() { return forecastSummary; }
    public void setForecastSummary(String forecastSummary) { this.forecastSummary = forecastSummary; }
    public String getForecastDetail() { return forecastDetail; }
    public void setForecastDetail(String forecastDetail) { this.forecastDetail = forecastDetail; }
    public Instant getIssuedAtUtc() { return issuedAtUtc; }
    public void setIssuedAtUtc(Instant issuedAtUtc) { this.issuedAtUtc = issuedAtUtc; }
    public Instant getTargetWindowStartUtc() { return targetWindowStartUtc; }
    public void setTargetWindowStartUtc(Instant targetWindowStartUtc) { this.targetWindowStartUtc = targetWindowStartUtc; }
    public Instant getTargetWindowEndUtc() { return targetWindowEndUtc; }
    public void setTargetWindowEndUtc(Instant targetWindowEndUtc) { this.targetWindowEndUtc = targetWindowEndUtc; }
    public VerificationStatus getVerificationStatus() { return verificationStatus; }
    public void setVerificationStatus(VerificationStatus verificationStatus) { this.verificationStatus = verificationStatus; }
    public Instant getCreatedAtUtc() { return createdAtUtc; }
    public Instant getUpdatedAtUtc() { return updatedAtUtc; }
}