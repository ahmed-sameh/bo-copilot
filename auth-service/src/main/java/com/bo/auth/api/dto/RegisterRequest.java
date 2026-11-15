package com.bo.auth.api.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record RegisterRequest(

        @NotBlank
        String username,

        @NotBlank
        String fullName,

        @NotBlank
        @Size(min = 8)
        String password

) {}