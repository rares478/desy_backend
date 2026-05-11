package com.euro6.backend.config;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app.publications.expertise")
public class ExpertisePublicationProperties {

    private List<String> cps = new ArrayList<>();
    private List<String> dependability = new ArrayList<>();
    private List<String> intelligent = new ArrayList<>();

    public List<String> getCps() {
        return cps;
    }

    public void setCps(List<String> cps) {
        this.cps = cps == null ? new ArrayList<>() : new ArrayList<>(cps);
    }

    public List<String> getDependability() {
        return dependability;
    }

    public void setDependability(List<String> dependability) {
        this.dependability = dependability == null ? new ArrayList<>() : new ArrayList<>(dependability);
    }

    public List<String> getIntelligent() {
        return intelligent;
    }

    public void setIntelligent(List<String> intelligent) {
        this.intelligent = intelligent == null ? new ArrayList<>() : new ArrayList<>(intelligent);
    }

    /** Returns FoS tokens for the given pillar key (lowercase), or empty list if unknown. */
    public List<String> tokensForPillar(String pillar) {
        if (pillar == null || pillar.isBlank()) {
            return List.of();
        }
        return switch (pillar.strip().toLowerCase(Locale.ROOT)) {
            case "cps" -> List.copyOf(cps);
            case "dependability" -> List.copyOf(dependability);
            case "intelligent" -> List.copyOf(intelligent);
            default -> List.of();
        };
    }
}
