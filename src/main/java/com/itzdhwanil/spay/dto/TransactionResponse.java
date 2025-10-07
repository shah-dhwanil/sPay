package com.itzdhwanil.spay.dto;

import com.itzdhwanil.spay.enums.TransactionStatus;
import com.itzdhwanil.spay.enums.TransactionType;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TransactionResponse {
    private UUID id;
    private UUID orderId;
    private TransactionType transactionType;
    private BigDecimal amount;
    private String currency;
    private String description;
    private TransactionStatus status;
    private BigDecimal balanceAfter;
    private LocalDateTime createdAt;
}
