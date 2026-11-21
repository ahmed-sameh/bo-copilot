package com.bo.auth.dto;

import com.bo.common.security.Role;

import java.time.Instant;

public record UserResponse (
        Long id,
        String username,
        String fullName,
        Role role,
        boolean active,
        Instant createdAt
) { }
