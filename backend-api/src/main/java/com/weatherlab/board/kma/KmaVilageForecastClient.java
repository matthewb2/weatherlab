package com.weatherlab.board.kma;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.net.URI;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

@Component
public class KmaVilageForecastClient {

    private final RestClient restClient;
    private final KmaForecastProperties props;

    public KmaVilageForecastClient(KmaForecastProperties props) {
        this.props = props;
        this.restClient = RestClient.create();
    }

    public record ParsedForecast(
        String summary,
        String detail
    ) {}

    public record HourlyItem(
        String fcstDate,
        String fcstTime,
        String tmp,
        String sky,
        String pty,
        String pop,
        String wsd
    ) {}

    public List<HourlyItem> fetchHourly(String baseDate, String baseTime, int nx, int ny) {
        if (props.getServiceKey() == null || props.getServiceKey().isBlank()) {
            throw new IllegalStateException("KMA_SERVICE_KEY 환경변수가 설정되지 않았습니다.");
        }

        String baseUrl = props.getBaseUrl() == null ? "" : props.getBaseUrl().trim();
        String keyParam = baseUrl.contains("apihub.kma.go.kr") ? "authKey" : "serviceKey";

        String uriStr = String.format(
            "%s?%s=%s&numOfRows=1000&pageNo=1&dataType=JSON&base_date=%s&base_time=%s&nx=%d&ny=%d",
            baseUrl,
            keyParam,
            props.getServiceKey().trim(),
            baseDate,
            baseTime,
            nx,
            ny
        );

        KmaApiResponse body = restClient.get()
            .uri(URI.create(uriStr))
            .retrieve()
            .body(KmaApiResponse.class);

        if (body == null || body.response() == null || body.response().header() == null) {
            throw new IllegalStateException("기상청 API 응답 구조가 올바르지 않습니다.");
        }
        String resultCode = body.response().header().resultCode();
        if (!"00".equals(resultCode)) {
            throw new IllegalStateException("기상청 API 오류 code=" + resultCode + ", msg=" + body.response().header().resultMsg());
        }

        List<FcstItem> items = (body.response().body() != null && body.response().body().items() != null)
            ? body.response().body().items().item()
            : List.of();

        Map<String, Map<String, String>> bySlot = new java.util.LinkedHashMap<>();
        for (FcstItem item : items) {
            String slot = item.fcstDate() + item.fcstTime();
            bySlot.computeIfAbsent(slot, k -> new java.util.HashMap<>()).put(item.category(), item.fcstValue());
        }

        return bySlot.entrySet().stream()
            .sorted(Map.Entry.comparingByKey())
            .map(e -> {
                String key = e.getKey();
                Map<String, String> m = e.getValue();
                String fcstDate = key.substring(0, 8);
                String fcstTime = key.substring(8);
                return new HourlyItem(
                    fcstDate, fcstTime,
                    m.getOrDefault("TMP", m.getOrDefault("T1H", "-")),
                    m.getOrDefault("SKY", ""),
                    m.getOrDefault("PTY", "0"),
                    m.getOrDefault("POP", "0"),
                    m.getOrDefault("WSD", "")
                );
            })
            .toList();
    }

    public ParsedForecast fetchSummary(String baseDate, String baseTime, int nx, int ny) {
        if (props.getServiceKey() == null || props.getServiceKey().isBlank()) {
            throw new IllegalStateException("KMA_SERVICE_KEY 환경변수가 설정되지 않았습니다.");
        }

        String baseUrl = props.getBaseUrl() == null ? "" : props.getBaseUrl().trim();
        String keyParam = baseUrl.contains("apihub.kma.go.kr") ? "authKey" : "serviceKey";

        String uriStr = String.format(
            "%s?%s=%s&numOfRows=120&pageNo=1&dataType=JSON&base_date=%s&base_time=%s&nx=%d&ny=%d",
            baseUrl,
            keyParam,
            props.getServiceKey().trim(),
            baseDate,
            baseTime,
            nx,
            ny
        );

        KmaApiResponse body = restClient.get()
            .uri(URI.create(uriStr))
            .retrieve()
            .body(KmaApiResponse.class);

        if (body == null || body.response() == null || body.response().header() == null) {
            throw new IllegalStateException("기상청 API 응답 구조가 올바르지 않습니다.");
        }

        String resultCode = body.response().header().resultCode();
        if (!"00".equals(resultCode)) {
            throw new IllegalStateException(
                "기상청 API 오류 code=" + resultCode + ", msg=" + body.response().header().resultMsg()
            );
        }

        List<FcstItem> items = (body.response().body() != null && body.response().body().items() != null)
            ? body.response().body().items().item()
            : List.of();

        if (items.isEmpty()) {
            throw new IllegalStateException("기상청 예보 항목이 비어 있습니다. slot=" + baseDate + " " + baseTime);
        }

        // 가장 이른 예보 시각(fcstDate + fcstTime) 기준 항목 추출
        String targetSlot = items.stream()
            .map(i -> i.fcstDate() + i.fcstTime())
            .min(Comparator.naturalOrder())
            .orElse("");

        Map<String, String> byCategory = items.stream()
            .filter(i -> (i.fcstDate() + i.fcstTime()).equals(targetSlot))
            .collect(Collectors.toMap(FcstItem::category, FcstItem::fcstValue, (a, b) -> a));

        String tmp = byCategory.getOrDefault("TMP", "-");
        String pop = byCategory.getOrDefault("POP", "-");
        String skyText = mapSky(byCategory.get("SKY"));
        String ptyText = mapPty(byCategory.get("PTY"));

        String weatherLabel = !"강수 없음".equals(ptyText) ? ptyText : skyText;
        String summary = String.format(
            "%s · 기온 %s°C · 강수확률 %s%%",
            weatherLabel, tmp, pop
        );
        String detail = String.format(
            "기상청 단기예보 (%s %s KST 발표, 격자 %d,%d 기준) — 하늘:%s, 강수형태:%s, 기온:%s°C, 강수확률:%s%%",
            baseDate, baseTime, nx, ny, skyText, ptyText, tmp, pop
        );

        return new ParsedForecast(summary, detail);
    }

    public String mapSky(String code) {
        if ("1".equals(code)) return "맑음";
        if ("3".equals(code)) return "구름많음";
        if ("4".equals(code)) return "흐림";
        return "하늘정보없음";
    }

    public String mapPty(String code) {
        if (code == null || "0".equals(code)) return "강수 없음";
        return switch (code) {
            case "1" -> "비 예보";
            case "2" -> "비/눈 예보";
            case "3" -> "눈 예보";
            case "4" -> "소나기 예보";
            default -> "강수 예보";
        };
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    private record KmaApiResponse(ResponseWrapper response) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    private record ResponseWrapper(Header header, Body body) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    private record Header(String resultCode, String resultMsg) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    private record Body(Items items) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    private record Items(List<FcstItem> item) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    private record FcstItem(
        String fcstDate,
        String fcstTime,
        String category,
        String fcstValue
    ) {}
}