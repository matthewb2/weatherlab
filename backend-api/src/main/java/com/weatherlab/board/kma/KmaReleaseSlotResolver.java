package com.weatherlab.board.kma;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import org.springframework.stereotype.Component;

@Component
public class KmaReleaseSlotResolver {

    public static final ZoneId KST = ZoneId.of("Asia/Seoul");
    private static final int[] BASE_HOURS = {2, 5, 8, 11, 14, 17, 20, 23};
    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("yyyyMMdd");

    public record ReleaseSlot(
        String baseDate,       // yyyyMMdd (KST)
        String baseTime,       // HHmm (KST, 예: "0200")
        Instant issuedAtUtc    // 발표 시각의 UTC Instant
    ) {}

    public ReleaseSlot resolveLatestSlot(Instant nowUtc) {
        LocalDateTime nowKst = LocalDateTime.ofInstant(nowUtc, KST);
        LocalDate date = nowKst.toLocalDate();
        int hour = nowKst.getHour();

        int matchedHour = -1;
        for (int h : BASE_HOURS) {
            if (h <= hour) {
                matchedHour = h;
            }
        }

        if (matchedHour < 0) {
            // 00:00 ~ 01:59 KST 구간은 전일 23시 발표분 사용
            date = date.minusDays(1);
            matchedHour = 23;
        }

        LocalDateTime slotKst = LocalDateTime.of(date, LocalTime.of(matchedHour, 0));
        Instant issuedAtUtc = slotKst.atZone(KST).toInstant();
        String baseTime = String.format("%02d00", matchedHour);

        return new ReleaseSlot(date.format(DATE_FMT), baseTime, issuedAtUtc);
    }
}