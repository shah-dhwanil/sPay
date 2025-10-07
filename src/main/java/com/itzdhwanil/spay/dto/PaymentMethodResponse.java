package com.itzdhwanil.spay.dto;

import com.itzdhwanil.spay.enums.PaymentMethodStatus;
import com.itzdhwanil.spay.enums.PaymentMethodType;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PaymentMethodResponse {
    private UUID id;
    private PaymentMethodType methodType;
    private Boolean isDefault;
    private PaymentMethodStatus status;
    private String cardLastFour;
    private String cardBrand;
    private String bankName;
    private String upiId;
    private LocalDateTime createdAt;
    private LocalDateTime verifiedAt;
}
