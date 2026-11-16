package com.bo.auth.dto;

import com.bo.common.security.Role;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record RegisterRequest(

        @NotBlank
        @Size(max = 100)        // users.username VARCHAR(100)
        String username,

        @NotBlank
        @Size(max = 255)        // users.full_name VARCHAR(255)
        String fullName,

        @NotNull
        Role role,

        @NotBlank
        @Size(min = 8, max = 72) // BCrypt only uses the first 72 bytes and rejects longer input
        String password

) {}
