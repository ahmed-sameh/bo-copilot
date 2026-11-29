package com.bo.auth.controller;

import com.bo.auth.dto.CreateUserRequest;
import com.bo.auth.dto.UpdateUserRequest;
import com.bo.auth.dto.UserResponse;
import com.bo.auth.service.UserService;
import com.bo.common.security.Role;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;

import java.util.List;

@RestController
@RequestMapping("/api/users")
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;

    @GetMapping
    public ResponseEntity<Page<UserResponse>> getAllUsers(
            @RequestParam(required = false) Role role,
            @RequestParam(required = false) Boolean active,
            @PageableDefault(page = 0, size = 10)
            Pageable pageable
    ) {
        return ResponseEntity.ok(
                userService.getAllUsers(role, active, pageable)
        );
    }

    /** Active checkers. Only for service tokens with the users:read scope (see AuthSecurityConfig). */
    @GetMapping("/checkers")
    public ResponseEntity<List<UserResponse>> getAllCheckers() {
        return ResponseEntity.ok(
                userService.getAllCheckers()
        );
    }

    @GetMapping("/{id}")
    public ResponseEntity<UserResponse> getUserById(@PathVariable Long id) {

        UserResponse user = userService.getUserById(id);

        return ResponseEntity.ok(user);
    }

    @PostMapping
    public ResponseEntity<UserResponse> createUser(@Valid @RequestBody CreateUserRequest request){
        UserResponse createdUser = userService.createUser(request);

        return  ResponseEntity.status(HttpStatus.CREATED).body(createdUser);
    }

    @PatchMapping("/{id}")
    public ResponseEntity<UserResponse> updateUser(
            @PathVariable Long id,
            @Valid @RequestBody UpdateUserRequest request
    ) {
        UserResponse updatedUser =
                userService.updateUser(id, request);

        return ResponseEntity.ok(updatedUser);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteUser(
            @PathVariable Long id
    ) {
        userService.deleteUser(id);

        return ResponseEntity.noContent().build();
    }
}