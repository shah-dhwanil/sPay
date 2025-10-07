package com.itzdhwanil.spay.dto;

import com.itzdhwanil.spay.enums.PaymentMethodType;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AddMoneyRequest {
    
    @NotNull(message = "Amount is required")
    @DecimalMin(value = "100.0", message = "Minimum amount is 100")
    private BigDecimal amount;
    
    @NotNull(message = "Payment method is required")
    private PaymentMethodType paymentMethod;
    
    private String idempotencyKey;
}
