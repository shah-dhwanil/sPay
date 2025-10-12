package com.itzdhwanil.spay.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Request DTO for user authentication")
public class AuthenticationRequest {
    
    @NotBlank(message = "Identifier is required")
    @Schema(description = "User identifier (spayId, email, or phone number)", example = "john.doe")
    private String identifier;
    
    @NotBlank(message = "Password is required")
    @Schema(description = "User password", example = "securePassword123")
    private String password;
}