package com.devteria.profile.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.Set;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AdminAccountDetailResponse {
    private String id;
    private String username;
    private String email;
    private boolean enabled;
    private boolean emailVerified;
    private boolean accountNonLocked;
    private boolean credentialsNonExpired;
    private Set<String> roles;
}
