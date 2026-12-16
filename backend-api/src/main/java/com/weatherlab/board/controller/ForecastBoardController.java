package com.weatherlab.board.controller;

import com.weatherlab.board.dto.FeedbackDtos.CreateFeedbackRequest;
import com.weatherlab.board.dto.FeedbackDtos.FeedbackResponse;
import com.weatherlab.board.dto.ForecastDtos.CreateForecastRequest;
import com.weatherlab.board.dto.ForecastDtos.ForecastResponse;
import com.weatherlab.board.service.ForecastBoardService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
public class ForecastBoardController {

    private final ForecastBoardService boardService;

    public ForecastBoardController(ForecastBoardService boardService) {
        this.boardService = boardService;
    }

    @GetMapping("/forecasts")
    public List<ForecastResponse> getForecasts(
        @RequestParam(required = false) String regionCode
    ) {
        return boardService.getForecasts(regionCode);
    }

    @PostMapping("/forecasts")
    @ResponseStatus(HttpStatus.CREATED)
    public ForecastResponse createForecast(@Valid @RequestBody CreateForecastRequest request) {
        return boardService.createForecast(request);
    }

    @GetMapping("/forecasts/{forecastId}/feedbacks")
    public List<FeedbackResponse> getFeedbacks(
        @PathVariable Long forecastId,
        @RequestParam(required = false, defaultValue = "ALL") String verdict
    ) {
        return boardService.getFeedbacks(forecastId, verdict);
    }

    @PostMapping("/forecasts/{forecastId}/feedbacks")
    @ResponseStatus(HttpStatus.CREATED)
    public FeedbackResponse addFeedback(
        @PathVariable Long forecastId,
        @Valid @RequestBody CreateFeedbackRequest request
    ) {
        return boardService.addFeedback(forecastId, request);
    }
}