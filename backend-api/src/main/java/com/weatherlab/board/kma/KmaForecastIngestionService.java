package com.weatherlab.board.kma;

import com.weatherlab.board.dto.ForecastDtos.CreateForecastRequest;
import com.weatherlab.board.kma.KmaForecastProperties.TargetRegion;
import com.weatherlab.board.kma.KmaReleaseSlotResolver.ReleaseSlot;
import com.weatherlab.board.kma.KmaVilageForecastClient.ParsedForecast;
import com.weatherlab.board.repository.ForecastRecordRepository;
import com.weatherlab.board.service.ForecastBoardService;
import java.time.Instant;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

@Service
public class KmaForecastIngestionService {

    private static final Logger log = LoggerFactory.getLogger(KmaForecastIngestionService.class);

    public record ForecastPreview(
        String regionCode,
        String regionName,
        Integer gridNx,
        Integer gridNy,
        String forecastSummary,
        String forecastDetail,
        Instant issuedAtUtc,
        String baseDate,
        String baseTime,
        boolean alreadyExists
    ) {}

    public record HourlyForecast(
        String fcstDate,
        String fcstTime,
        String tmp,
        String sky,
        String pty,
        String pop,
        String wsd,
        String skyLabel,
        String ptyLabel
    ) {}

    public record HourlyForecastResponse(
        String regionCode,
        String regionName,
        Integer gridNx,
        Integer gridNy,
        String baseDate,
        String baseTime,
        Instant issuedAtUtc,
        List<HourlyForecast> items
    ) {}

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

    public java.util.List<HourlyForecastResponse> hourlyLatestForAllTargets(Instant nowUtc) {
        ReleaseSlot slot = slotResolver.resolveLatestSlot(nowUtc);
        java.util.List<HourlyForecastResponse> results = new java.util.ArrayList<>();
        for (TargetRegion target : props.getTargets()) {
            try {
                List<KmaVilageForecastClient.HourlyItem> hourly = client.fetchHourly(slot.baseDate(), slot.baseTime(), target.nx(), target.ny());
                List<HourlyForecast> items = hourly.stream().map(h -> new HourlyForecast(
                    h.fcstDate(), h.fcstTime(), h.tmp(), h.sky(), h.pty(), h.pop(), h.wsd(),
                    client.mapSky(h.sky()), client.mapPty(h.pty())
                )).toList();
                results.add(new HourlyForecastResponse(target.regionCode(), target.regionName(), target.nx(), target.ny(), slot.baseDate(), slot.baseTime(), slot.issuedAtUtc(), items));
            } catch (Exception ex) {
                log.warn("기상청 시간대별 예보 실패: region={}, reason={}", target.regionName(), ex.getMessage());
                results.add(new HourlyForecastResponse(target.regionCode(), target.regionName(), target.nx(), target.ny(), slot.baseDate(), slot.baseTime(), slot.issuedAtUtc(), List.of()));
            }
        }
        return results;
    }

    public java.util.List<ForecastPreview> previewLatestForAllTargets(Instant nowUtc) {
        ReleaseSlot slot = slotResolver.resolveLatestSlot(nowUtc);
        java.util.List<ForecastPreview> results = new java.util.ArrayList<>();

        for (TargetRegion target : props.getTargets()) {
            try {
                ParsedForecast parsed = client.fetchSummary(
                    slot.baseDate(),
                    slot.baseTime(),
                    target.nx(),
                    target.ny()
                );
                boolean exists = repository.existsByRegionCodeAndIssuedAtUtc(target.regionCode(), slot.issuedAtUtc());
                results.add(new ForecastPreview(
                    target.regionCode(),
                    target.regionName(),
                    target.nx(),
                    target.ny(),
                    parsed.summary(),
                    parsed.detail(),
                    slot.issuedAtUtc(),
                    slot.baseDate(),
                    slot.baseTime(),
                    exists
                ));
            } catch (Exception ex) {
                log.warn("기상청 예보 미리보기 실패: region={}, reason={}", target.regionName(), ex.getMessage());
                results.add(new ForecastPreview(
                    target.regionCode(),
                    target.regionName(),
                    target.nx(),
                    target.ny(),
                    "예보를 가져오지 못했습니다",
                    ex.getMessage(),
                    slot.issuedAtUtc(),
                    slot.baseDate(),
                    slot.baseTime(),
                    repository.existsByRegionCodeAndIssuedAtUtc(target.regionCode(), slot.issuedAtUtc())
                ));
            }
        }
        return results;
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