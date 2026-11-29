package com.bo.auth.service;

import com.bo.auth.dto.CreateUserRequest;
import com.bo.auth.dto.UpdateUserRequest;
import com.bo.auth.dto.UserResponse;
import com.bo.auth.entity.User;
import com.bo.auth.repository.UserRepository;
import com.bo.common.security.Role;

import lombok.RequiredArgsConstructor;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
@RequiredArgsConstructor
public class UserService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    // GET ALL USERS
    @Transactional(readOnly = true)
    public Page<UserResponse> getAllUsers(
            Role role,
            Boolean active,
            Pageable pageable
    ) {
        return userRepository
                .findAllByFilters(role, active, pageable)
                .map(this::toResponse);
    }

    // GET ACTIVE CHECKERS (service-to-service: request-service round robin)
    @Transactional(readOnly = true)
    public List<UserResponse> getAllCheckers() {
        return userRepository
                .findByRoleAndActiveTrueOrderByUsernameAsc(Role.CHECKER)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    // GET USER BY ID
    @Transactional(readOnly = true)
    public UserResponse getUserById(Long id) {

        User user = userRepository.findById(id)
                .orElseThrow(() ->
                        new ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                "User not found"
                        )
                );

        return toResponse(user);
    }

    // CREATE USER
    @Transactional
    public UserResponse createUser(CreateUserRequest request) {

        if (userRepository.existsByUsername(request.username())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Username already exists"
            );
        }

        User user = new User();

        user.setUsername(request.username());
        user.setFullName(request.fullName());
        user.setPasswordHash(
                passwordEncoder.encode(request.password())
        );
        user.setRole(request.role());
        user.setActive(true);

        User savedUser = userRepository.save(user);

        return toResponse(savedUser);
    }

    // CONVERT ENTITY TO DTO
    private UserResponse toResponse(User user) {

        return new UserResponse(
                user.getId(),
                user.getUsername(),
                user.getFullName(),
                user.getRole(),
                user.isActive(),
                user.getCreatedAt()
        );
    }

    @Transactional
    public UserResponse updateUser(Long id, UpdateUserRequest request) {

        User user = userRepository.findById(id)
                .orElseThrow(() ->
                        new ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                "User not found"
                        )
                );

        if (request.fullName() != null) {
            user.setFullName(request.fullName());
        }

        if (request.password() != null) {
            user.setPasswordHash(
                    passwordEncoder.encode(request.password())
            );
        }

        if (request.role() != null) {
            user.setRole(request.role());
        }

        if (request.active() != null) {
            user.setActive(request.active());
        }

        User updatedUser = userRepository.save(user);

        return toResponse(updatedUser);
    }

    @Transactional
    public void deleteUser(Long id) {

        User user = userRepository.findById(id)
                .orElseThrow(() ->
                        new ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                "User not found"
                        )
                );

        if (!user.isActive()) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "User is already deactivated"
            );
        }

        user.setActive(false);

        userRepository.save(user);
    }
}