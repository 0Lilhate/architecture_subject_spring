package com.securemail.common.security;

import jakarta.servlet.http.HttpServletRequest;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

public final class SecurityContextHelper {

    private SecurityContextHelper() {}

    public static UUID getUserId(HttpServletRequest request) {
        String header = request.getHeader(SecurityHeaders.USER_ID_HEADER);
        if (header == null || header.isBlank()) {
            throw new IllegalStateException("Missing " + SecurityHeaders.USER_ID_HEADER + " header");
        }
        return UUID.fromString(header);
    }

    public static List<String> getUserRoles(HttpServletRequest request) {
        String header = request.getHeader(SecurityHeaders.USER_ROLES_HEADER);
        if (header == null || header.isBlank()) {
            return Collections.emptyList();
        }
        return Arrays.asList(header.split(","));
    }
}
