package com.itzdhwanil.spay.dto;

import java.util.UUID;

import com.itzdhwanil.spay.entity.Wallet;
import com.itzdhwanil.spay.enums.Currency;
import com.itzdhwanil.spay.enums.WalletStatus;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Response DTO containing wallet information")
public class WalletResponse {
    
    @Schema(description = "Unique identifier for the wallet", example = "123e4567-e89b-12d3-a456-426614174000")
    private UUID id;
    
    @Schema(description = "Current balance in the wallet", example = "1000.50")
    private Double balance;
    
    @Schema(description = "Currency of the wallet", example = "INR")
    private Currency currency;
    
    @Schema(description = "Status of the wallet", example = "ACTIVE")
    private WalletStatus status;
    
    @Schema(description = "User ID associated with the wallet", example = "123e4567-e89b-12d3-a456-426614174000")
    private UUID userId;
    
    public static WalletResponse fromEntity(Wallet wallet) {
        return WalletResponse.builder()
                .id(wallet.getId())
                .balance(wallet.getBalance())
                .currency(wallet.getCurrency())
                .status(wallet.getStatus())
                .userId(wallet.getUser() != null ? wallet.getUser().getId() : null)
                .build();
    }
}
