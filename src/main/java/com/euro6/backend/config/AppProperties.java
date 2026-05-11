package com.euro6.backend.config;

import java.util.ArrayList;
import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app")
public class AppProperties {

    private final Admin admin = new Admin();

    private final Cors cors = new Cors();

    public Admin getAdmin() {
        return admin;
    }

    public Cors getCors() {
        return cors;
    }

    public static class Admin {

        /**
         * Required on {@code POST /admin/sync/publications} as header {@code X-Admin-Token}.
         */
        private String syncToken = "";

        public String getSyncToken() {
            return syncToken;
        }

        public void setSyncToken(String syncToken) {
            this.syncToken = syncToken;
        }
    }

    public static class Cors {

        private List<String> allowedOrigins = new ArrayList<>(List.of("http://localhost:5173"));

        public List<String> getAllowedOrigins() {
            return allowedOrigins;
        }

        public void setAllowedOrigins(List<String> allowedOrigins) {
            this.allowedOrigins = allowedOrigins;
        }
    }
}
