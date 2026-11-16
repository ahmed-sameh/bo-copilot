package com.bo.auth.service;

import com.bo.auth.dto.LoginRequest;
import com.bo.auth.dto.LoginResponse;
import com.bo.auth.dto.RegisterRequest;
import com.bo.auth.entity.User;
import com.bo.auth.repository.UserRepository;
import com.bo.common.security.jwt.JwtService;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.Locale;

@Service
@RequiredArgsConstructor
public class AuthService {

    /** BCrypt hash checked when the username doesn't exist, so that case takes as long as a wrong password. */
    private static final String DUMMY_HASH = "$2y$10$1IFZCwK9n4N4onNKx1ZYJ.HLz6T307RvXACMkHd0a3fs9OGgc9ue6";

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    @Transactional(readOnly = true)
    public LoginResponse login(LoginRequest request) {
        User user = userRepository.findByUsername(normalize(request.username())).orElse(null);
        String hash = user != null ? user.getPasswordHash() : DUMMY_HASH;

        if (!passwordEncoder.matches(request.password(), hash) || user == null || !user.isActive()) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid username or password");
        }

        String token = jwtService.generateToken(user.getUsername(), user.getId(), user.getRole());
        return new LoginResponse(token, "Bearer", jwtService.getExpirationSeconds());
    }

    @Transactional
    public void register(RegisterRequest request) {
        User user = new User();
        user.setUsername(normalize(request.username()));
        user.setFullName(request.fullName());
        user.setPasswordHash(passwordEncoder.encode(request.password()));
        user.setRole(request.role());

        try {
            userRepository.saveAndFlush(user);
        } catch (DataIntegrityViolationException e) {   // unique constraint on users.username
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Username already exists");
        }
    }

    /** Usernames are case-insensitive: stored and looked up trimmed and lowercased. */
    private static String normalize(String username) {
        return username.trim().toLowerCase(Locale.ROOT);
    }
}