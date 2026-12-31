package com.weatherlab.board.service;

import com.weatherlab.board.dto.FeedbackDtos.CreateFeedbackRequest;
import com.weatherlab.board.dto.FeedbackDtos.FeedbackResponse;
import com.weatherlab.board.dto.ForecastDtos.CreateForecastRequest;
import com.weatherlab.board.dto.ForecastDtos.FeedbackSummary;
import com.weatherlab.board.dto.ForecastDtos.ForecastResponse;
import com.weatherlab.board.entity.FieldFeedbackEntity;
import com.weatherlab.board.entity.ForecastRecordEntity;
import com.weatherlab.board.enums.FeedbackVerdict;
import com.weatherlab.board.extension.RoundLifecycleHook;
import com.weatherlab.board.repository.FieldFeedbackRepository;
import com.weatherlab.board.repository.ForecastRecordRepository;
import java.time.Instant;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class ForecastBoardService {

    private final ForecastRecordRepository forecastRepository;
    private final FieldFeedbackRepository feedbackRepository;
    private final RoundLifecycleHook roundLifecycleHook;

    public ForecastBoardService(
        ForecastRecordRepository forecastRepository,
        FieldFeedbackRepository feedbackRepository,
        @Autowired(required = false) RoundLifecycleHook roundLifecycleHook
    ) {
        this.forecastRepository = forecastRepository;
        this.feedbackRepository = feedbackRepository;
        // 2단계 빈이 없으면 1단계 No-op 훅 사용
        this.roundLifecycleHook = roundLifecycleHook != null
            ? roundLifecycleHook
            : new RoundLifecycleHook() {};
    }

    public List<ForecastResponse> getForecasts(String regionCode) {
        List<ForecastRecordEntity> records = (regionCode == null || regionCode.isBlank())
            ? forecastRepository.findAllByOrderByIssuedAtUtcDesc()
            : forecastRepository.findByRegionCodeOrderByIssuedAtUtcDesc(regionCode.trim());

        if (records.isEmpty()) {
            return List.of();
        }

        List<Long> ids = records.stream().map(ForecastRecordEntity::getId).toList();
        Map<Long, List<FieldFeedbackEntity>> grouped = feedbackRepository.findByForecastIdIn(ids)
            .stream()
            .collect(Collectors.groupingBy(FieldFeedbackEntity::getForecastId));

        return records.stream()
            .map(rec -> toForecastResponse(rec, grouped.getOrDefault(rec.getId(), Collections.emptyList())))
            .toList();
    }

    @Transactional
    public ForecastResponse createForecast(CreateForecastRequest req) {
        Instant issuedAtUtc = req.issuedAtUtc() != null ? req.issuedAtUtc() : Instant.now();
        String regionCode = req.regionCode().trim();

        if (forecastRepository.existsByRegionCodeAndIssuedAtUtc(regionCode, issuedAtUtc)) {
            return forecastRepository.findByRegionCodeOrderByIssuedAtUtcDesc(regionCode).stream()
                .filter(r -> issuedAtUtc.equals(r.getIssuedAtUtc()))
                .findFirst()
                .map(r -> toForecastResponse(r, feedbackRepository.findByForecastIdIn(List.of(r.getId()))))
                .orElseThrow(() -> new IllegalArgumentException("이미 등록된 예보입니다."));
        }

        ForecastRecordEntity entity = new ForecastRecordEntity();
        entity.setRegionCode(regionCode);
        entity.setRegionName(req.regionName().trim());
        entity.setGridNx(req.gridNx());
        entity.setGridNy(req.gridNy());
        entity.setForecastSummary(req.forecastSummary().trim());
        entity.setForecastDetail(req.forecastDetail());
        entity.setIssuedAtUtc(issuedAtUtc);
        entity.setTargetWindowStartUtc(req.targetWindowStartUtc());
        entity.setTargetWindowEndUtc(req.targetWindowEndUtc());

        ForecastRecordEntity saved = forecastRepository.save(entity);
        roundLifecycleHook.onForecastCreated(saved.getId(), Instant.now());

        return toForecastResponse(saved, List.of());
    }

    public List<FeedbackResponse> getFeedbacks(Long forecastId, String verdictParam) {
        ensureForecastExists(forecastId);

        List<FieldFeedbackEntity> list;
        if (verdictParam == null || verdictParam.isBlank() || "ALL".equalsIgnoreCase(verdictParam)) {
            list = feedbackRepository.findByForecastIdOrderByRecordedAtUtcDesc(forecastId);
        } else {
            FeedbackVerdict verdict = FeedbackVerdict.valueOf(verdictParam.trim().toUpperCase());
            list = feedbackRepository.findByForecastIdAndVerdictOrderByRecordedAtUtcDesc(forecastId, verdict);
        }

        return list.stream().map(this::toFeedbackResponse).toList();
    }

    @Transactional
    public FeedbackResponse addFeedback(Long forecastId, CreateFeedbackRequest req) {
        ensureForecastExists(forecastId);

        FieldFeedbackEntity entity = new FieldFeedbackEntity();
        entity.setForecastId(forecastId);
        entity.setAuthorName(req.authorName());
        entity.setSpotLabel(req.spotLabel());
        entity.setVerdict(req.verdict());
        entity.setPredictionPick(req.predictionPick());
        entity.setNote(req.note().trim());

        FieldFeedbackEntity saved = feedbackRepository.save(entity);
        roundLifecycleHook.onFeedbackRecorded(forecastId, saved.getId(), Instant.now());

        return toFeedbackResponse(saved);
    }

    private void ensureForecastExists(Long forecastId) {
        if (!forecastRepository.existsById(forecastId)) {
            throw new IllegalArgumentException("존재하지 않는 예보 기록입니다. id=" + forecastId);
        }
    }

    private ForecastResponse toForecastResponse(
        ForecastRecordEntity rec,
        List<FieldFeedbackEntity> feedbacks
    ) {
        long total = feedbacks.size();
        long matched = feedbacks.stream().filter(f -> f.getVerdict() == FeedbackVerdict.MATCHED).count();
        long mismatched = feedbacks.stream().filter(f -> f.getVerdict() == FeedbackVerdict.MISMATCHED).count();
        long partial = feedbacks.stream().filter(f -> f.getVerdict() == FeedbackVerdict.PARTIAL).count();

        int matchRatePct = total > 0 ? (int) Math.round((matched * 100.0) / total) : 0;
        int mismatchRatePct = total > 0 ? (int) Math.round((mismatched * 100.0) / total) : 0;

        FeedbackSummary summary = new FeedbackSummary(
            total, matched, mismatched, partial, matchRatePct, mismatchRatePct
        );

        return new ForecastResponse(
            rec.getId(),
            rec.getRegionCode(),
            rec.getRegionName(),
            rec.getForecastSummary(),
            rec.getForecastDetail(),
            rec.getIssuedAtUtc(),
            rec.getVerificationStatus(),
            summary
        );
    }

    private FeedbackResponse toFeedbackResponse(FieldFeedbackEntity fb) {
        return new FeedbackResponse(
            fb.getId(),
            fb.getForecastId(),
            fb.getAuthorName(),
            fb.getSpotLabel(),
            fb.getVerdict(),
            fb.getNote(),
            fb.getRecordedAtUtc()
        );
    }
}