package com.bo.auth.dto;

import com.bo.common.security.Role;
import jakarta.validation.constraints.Size;

public record UpdateUserRequest(

        @Size(min = 1, max = 255)
        String fullName,

        @Size(min = 8, max = 72)
        String password,

        Role role,

        Boolean active

) {}