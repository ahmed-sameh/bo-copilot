package com.bo.common.security.jwt;

import com.bo.common.security.Role;

/**
 * The logged-in user, built from a valid JWT. It is the Spring Security principal, so a
 * controller can take it with {@code @AuthenticationPrincipal JwtUser user}.
 */
public record JwtUser(String username, Long userId, Role role) {
}
