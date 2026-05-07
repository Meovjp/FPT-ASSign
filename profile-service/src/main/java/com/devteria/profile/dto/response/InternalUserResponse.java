package com.devteria.profile.dto.response;

import lombok.*;

import java.util.Set;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class InternalUserResponse {
    private String id;
    private String username;
    private String email;
    private boolean enabled;
    private boolean emailVerified;
    private boolean accountNonLocked;
    private boolean credentialsNonExpired;
    private Set<String> roles; // ADMIN, BORROWER

}
