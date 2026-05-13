package com.devteria.profile.repository;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestClient;

import java.time.Instant;
import java.util.Arrays;
import java.util.List;

@Service
public class KeycloakAdminClient {

    private final RestClient restClient;
    private final String realm;
    private final String clientId;
    private final String clientSecret;

    private volatile CachedToken cachedAdminToken;

    public KeycloakAdminClient(
            RestClient.Builder restClientBuilder,
            @Value("${idp.url}") String keycloakUrl,
            @Value("${idp.realm}") String realm,
            @Value("${idp.client-id}") String clientId,
            @Value("${idp.client-secret}") String clientSecret
    ) {
        this.realm = realm;
        this.clientId = clientId;
        this.clientSecret = clientSecret;
        this.restClient = restClientBuilder.baseUrl(keycloakUrl).build();
    }

    public void logoutByUsername(String username) {
        String userId = resolveUserIdByUsername(username);
        if (userId == null) {
            return;
        }

        String adminToken = getAdminAccessToken();
        restClient.post()
                .uri("/admin/realms/{realm}/users/{userId}/logout", realm, userId)
                .header("Authorization", "Bearer " + adminToken)
                .retrieve()
                .toBodilessEntity();
    }

    public String resolveUserIdByUsername(String username) {
        List<KeycloakUserRepresentation> users = findUsersByUsername(username);
        if (users.isEmpty()) {
            return null;
        }

        return users.get(0).getId();
    }

    public List<KeycloakUserRepresentation> findUsersByUsername(String username) {
        String adminToken = getAdminAccessToken();
        KeycloakUserRepresentation[] result = restClient.get()
                .uri(uriBuilder -> uriBuilder
                        .path("/admin/realms/{realm}/users")
                        .queryParam("username", username)
                        .queryParam("exact", true)
                        .build(realm))
                .header("Authorization", "Bearer " + adminToken)
                .retrieve()
                .body(KeycloakUserRepresentation[].class);

        if (result == null) {
            return List.of();
        }
        return Arrays.asList(result);
    }

    private String getAdminAccessToken() {
        CachedToken snapshot = cachedAdminToken;
        long now = Instant.now().toEpochMilli();
        if (snapshot != null && snapshot.isValid(now)) {
            return snapshot.accessToken();
        }

        synchronized (this) {
            snapshot = cachedAdminToken;
            now = Instant.now().toEpochMilli();
            if (snapshot != null && snapshot.isValid(now)) {
                return snapshot.accessToken();
            }

            TokenResponse response = restClient.post()
                    .uri("/realms/{realm}/protocol/openid-connect/token", realm)
                    .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                    .body(buildTokenRequest())
                    .retrieve()
                    .body(TokenResponse.class);

            if (response == null || response.getAccessToken() == null || response.getAccessToken().isBlank()) {
                throw new IllegalStateException("Cannot obtain Keycloak admin token");
            }

            long expiresInSeconds = response.getExpiresIn() == null ? 60L : response.getExpiresIn();
            long expiresAt = now + Math.max(30L, expiresInSeconds - 30L) * 1000L;
            cachedAdminToken = new CachedToken(response.getAccessToken(), expiresAt);
            return response.getAccessToken();
        }
    }

    private MultiValueMap<String, String> buildTokenRequest() {
        MultiValueMap<String, String> form = new LinkedMultiValueMap<>();
        form.add("grant_type", "client_credentials");
        form.add("client_id", clientId);
        form.add("client_secret", clientSecret);
        return form;
    }

    private record CachedToken(String accessToken, long expiresAtMillis) {
        boolean isValid(long nowMillis) {
            return accessToken != null && !accessToken.isBlank() && nowMillis < expiresAtMillis;
        }
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class TokenResponse {
        private String access_token;
        private Long expires_in;

        public String getAccessToken() {
            return access_token;
        }

        public Long getExpiresIn() {
            return expires_in == null ? 60L : expires_in;
        }
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class KeycloakUserRepresentation {
        private String id;
        private String username;
        private String email;
        private Boolean enabled;
    }
}
