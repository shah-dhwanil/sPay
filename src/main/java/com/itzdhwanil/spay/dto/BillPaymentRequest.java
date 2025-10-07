package com.itzdhwanil.spay.dto;

import com.itzdhwanil.spay.enums.BillCategory;
import com.itzdhwanil.spay.enums.PaymentMethodType;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BillPaymentRequest {
    
    @NotBlank(message = "Biller name is required")
    private String billerName;
    
    @NotNull(message = "Biller category is required")
    private BillCategory billerCategory;
    
    @NotBlank(message = "Biller ID is required")
    private String billerId;
    
    @NotBlank(message = "Consumer number is required")
    private String consumerNumber;
    
    @NotNull(message = "Bill amount is required")
    @DecimalMin(value = "1.0", message = "Minimum amount is 1")
    private BigDecimal billAmount;
    
    private LocalDate dueDate;
    
    @NotNull(message = "Payment method is required")
    private PaymentMethodType paymentMethod;
    
    private String idempotencyKey;
}
