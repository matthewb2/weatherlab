package com.weatherlab.board.dto;

import com.weatherlab.board.enums.VerificationStatus;
import jakarta.validation.constraints.NotBlank;
import java.time.Instant;

public class ForecastDtos {

    public record CreateForecastRequest(
        @NotBlank String regionCode,
        @NotBlank String regionName,
        Integer gridNx,
        Integer gridNy,
        @NotBlank String forecastSummary,
        String forecastDetail,
        Instant issuedAtUtc,
        Instant targetWindowStartUtc,
        Instant targetWindowEndUtc
    ) {}

    public record FeedbackSummary(
        long total,
        long matched,
        long mismatched,
        long partial,
        int matchRatePct,
        int mismatchRatePct
    ) {}

    public record ForecastResponse(
        Long id,
        String regionCode,
        String regionName,
        String forecastSummary,
        String forecastDetail,
        Instant issuedAtUtc,
        VerificationStatus verificationStatus,
        FeedbackSummary summary
    ) {}
}