package com.itzdhwanil.spay.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CreateMoneyRequestRequest {
    
    @NotBlank(message = "Recipient identifier is required")
    private String recipientIdentifier; // PayPal ID, email, or phone
    
    @NotNull(message = "Amount is required")
    @DecimalMin(value = "1.0", message = "Minimum amount is 1")
    private BigDecimal amount;
    
    private String description;
    
    private LocalDateTime dueDate;
}
