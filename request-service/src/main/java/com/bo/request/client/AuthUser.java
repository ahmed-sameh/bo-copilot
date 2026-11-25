package com.bo.request.client;

import com.bo.common.security.Role;

/** The fields request-service needs from auth-service's UserResponse (unknown fields are ignored). */
public record AuthUser(Long id, String username, Role role, boolean active) {
}
