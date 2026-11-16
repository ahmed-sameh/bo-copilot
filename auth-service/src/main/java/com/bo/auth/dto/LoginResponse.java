package com.bo.auth.dto;

public record LoginResponse (
        String accessToken,
        String tokenType,
        long expiresIn
){ }
