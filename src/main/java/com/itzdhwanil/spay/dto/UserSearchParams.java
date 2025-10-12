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
@Schema(description = "Parameters for user search")
public class UserSearchParams {
    
    @Schema(description = "Search by sPay ID", example = "john.doe", nullable = true)
    private String spayId;
    
    @Schema(description = "Search by email address", example = "john.doe@example.com", nullable = true)
    private String email;
    
    @Schema(description = "Search by phone number", example = "9876543210", nullable = true)
    private String phoneNumber;
}