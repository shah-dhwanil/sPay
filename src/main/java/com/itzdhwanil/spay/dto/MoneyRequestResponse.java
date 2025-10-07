package com.itzdhwanil.spay.dto;

import com.itzdhwanil.spay.enums.MoneyRequestStatus;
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
public class MoneyRequestResponse {
    private UUID id;
    private String requesterPaypalId;
    private String recipientPaypalId;
    private BigDecimal amount;
    private String currency;
    private String description;
    private MoneyRequestStatus status;
    private LocalDateTime dueDate;
    private LocalDateTime createdAt;
    private LocalDateTime paidAt;
}
