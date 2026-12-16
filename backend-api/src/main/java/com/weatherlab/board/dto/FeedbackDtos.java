package com.weatherlab.board.dto;

import com.weatherlab.board.enums.FeedbackVerdict;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.time.Instant;

public class FeedbackDtos {

    public record CreateFeedbackRequest(
        String authorName,
        String spotLabel,
        @NotNull FeedbackVerdict verdict,
        String predictionPick,
        @NotBlank String note
    ) {}

    public record FeedbackResponse(
        Long id,
        Long forecastId,
        String authorName,
        String spotLabel,
        FeedbackVerdict verdict,
        String note,
        Instant recordedAtUtc
    ) {}
}