package com.weatherlab.board.config;

import com.weatherlab.board.entity.FieldFeedbackEntity;
import com.weatherlab.board.entity.ForecastRecordEntity;
import com.weatherlab.board.enums.FeedbackVerdict;
import com.weatherlab.board.repository.FieldFeedbackRepository;
import com.weatherlab.board.repository.ForecastRecordRepository;
import java.time.Instant;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class InitialDataSeeder {

    @Bean
    CommandLineRunner seedWeatherBoardData(
        ForecastRecordRepository forecastRepo,
        FieldFeedbackRepository feedbackRepo
    ) {
        return args -> {
            if (forecastRepo.count() > 0) {
                return;
            }

            ForecastRecordEntity sujeong = new ForecastRecordEntity();
            sujeong.setRegionCode("4113100000");
            sujeong.setRegionName("경기도 성남시 수정구");
            sujeong.setGridNx(62);
            sujeong.setGridNy(123);
            sujeong.setForecastSummary("오늘 오후 강수확률 70% · 비 예보");
            sujeong.setForecastDetail("오후 시간대 동네예보 기준 강수 가능성 안내");
            sujeong.setIssuedAtUtc(Instant.parse("2026-12-15T21:00:00Z"));
            ForecastRecordEntity savedSujeong = forecastRepo.save(sujeong);

            ForecastRecordEntity gangnam = new ForecastRecordEntity();
            gangnam.setRegionCode("1168000000");
            gangnam.setRegionName("서울특별시 강남구");
            gangnam.setGridNx(61);
            gangnam.setGridNy(126);
            gangnam.setForecastSummary("오늘 낮 기온 6°C · 어제보다 쌀쌀 예보");
            gangnam.setForecastDetail("북서풍 유입에 따른 체감온도 하락 예보");
            gangnam.setIssuedAtUtc(Instant.parse("2026-12-15T20:00:00Z"));
            forecastRepo.save(gangnam);

            FieldFeedbackEntity fb1 = new FieldFeedbackEntity();
            fb1.setForecastId(savedSujeong.getId());
            fb1.setAuthorName("현장 기록자");
            fb1.setSpotLabel("산성대로");
            fb1.setVerdict(FeedbackVerdict.MISMATCHED);
            fb1.setNote("하늘이 비교적 맑고 비 올 구름이 보이지 않습니다.");
            fb1.setRecordedAtUtc(Instant.parse("2026-12-16T01:15:00Z"));
            feedbackRepo.save(fb1);

            FieldFeedbackEntity fb2 = new FieldFeedbackEntity();
            fb2.setForecastId(savedSujeong.getId());
            fb2.setAuthorName("동네 주민");
            fb2.setSpotLabel("태평동");
            fb2.setVerdict(FeedbackVerdict.PARTIAL);
            fb2.setNote("바람이 불며 흐려지는 중이나 아직 강수는 없습니다.");
            fb2.setRecordedAtUtc(Instant.parse("2026-12-16T01:40:00Z"));
            feedbackRepo.save(fb2);
        };
    }
}