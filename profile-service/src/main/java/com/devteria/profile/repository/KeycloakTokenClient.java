package com.devteria.profile.repository;

import java.time.Duration;

import jakarta.annotation.PostConstruct;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.HttpStatusCodeException;
import org.springframework.web.client.RestTemplate;

import com.devteria.profile.dto.response.KeycloakTokenResponse;

import lombok.extern.slf4j.Slf4j;

@Component
@Slf4j
public class KeycloakTokenClient {

    @Value("${idp.url}")
    private String idpUrl;

    @Value("${idp.realm}")
    private String realm;

    @Value("${idp.client-id}")
    private String clientId;

    @Value("${idp.client-secret}")
    private String clientSecret;

    private RestTemplate restTemplate;

    @PostConstruct
    void init() {
        if (isBlank(idpUrl) || isBlank(realm) || isBlank(clientId) || isBlank(clientSecret)) {
            throw new IllegalStateException("IDP configuration is required");
        }

        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout((int) Duration.ofSeconds(10).toMillis());
        factory.setReadTimeout((int) Duration.ofSeconds(30).toMillis());
        this.restTemplate = new RestTemplate(factory);
    }

    public KeycloakTokenResponse login(String username, String password) {
        String tokenUrl = idpUrl + "/realms/" + realm + "/protocol/openid-connect/token";

        MultiValueMap<String, String> form = new LinkedMultiValueMap<>();
        form.add("grant_type", "password");
        form.add("username", username);
        form.add("password", password);
        form.add("scope", "openid");

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_FORM_URLENCODED);
        headers.setBasicAuth(clientId, clientSecret);

        HttpEntity<MultiValueMap<String, String>> entity = new HttpEntity<>(form, headers);

        try {
            ResponseEntity<KeycloakTokenResponse> response =
                    restTemplate.exchange(tokenUrl, HttpMethod.POST, entity, KeycloakTokenResponse.class);

            if (!response.getStatusCode().is2xxSuccessful() || response.getBody() == null) {
                throw new RuntimeException("Login failed");
            }

            return response.getBody();

        } catch (HttpStatusCodeException e) {
            log.warn("Keycloak token error: status={}", e.getStatusCode());
            throw new RuntimeException("Login failed", e);
        } catch (Exception e) {
            log.warn("Keycloak token unavailable");
            throw new RuntimeException("Login failed", e);
        }
    }

    private boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}
