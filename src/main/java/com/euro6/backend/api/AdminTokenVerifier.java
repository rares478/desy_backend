package com.euro6.backend.api;

import com.euro6.backend.config.AppProperties;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;

@Component
public class AdminTokenVerifier {

    private final AppProperties appProperties;

    public AdminTokenVerifier(AppProperties appProperties) {
        this.appProperties = appProperties;
    }

    /**
     * @return null if authorized, otherwise an error response to return from the controller.
     */
    public ResponseEntity<Void> validate(String token) {
        String expected = appProperties.getAdmin().getSyncToken();
        if (expected == null || expected.isBlank()) {
            return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).build();
        }
        if (token == null || !expected.equals(token)) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
        return null;
    }
}
