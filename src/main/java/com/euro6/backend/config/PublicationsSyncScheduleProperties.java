package com.euro6.backend.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "publications.sync")
public class PublicationsSyncScheduleProperties {

    /**
     * Spring cron expression (6 fields: second minute hour day month weekday).
     */
    private String cron = "0 0 2 * * *";

    public String getCron() {
        return cron;
    }

    public void setCron(String cron) {
        this.cron = cron;
    }
}
