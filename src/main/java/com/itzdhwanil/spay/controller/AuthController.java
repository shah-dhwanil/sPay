package com.itzdhwanil.spay.controller;

import com.itzdhwanil.spay.dto.AuthenticationRequest;
import com.itzdhwanil.spay.dto.AuthenticationResponse;
import com.itzdhwanil.spay.dto.UserResponse;
import com.itzdhwanil.spay.entity.User;
import com.itzdhwanil.spay.security.JwtUtil;
import com.itzdhwanil.spay.service.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/auth")
@Tag(name = "Authentication", description = "API endpoints for user authentication")
public class AuthController {

    private final UserService userService;
    private final JwtUtil jwtUtil;
    private final UserDetailsService userDetailsService;
    
    @Value("${jwt.expiration}")
    private long jwtExpiration;

    @Autowired
    public AuthController(UserService userService, JwtUtil jwtUtil, UserDetailsService userDetailsService) {
        this.userService = userService;
        this.jwtUtil = jwtUtil;
        this.userDetailsService = userDetailsService;
    }

    @PostMapping("/login")
    @Operation(
        summary = "Authenticate user", 
        description = "Authenticates a user with their identifier (spayId, email, or phone) and password"
    )
    @ApiResponses(value = {
        @ApiResponse(
            responseCode = "200", 
            description = "Authentication successful",
            content = @Content(schema = @Schema(implementation = AuthenticationResponse.class))
        ),
        @ApiResponse(
            responseCode = "401", 
            description = "Authentication failed - bad credentials"
        )
    })
    public ResponseEntity<AuthenticationResponse> login(@Valid @RequestBody AuthenticationRequest request) {
        // Authenticate user (this will throw AuthenticationFailedException if credentials are bad)
        User authenticatedUser = userService.authenticateUser(request.getIdentifier(), request.getPassword());
        
        // Load UserDetails for JWT generation
        UserDetails userDetails = userDetailsService.loadUserByUsername(authenticatedUser.getSpayId());
        
        // Generate JWT token
        String token = jwtUtil.generateToken(userDetails);
        
        // Create response
        AuthenticationResponse response = AuthenticationResponse.builder()
                .token(token)
                .tokenType("Bearer")
                .expiresIn(jwtExpiration)
                .user(UserResponse.fromEntity(authenticatedUser))
                .build();
        
        return ResponseEntity.ok(response);
    }
}