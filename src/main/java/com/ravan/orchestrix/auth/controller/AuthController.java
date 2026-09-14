package com.ravan.orchestrix.auth.controller;

import com.ravan.orchestrix.auth.dto.AuthResponse;
import com.ravan.orchestrix.auth.dto.LoginRequest;
import com.ravan.orchestrix.auth.dto.RefreshRequest;
import com.ravan.orchestrix.auth.dto.RegisterRequest;
import com.ravan.orchestrix.auth.service.AuthService;
import com.ravan.orchestrix.common.security.CurrentPrincipal;
import com.ravan.orchestrix.identity.dto.UserResponse;
import com.ravan.orchestrix.identity.entity.User;
import com.ravan.orchestrix.identity.service.UserService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {

    private final AuthService authService;
    private final UserService userService;

    public AuthController(AuthService authService, UserService userService) {
        this.authService = authService;
        this.userService = userService;
    }

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    public UserResponse register(@Valid @RequestBody RegisterRequest request) {
        User user = authService.register(request.email(), request.password(), request.fullName());
        return new UserResponse(user.getId(), user.getEmail(), user.getFullName(), user.getStatus().name(), user.getCreatedAt());
    }

    @PostMapping("/login")
    public AuthResponse login(@Valid @RequestBody LoginRequest request) {
        return authService.login(request.email(), request.password(), request.tenantId());
    }

    @PostMapping("/refresh")
    public AuthResponse refresh(@Valid @RequestBody RefreshRequest request) {
        return authService.refresh(request.refreshToken());
    }

    @PostMapping("/logout")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void logout(@Valid @RequestBody RefreshRequest request) {
        authService.logout(request.refreshToken());
    }

    @GetMapping("/me")
    public UserResponse me() {
        User user = userService.getById(CurrentPrincipal.userId());
        return new UserResponse(user.getId(), user.getEmail(), user.getFullName(), user.getStatus().name(), user.getCreatedAt());
    }
}
