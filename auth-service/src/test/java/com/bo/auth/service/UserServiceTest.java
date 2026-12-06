package com.bo.auth.service;

import com.bo.auth.dto.CreateUserRequest;
import com.bo.auth.dto.UpdateUserRequest;
import com.bo.auth.dto.UserResponse;
import com.bo.auth.entity.User;
import com.bo.auth.repository.UserRepository;
import com.bo.common.security.Role;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/** User management: create, update, deactivate, list checkers. */
class UserServiceTest {

    private final UserRepository repository = mock(UserRepository.class);
    private final PasswordEncoder encoder = mock(PasswordEncoder.class);
    private final UserService service = new UserService(repository, encoder);

    private static User user(long id, String username, Role role, boolean active) {
        User u = new User();
        ReflectionTestUtils.setField(u, "id", id);
        u.setUsername(username);
        u.setFullName(username + " name");
        u.setPasswordHash("old-hash");
        u.setRole(role);
        u.setActive(active);
        return u;
    }

    private static ResponseStatusException statusError(Runnable call) {
        try {
            call.run();
        } catch (ResponseStatusException e) {
            return e;
        }
        throw new AssertionError("expected ResponseStatusException");
    }

    @Test
    void createUserHashesPasswordAndStartsActive() {
        when(repository.existsByUsername("maker2")).thenReturn(false);
        when(encoder.encode("password123")).thenReturn("hashed");
        when(repository.save(any(User.class))).thenAnswer(inv -> inv.getArgument(0));

        UserResponse response = service.createUser(
                new CreateUserRequest("maker2", "Maker Two", "password123", Role.MAKER));

        assertThat(response.username()).isEqualTo("maker2");
        assertThat(response.role()).isEqualTo(Role.MAKER);
        assertThat(response.active()).isTrue();
        verify(repository).save(argThat(u -> u.getPasswordHash().equals("hashed")));
    }

    @Test
    void createUserWithTakenUsernameIsConflict() {
        when(repository.existsByUsername("maker1")).thenReturn(true);

        ResponseStatusException e = statusError(() -> service.createUser(
                new CreateUserRequest("maker1", "Maker", "password123", Role.MAKER)));

        assertThat(e.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        verify(repository, never()).save(any());
        verifyNoInteractions(encoder);
    }

    @Test
    void getUserByIdReturnsUser() {
        when(repository.findById(5L)).thenReturn(Optional.of(user(5, "checker1", Role.CHECKER, true)));

        UserResponse response = service.getUserById(5L);

        assertThat(response.id()).isEqualTo(5L);
        assertThat(response.username()).isEqualTo("checker1");
    }

    @Test
    void unknownUserIsNotFound() {
        when(repository.findById(99L)).thenReturn(Optional.empty());

        assertThat(statusError(() -> service.getUserById(99L)).getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(statusError(() -> service.updateUser(99L, new UpdateUserRequest(null, null, null, null)))
                .getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(statusError(() -> service.deleteUser(99L)).getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
    }

    @Test
    void updateChangesOnlyTheFieldsThatAreSet() {
        User existing = user(3, "maker1", Role.MAKER, true);
        when(repository.findById(3L)).thenReturn(Optional.of(existing));
        when(repository.save(existing)).thenReturn(existing);

        UserResponse response = service.updateUser(3L, new UpdateUserRequest(null, null, Role.CHECKER, null));

        assertThat(response.role()).isEqualTo(Role.CHECKER);
        assertThat(existing.getFullName()).isEqualTo("maker1 name");
        assertThat(existing.getPasswordHash()).isEqualTo("old-hash");
        assertThat(existing.isActive()).isTrue();
        verifyNoInteractions(encoder);
    }

    @Test
    void updatePasswordStoresANewHash() {
        User existing = user(3, "maker1", Role.MAKER, true);
        when(repository.findById(3L)).thenReturn(Optional.of(existing));
        when(repository.save(existing)).thenReturn(existing);
        when(encoder.encode("newPassword1")).thenReturn("new-hash");

        service.updateUser(3L, new UpdateUserRequest("New Name", "newPassword1", null, false));

        assertThat(existing.getPasswordHash()).isEqualTo("new-hash");
        assertThat(existing.getFullName()).isEqualTo("New Name");
        assertThat(existing.isActive()).isFalse();
    }

    @Test
    void deleteDeactivatesInsteadOfRemoving() {
        User existing = user(4, "checker1", Role.CHECKER, true);
        when(repository.findById(4L)).thenReturn(Optional.of(existing));

        service.deleteUser(4L);

        assertThat(existing.isActive()).isFalse();
        verify(repository).save(existing);
        verify(repository, never()).delete(any());
    }

    @Test
    void deletingAnInactiveUserIsConflict() {
        when(repository.findById(4L)).thenReturn(Optional.of(user(4, "checker1", Role.CHECKER, false)));

        assertThat(statusError(() -> service.deleteUser(4L)).getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        verify(repository, never()).save(any());
    }

    @Test
    void getAllCheckersAsksForActiveCheckersOnly() {
        when(repository.findByRoleAndActiveTrueOrderByUsernameAsc(Role.CHECKER))
                .thenReturn(List.of(user(1, "amy", Role.CHECKER, true), user(2, "zed", Role.CHECKER, true)));

        assertThat(service.getAllCheckers()).extracting(UserResponse::username).containsExactly("amy", "zed");
    }
}
