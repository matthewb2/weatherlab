package com.weatherlab.board.kma;

import com.weatherlab.board.dto.ForecastDtos.CreateForecastRequest;
import com.weatherlab.board.kma.KmaForecastProperties.TargetRegion;
import com.weatherlab.board.kma.KmaReleaseSlotResolver.ReleaseSlot;
import com.weatherlab.board.kma.KmaVilageForecastClient.ParsedForecast;
import com.weatherlab.board.repository.ForecastRecordRepository;
import com.weatherlab.board.service.ForecastBoardService;
import java.time.Instant;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

@Service
public class KmaForecastIngestionService {

    private static final Logger log = LoggerFactory.getLogger(KmaForecastIngestionService.class);

    private final KmaForecastProperties props;
    private final KmaReleaseSlotResolver slotResolver;
    private final KmaVilageForecastClient client;
    private final ForecastRecordRepository repository;
    private final ForecastBoardService boardService;

    public KmaForecastIngestionService(
        KmaForecastProperties props,
        KmaReleaseSlotResolver slotResolver,
        KmaVilageForecastClient client,
        ForecastRecordRepository repository,
        ForecastBoardService boardService
    ) {
        this.props = props;
        this.slotResolver = slotResolver;
        this.client = client;
        this.repository = repository;
        this.boardService = boardService;
    }

    public void ingestLatestForAllTargets(Instant nowUtc) {
        if (!props.isEnabled()) {
            return;
        }

        ReleaseSlot slot = slotResolver.resolveLatestSlot(nowUtc);

        for (TargetRegion target : props.getTargets()) {
            if (repository.existsByRegionCodeAndIssuedAtUtc(target.regionCode(), slot.issuedAtUtc())) {
                log.debug(
                    "이미 적재된 예보 스레드 스킵: region={}, issuedAtUtc={}",
                    target.regionCode(),
                    slot.issuedAtUtc()
                );
                continue;
            }

            try {
                ParsedForecast parsed = client.fetchSummary(
                    slot.baseDate(),
                    slot.baseTime(),
                    target.nx(),
                    target.ny()
                );

                boardService.createForecast(new CreateForecastRequest(
                    target.regionCode(),
                    target.regionName(),
                    target.nx(),
                    target.ny(),
                    parsed.summary(),
                    parsed.detail(),
                    slot.issuedAtUtc(),
                    null,
                    null
                ));

                log.info(
                    "기상청 예보 스레드 자동 적재 완료: region={}, slot={} {}, summary={}",
                    target.regionName(),
                    slot.baseDate(),
                    slot.baseTime(),
                    parsed.summary()
                );
            } catch (Exception ex) {
                log.warn(
                    "기상청 예보 수집 실패: region={}, slot={} {}, reason={}",
                    target.regionName(),
                    slot.baseDate(),
                    slot.baseTime(),
                    ex.getMessage()
                );
            }
        }
    }
}