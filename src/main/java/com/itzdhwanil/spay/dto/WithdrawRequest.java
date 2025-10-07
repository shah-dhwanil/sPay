package com.itzdhwanil.spay.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class WithdrawRequest {
    
    @NotNull(message = "Amount is required")
    @DecimalMin(value = "500.0", message = "Minimum withdrawal amount is 500")
    private BigDecimal amount;
    
    @NotNull(message = "Payment method is required")
    private UUID paymentMethodId;
    
    private String idempotencyKey;
}
