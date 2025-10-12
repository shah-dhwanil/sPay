package com.itzdhwanil.spay.controller;

import com.itzdhwanil.spay.dto.AddMoneyRequest;
import com.itzdhwanil.spay.dto.WalletResponse;
import com.itzdhwanil.spay.dto.WithdrawMoneyRequest;
import com.itzdhwanil.spay.entity.User;
import com.itzdhwanil.spay.entity.Wallet;
import com.itzdhwanil.spay.security.CurrentUser;
import com.itzdhwanil.spay.service.WalletService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.security.access.prepost.PreAuthorize;

@RestController
@RequestMapping("/api/v1/wallet")
@Tag(name = "Wallet", description = "API endpoints for wallet management")
@SecurityRequirement(name = "bearer-jwt")
public class WalletController {

    private final WalletService walletService;
    private final CurrentUser currentUser;

    @Autowired
    public WalletController(WalletService walletService, CurrentUser currentUser) {
        this.walletService = walletService;
        this.currentUser = currentUser;
    }

    @GetMapping("/balance")
    @Operation(
        summary = "Get wallet balance", 
        description = "Get the current balance and details of the authenticated user's wallet"
    )
    @ApiResponses(value = {
        @ApiResponse(
            responseCode = "200", 
            description = "Successfully retrieved wallet balance",
            content = @Content(schema = @Schema(implementation = WalletResponse.class))
        ),
        @ApiResponse(
            responseCode = "401", 
            description = "Unauthorized - invalid or missing JWT token"
        ),
        @ApiResponse(
            responseCode = "404", 
            description = "Wallet not found for the user"
        )
    })
    public ResponseEntity<WalletResponse> getBalance() {
        User user = currentUser.getUser();
        Wallet wallet = walletService.getWalletByUserId(user.getId());
        WalletResponse response = WalletResponse.fromEntity(wallet);
        return ResponseEntity.ok(response);
    }

    @PostMapping("/addmoney")
    @Operation(
        summary = "Add money to wallet", 
        description = "Add money to the authenticated user's wallet"
    )
    @ApiResponses(value = {
        @ApiResponse(
            responseCode = "200", 
            description = "Successfully added money to wallet",
            content = @Content(schema = @Schema(implementation = WalletResponse.class))
        ),
        @ApiResponse(
            responseCode = "400", 
            description = "Bad request - invalid amount or wallet status"
        ),
        @ApiResponse(
            responseCode = "401", 
            description = "Unauthorized - invalid or missing JWT token"
        ),
        @ApiResponse(
            responseCode = "404", 
            description = "Wallet not found for the user"
        )
    })
    public ResponseEntity<WalletResponse> addMoney(@Valid @RequestBody AddMoneyRequest request) {
        User user = currentUser.getUser();
        Wallet wallet = walletService.getWalletByUserId(user.getId());
        Wallet updatedWallet = walletService.addMoney(wallet.getId(), request.getAmount());
        WalletResponse response = WalletResponse.fromEntity(updatedWallet);
        return ResponseEntity.ok(response);
    }

    @PostMapping("/withdrawmoney")
    @Operation(
        summary = "Withdraw money from wallet", 
        description = "Withdraw money from the authenticated user's wallet"
    )
    @ApiResponses(value = {
        @ApiResponse(
            responseCode = "200", 
            description = "Successfully withdrawn money from wallet",
            content = @Content(schema = @Schema(implementation = WalletResponse.class))
        ),
        @ApiResponse(
            responseCode = "400", 
            description = "Bad request - invalid amount, insufficient balance, or wallet status"
        ),
        @ApiResponse(
            responseCode = "401", 
            description = "Unauthorized - invalid or missing JWT token"
        ),
        @ApiResponse(
            responseCode = "404", 
            description = "Wallet not found for the user"
        )
    })
    public ResponseEntity<WalletResponse> withdrawMoney(@Valid @RequestBody WithdrawMoneyRequest request) {
        User user = currentUser.getUser();
        Wallet wallet = walletService.getWalletByUserId(user.getId());
        Wallet updatedWallet = walletService.removeMoney(wallet.getId(), request.getAmount());
        WalletResponse response = WalletResponse.fromEntity(updatedWallet);
        return ResponseEntity.ok(response);
    }
}
