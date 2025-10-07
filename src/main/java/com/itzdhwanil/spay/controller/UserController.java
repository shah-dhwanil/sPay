package com.itzdhwanil.spay.controller;

import com.itzdhwanil.spay.dto.AuthResponse;
import com.itzdhwanil.spay.dto.LoginRequest;
import com.itzdhwanil.spay.dto.RegisterRequest;
import com.itzdhwanil.spay.dto.UserProfileResponse;
import com.itzdhwanil.spay.service.UserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/users")
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;

    @PostMapping("/register")
    public ResponseEntity<AuthResponse> register(@Valid @RequestBody RegisterRequest request) {
        AuthResponse response = userService.register(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @PostMapping("/login")
    public ResponseEntity<AuthResponse> login(@Valid @RequestBody LoginRequest request) {
        AuthResponse response = userService.login(request);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/profile")
    public ResponseEntity<UserProfileResponse> getProfile(Authentication authentication) {
        String email = authentication.getName();
        UserProfileResponse response = userService.getProfile(email);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/search")
    public ResponseEntity<UserProfileResponse> searchUser(
            @RequestParam String paypalId,
            Authentication authentication) {
        UserProfileResponse response = userService.getProfile(
                userService.findByIdentifier(paypalId).getEmail());
        return ResponseEntity.ok(response);
    }
}
