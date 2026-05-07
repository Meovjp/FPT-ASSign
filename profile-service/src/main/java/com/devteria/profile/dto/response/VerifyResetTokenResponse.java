package com.devteria.profile.dto.response;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class VerifyResetTokenResponse {
    private boolean valid;
    private String message;
}
