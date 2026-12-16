package com.weatherlab.board.kma;

import java.time.Instant;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@EnableScheduling
public class KmaForecastScheduler {

    private final KmaForecastIngestionService ingestionService;

    public KmaForecastScheduler(KmaForecastIngestionService ingestionService) {
        this.ingestionService = ingestionService;
    }

    @EventListener(ApplicationReadyEvent.class)
    public void onStartup() {
        ingestionService.ingestLatestForAllTargets(Instant.now());
    }

    @Scheduled(cron = "${weatherlab.kma.cron:0 15 * * * *}", zone = "Asia/Seoul")
    public void runScheduledIngestion() {
        ingestionService.ingestLatestForAllTargets(Instant.now());
    }
}