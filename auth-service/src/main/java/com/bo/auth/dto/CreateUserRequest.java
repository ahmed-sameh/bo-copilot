package com.bo.auth.dto;

import com.bo.common.security.Role;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record CreateUserRequest(

        @NotBlank
        @Size(max = 100)
        String username,

        @NotBlank
        @Size(max = 255)
        String fullName,

        @NotBlank
        @Size(min = 8, max = 72)
        String password,

        @NotNull
        Role role

) {}