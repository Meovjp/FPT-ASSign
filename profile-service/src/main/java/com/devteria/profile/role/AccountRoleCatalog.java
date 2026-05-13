package com.devteria.profile.role;

import java.util.Arrays;
import java.util.Set;
import java.util.stream.Collectors;

public enum AccountRoleCatalog {
    ROLE_ADMIN,
    ROLE_BORROWER;

    public static Set<String> names() {
        return Arrays.stream(values())
                .map(Enum::name)
                .collect(Collectors.toUnmodifiableSet());
    }

    public static boolean isAllowed(String roleName) {
        if (roleName == null) {
            return false;
        }
        return names().contains(roleName.trim().toUpperCase());
    }
}
