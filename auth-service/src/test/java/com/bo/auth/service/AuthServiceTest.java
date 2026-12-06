package com.bo.auth.service;

import com.bo.auth.dto.LoginRequest;
import com.bo.auth.dto.LoginResponse;
import com.bo.auth.dto.RegisterRequest;
import com.bo.auth.entity.User;
import com.bo.auth.repository.UserRepository;
import com.bo.common.security.Role;
import com.bo.common.security.jwt.JwtProperties;
import com.bo.common.security.jwt.JwtService;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.web.server.ResponseStatusException;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/** Login and register, with a real BCrypt encoder and JwtService and a mocked user table. */
class AuthServiceTest {

    private final UserRepository users = mock(UserRepository.class);
    private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder(4);   // low cost = fast tests
    private final JwtService jwtService = new JwtService(new JwtProperties());
    private final AuthService service = new AuthService(users, encoder, jwtService);

    private User user(String username, String password, boolean active) {
        User u = new User();
        u.setUsername(username);
        u.setPasswordHash(encoder.encode(password));
        u.setFullName("Test User");
        u.setRole(Role.MAKER);
        u.setActive(active);
        return u;
    }

    @Test
    void correctPasswordGivesAValidToken() {
        when(users.findByUsername("maker1")).thenReturn(Optional.of(user("maker1", "Secret@123", true)));

        LoginResponse response = service.login(new LoginRequest("  Maker1 ", "Secret@123"));

        assertThat(response.tokenType()).isEqualTo("Bearer");
        assertThat(jwtService.parseUser(response.accessToken()).username()).isEqualTo("maker1");
        assertThat(jwtService.parseUser(response.accessToken()).role()).isEqualTo(Role.MAKER);
    }

    @Test
    void wrongPasswordIsUnauthorized() {
        when(users.findByUsername("maker1")).thenReturn(Optional.of(user("maker1", "Secret@123", true)));
        assertUnauthorized(new LoginRequest("maker1", "wrong-password"));
    }

    @Test
    void unknownUserIsUnauthorized() {
        when(users.findByUsername(any())).thenReturn(Optional.empty());
        assertUnauthorized(new LoginRequest("nobody", "Secret@123"));
    }

    @Test
    void inactiveUserCannotLogIn() {
        when(users.findByUsername("maker1")).thenReturn(Optional.of(user("maker1", "Secret@123", false)));
        assertUnauthorized(new LoginRequest("maker1", "Secret@123"));
    }

    @Test
    void registerStoresBcryptHashAndLowercaseUsername() {
        service.register(new RegisterRequest("New.User ", "New User", Role.CHECKER, "Secret@123"));

        ArgumentCaptor<User> saved = ArgumentCaptor.forClass(User.class);
        verify(users).saveAndFlush(saved.capture());
        assertThat(saved.getValue().getUsername()).isEqualTo("new.user");
        assertThat(saved.getValue().getPasswordHash()).startsWith("$2").doesNotContain("Secret@123");
        assertThat(encoder.matches("Secret@123", saved.getValue().getPasswordHash())).isTrue();
    }

    @Test
    void duplicateUsernameIsConflict() {
        when(users.saveAndFlush(any())).thenThrow(new DataIntegrityViolationException("unique"));
        assertThatThrownBy(() -> service.register(new RegisterRequest("maker1", "X", Role.MAKER, "Secret@123")))
                .isInstanceOfSatisfying(ResponseStatusException.class,
                        e -> assertThat(e.getStatusCode()).isEqualTo(HttpStatus.CONFLICT));
    }

    private void assertUnauthorized(LoginRequest request) {
        assertThatThrownBy(() -> service.login(request))
                .isInstanceOfSatisfying(ResponseStatusException.class,
                        e -> assertThat(e.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED));
    }
}
