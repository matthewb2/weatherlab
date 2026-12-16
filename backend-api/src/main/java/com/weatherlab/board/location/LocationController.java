package com.weatherlab.board.location;

import java.net.URI;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.client.RestClient;

@RestController
@RequestMapping("/api/location")
public class LocationController {

    private final RestClient restClient = RestClient.create();
    private final String kakaoApiKey;

    public LocationController(@Value("${KAKAO_API_KEY:}") String kakaoApiKey) {
        this.kakaoApiKey = kakaoApiKey;
    }

    public record LocationResult(String name, String address, String roadAddress, double x, double y) {}
    public record LocationSearchResponse(int ok, List<LocationResult> items) {}
    public record ReverseResponse(int ok, LocationResult item, String message) {}

    @GetMapping("/search")
    public LocationSearchResponse search(@RequestParam String query) {
        requireKey();
        String q = query == null ? "" : query.trim();
        if (q.isEmpty()) return new LocationSearchResponse(1, List.of());

        String encoded = URLEncoder.encode(q, StandardCharsets.UTF_8);
        String url = "https://dapi.kakao.com/v2/local/search/keyword.json?size=8&query=" + encoded;

        Map body = restClient.get()
            .uri(URI.create(url))
            .header("Authorization", "KakaoAK " + kakaoApiKey.trim())
            .retrieve()
            .body(Map.class);

        List<Map<String, Object>> docs = body == null ? List.of() : (List<Map<String, Object>>) body.getOrDefault("documents", List.of());
        List<LocationResult> items = docs.stream().map(doc -> new LocationResult(
            str(doc.get("place_name")),
            str(doc.get("address_name")),
            str(doc.get("road_address_name")),
            toDouble(doc.get("x")),
            toDouble(doc.get("y"))
        )).toList();

        return new LocationSearchResponse(1, items);
    }

    @GetMapping("/reverse")
    public ReverseResponse reverse(@RequestParam double x, @RequestParam double y) {
        requireKey();
        String url = "https://dapi.kakao.com/v2/local/geo/coord2address.json?x=" + x + "&y=" + y;

        Map body = restClient.get()
            .uri(URI.create(url))
            .header("Authorization", "KakaoAK " + kakaoApiKey.trim())
            .retrieve()
            .body(Map.class);

        List<Map<String, Object>> docs = body == null ? List.of() : (List<Map<String, Object>>) body.getOrDefault("documents", List.of());
        if (docs.isEmpty()) {
            return new ReverseResponse(0, null, "주소를 찾을 수 없습니다.");
        }
        Map<String, Object> doc = docs.get(0);
        Map<String, Object> address = (Map<String, Object>) doc.get("address");
        Map<String, Object> road = (Map<String, Object>) doc.get("road_address");

        String name = road != null && road.get("address_name") != null
            ? str(road.get("address_name"))
            : (address != null ? str(address.get("address_name")) : "선택한 위치");
        String addr = address != null ? str(address.get("address_name")) : name;
        String roadAddr = road != null ? str(road.get("address_name")) : "";

        return new ReverseResponse(1, new LocationResult(name, addr, roadAddr, x, y), null);
    }

    private void requireKey() {
        if (kakaoApiKey == null || kakaoApiKey.isBlank()) {
            throw new IllegalArgumentException("KAKAO_API_KEY가 설정되지 않았습니다.");
        }
    }

    private String str(Object v) {
        return v == null ? "" : String.valueOf(v);
    }

    private double toDouble(Object v) {
        try { return Double.parseDouble(String.valueOf(v)); } catch (Exception e) { return 0d; }
    }
}