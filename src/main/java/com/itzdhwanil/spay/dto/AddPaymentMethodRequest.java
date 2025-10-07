package com.itzdhwanil.spay.dto;

import com.itzdhwanil.spay.enums.PaymentMethodStatus;
import com.itzdhwanil.spay.enums.PaymentMethodType;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AddPaymentMethodRequest {
    
    @NotNull(message = "Method type is required")
    private PaymentMethodType methodType;
    
    private Boolean isDefault;
    
    // For card
    private String cardNumber;
    private String cardHolderName;
    private Integer cardExpiryMonth;
    private Integer cardExpiryYear;
    private String cvv;
    
    // For bank account
    private String bankName;
    private String accountNumber;
    private String ifscCode;
    
    // For UPI
    private String upiId;
}
