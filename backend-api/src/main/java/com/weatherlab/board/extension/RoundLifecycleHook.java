package com.weatherlab.board.extension;

import java.time.Instant;

/**
 * 1단계에서는 No-op으로 두고, 2단계(라운드 자동 생성/투표/상태 머신/정산 워커) 전환 시
 * 별도 구현체(@Primary 또는 빈 교체)를 연결하기 위한 확장 포인트입니다.
 */
public interface RoundLifecycleHook {

    default void onForecastCreated(Long forecastId, Instant nowUtc) {
        // 1단계: 동작 없음
    }

    default void onFeedbackRecorded(Long forecastId, Long feedbackId, Instant nowUtc) {
        // 1단계: 동작 없음
    }
}