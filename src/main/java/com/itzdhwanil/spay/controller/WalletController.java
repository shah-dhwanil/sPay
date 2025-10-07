package com.itzdhwanil.spay.controller;

import com.itzdhwanil.spay.dto.*;
import com.itzdhwanil.spay.entity.User;
import com.itzdhwanil.spay.service.UserService;
import com.itzdhwanil.spay.service.WalletService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/wallet")
@RequiredArgsConstructor
public class WalletController {

    private final WalletService walletService;
    private final UserService userService;

    @GetMapping("/balance")
    public ResponseEntity<WalletBalanceResponse> getBalance(Authentication authentication) {
        String email = authentication.getName();
        User user = userService.findByEmail(email);
        WalletBalanceResponse response = walletService.getBalance(user.getId());
        return ResponseEntity.ok(response);
    }

    @GetMapping("/transactions")
    public ResponseEntity<Page<TransactionResponse>> getTransactions(
            Authentication authentication,
            Pageable pageable) {
        String email = authentication.getName();
        User user = userService.findByEmail(email);
        Page<TransactionResponse> transactions = walletService.getTransactionHistory(user.getId(), pageable);
        return ResponseEntity.ok(transactions);
    }
}
