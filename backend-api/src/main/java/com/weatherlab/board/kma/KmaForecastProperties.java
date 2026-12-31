package com.weatherlab.board.kma;

import java.util.ArrayList;
import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Component
@ConfigurationProperties(prefix = "weatherlab.kma")
public class KmaForecastProperties {

    private String baseUrl = "https://apihub.kma.go.kr/api/typ02/openApi/VilageFcstInfoService_2.0/getVilageFcst";
    private String serviceKey = "";
    private boolean enabled = true;
    private String cron = "0 15 * * * *";
    private List<TargetRegion> targets = new ArrayList<>();

    public record TargetRegion(
        String regionCode,
        String regionName,
        int nx,
        int ny
    ) {}

    public String getBaseUrl() { return baseUrl; }
    public void setBaseUrl(String baseUrl) { this.baseUrl = baseUrl; }
    public String getServiceKey() { return serviceKey; }
    public void setServiceKey(String serviceKey) { this.serviceKey = serviceKey; }
    public boolean isEnabled() { return enabled; }
    public void setEnabled(boolean enabled) { this.enabled = enabled; }
    public String getCron() { return cron; }
    public void setCron(String cron) { this.cron = cron; }
    public List<TargetRegion> getTargets() { return targets; }
    public void setTargets(List<TargetRegion> targets) { this.targets = targets; }
}