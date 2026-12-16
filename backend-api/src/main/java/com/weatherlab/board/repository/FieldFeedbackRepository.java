package com.weatherlab.board.repository;

import com.weatherlab.board.entity.FieldFeedbackEntity;
import com.weatherlab.board.enums.FeedbackVerdict;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface FieldFeedbackRepository extends JpaRepository<FieldFeedbackEntity, Long> {
    List<FieldFeedbackEntity> findByForecastIdOrderByRecordedAtUtcDesc(Long forecastId);
    List<FieldFeedbackEntity> findByForecastIdAndVerdictOrderByRecordedAtUtcDesc(
        Long forecastId,
        FeedbackVerdict verdict
    );
    List<FieldFeedbackEntity> findByForecastIdIn(List<Long> forecastIds);
}