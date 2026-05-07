package com.devteria.profile.repository;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.util.MultiValueMap;
import org.springframework.web.bind.annotation.*;

import com.devteria.profile.configuration.FeignFormConfig;
import com.devteria.profile.dto.identity.TokenExchangeResponse;
import com.devteria.profile.dto.identity.UserCreationParam;

@FeignClient(name = "identity-client", url = "${idp.url}", configuration = FeignFormConfig.class)
public interface IdentityClient {
    @PostMapping(
            value = "/realms/{realm}/protocol/openid-connect/token",
            consumes = MediaType.APPLICATION_FORM_URLENCODED_VALUE)
    TokenExchangeResponse exchangeToken(
            @PathVariable("realm") String realm, @RequestBody MultiValueMap<String, String> formData);

    @PostMapping(value = "/admin/realms/{realm}/users", consumes = MediaType.APPLICATION_JSON_VALUE)
    ResponseEntity<?> createUser(
            @PathVariable("realm") String realm,
            @RequestHeader("authorization") String token,
            @RequestBody UserCreationParam param);
}
