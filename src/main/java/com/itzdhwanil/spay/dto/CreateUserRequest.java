package com.itzdhwanil.spay.dto;

import com.itzdhwanil.spay.enums.AccountType;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Request DTO for creating a new user")
public class CreateUserRequest {
    
    @NotBlank(message = "Name is required")
    @Schema(description = "User's full name", example = "John Doe")
    private String name;
    
    @NotBlank(message = "SpayId is required")
    @Pattern(regexp = "^[a-z0-9_.]{3,16}@spay.com$", message = "SpayId must be 3-16 characters and can only contain lowercase letters, numbers, dots, and underscores")
    @Schema(description = "Unique sPay ID for the user", example = "john.doe@spay.com")
    private String spayId;
    
    @NotBlank(message = "Email is required")
    @Email(message = "Email must be valid")
    @Schema(description = "User's email address", example = "john.doe@example.com")
    private String email;
    
    @NotBlank(message = "Phone number is required")
    @Pattern(regexp = "^[0-9]{10,15}$", message = "Phone number must be 10-15 digits")
    @Schema(description = "User's phone number", example = "9876543210")
    private String phoneNumber;
    
    @NotBlank(message = "Password is required")
    @Size(min = 8, message = "Password must be at least 8 characters")
    @Schema(description = "User's password", example = "securePassword123")
    private String password;
    
    @NotNull(message = "Account type is required")
    @Schema(description = "Type of user account", example = "PERSONAL")
    private AccountType accountType;
    
    @Schema(description = "URL to user's profile picture", example = "https://example.com/profile.jpg", nullable = true)
    private String profilePictureUrl;
}