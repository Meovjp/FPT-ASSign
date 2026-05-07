package com.devteria.profile.dto.report;

import lombok.Getter;

@Getter
public enum UserProfileReportColumn {
    USER_ID("SHOW_USER_ID"),
    USER_EMAIL("SHOW_USER_EMAIL"),
    USER_ENABLED("SHOW_USER_ENABLED"),
    USER_ACCOUNT_NON_LOCKED("SHOW_USER_ACCOUNT_NON_LOCKED"),
    USER_CREDENTIALS_NON_EXPIRED("SHOW_USER_CREDENTIALS_NON_EXPIRED"),
    USER_EMAIL_VERIFIED("SHOW_USER_EMAIL_VERIFIED"),

    PROFILE_ID("SHOW_PROFILE_PROFILE_ID"),
    PROFILE_USER_ID("SHOW_PROFILE_USER_ID"),
    PROFILE_FIRST_NAME("SHOW_PROFILE_FIRST_NAME"),
    PROFILE_LAST_NAME("SHOW_PROFILE_LAST_NAME");

    private final String parameterName;

    UserProfileReportColumn(String parameterName) {
        this.parameterName = parameterName;
    }
}
