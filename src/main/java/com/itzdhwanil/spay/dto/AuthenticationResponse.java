package com.itzdhwanil.spay.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Response DTO for successful authentication")
public class AuthenticationResponse {
    
    @Schema(description = "JWT authentication token", 
            example = "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9...")
    private String token;
    
    @Schema(description = "Token type", example = "Bearer")
    private String tokenType;
    
    @Schema(description = "Token expiry time in milliseconds", example = "3600000")
    private long expiresIn;
    
    @Schema(description = "Basic user information")
    private UserResponse user;
}