package com.itzdhwanil.spay.dto;

import java.time.LocalDateTime;
import java.util.UUID;

import com.itzdhwanil.spay.entity.Transaction;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TransactionResponse {
    
    private UUID id;
    private UUID payerId;
    private String payerName;
    private String payerSpayId;
    private UUID payeeId;
    private String payeeName;
    private String payeeSpayId;
    private Double amount;
    private String remarks;
    private LocalDateTime createdAt;
    
    /**
     * Convert a Transaction entity to a TransactionResponse DTO
     * 
     * @param transaction the transaction entity
     * @return the transaction response DTO
     */
    public static TransactionResponse fromEntity(Transaction transaction) {
        return TransactionResponse.builder()
                .id(transaction.getId())
                .payerId(transaction.getPayer().getId())
                .payerName(transaction.getPayer().getName())
                .payerSpayId(transaction.getPayer().getSpayId())
                .payeeId(transaction.getPayee().getId())
                .payeeName(transaction.getPayee().getName())
                .payeeSpayId(transaction.getPayee().getSpayId())
                .amount(transaction.getAmount())
                .remarks(transaction.getRemarks())
                .createdAt(transaction.getCreatedAt())
                .build();
    }
}
