package com.itzdhwanil.spay.dto;

import java.time.LocalDateTime;
import java.util.UUID;

import com.itzdhwanil.spay.entity.User;
import com.itzdhwanil.spay.enums.AccountType;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Response DTO containing user information")
public class UserResponse {
    
    @Schema(description = "Unique identifier for the user", example = "123e4567-e89b-12d3-a456-426614174000")
    private UUID id;
    
    @Schema(description = "User's full name", example = "John Doe")
    private String name;
    
    @Schema(description = "User's unique sPay ID", example = "john.doe")
    private String spayId;
    
    @Schema(description = "User's email address", example = "john.doe@example.com")
    private String email;
    
    @Schema(description = "User's phone number", example = "9876543210")
    private String phoneNumber;
    
    @Schema(description = "Type of user account", example = "PERSONAL")
    private AccountType accountType;
    
    @Schema(description = "URL to user's profile picture", example = "https://example.com/profile.jpg", nullable = true)
    private String profilePictureUrl;
    
    @Schema(description = "Timestamp when user was created", example = "2025-10-12T10:15:30")
    private LocalDateTime createdAt;
    
    @Schema(description = "Timestamp when user was last updated", example = "2025-10-12T14:30:45")
    private LocalDateTime updatedAt;
    
    @Schema(description = "Timestamp when user last logged in", example = "2025-10-12T14:25:30", nullable = true)
    private LocalDateTime lastLoginAt;
    
    public static UserResponse fromEntity(User user) {
        return UserResponse.builder()
                .id(user.getId())
                .name(user.getName())
                .spayId(user.getSpayId())
                .email(user.getEmail())
                .phoneNumber(user.getPhoneNumber())
                .accountType(user.getAccountType())
                .profilePictureUrl(user.getProfilePictureUrl())
                .createdAt(user.getCreatedAt())
                .updatedAt(user.getUpdatedAt())
                .lastLoginAt(user.getLastLoginAt())
                .build();
    }
}