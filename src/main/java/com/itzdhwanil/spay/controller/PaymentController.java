package com.itzdhwanil.spay.controller;

import com.itzdhwanil.spay.dto.*;
import com.itzdhwanil.spay.service.PaymentService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class PaymentController {

    private final PaymentService paymentService;

    @PostMapping("/wallet/add-money")
    public ResponseEntity<OrderResponse> addMoney(
            @Valid @RequestBody AddMoneyRequest request,
            Authentication authentication) {
        String email = authentication.getName();
        OrderResponse response = paymentService.addMoney(email, request);
        return ResponseEntity.ok(response);
    }

    @PostMapping("/wallet/withdraw")
    public ResponseEntity<OrderResponse> withdraw(
            @Valid @RequestBody WithdrawRequest request,
            Authentication authentication) {
        String email = authentication.getName();
        OrderResponse response = paymentService.withdraw(email, request);
        return ResponseEntity.ok(response);
    }

    @PostMapping("/payments/send-money")
    public ResponseEntity<OrderResponse> sendMoney(
            @Valid @RequestBody SendMoneyRequest request,
            Authentication authentication) {
        String email = authentication.getName();
        OrderResponse response = paymentService.sendMoney(email, request);
        return ResponseEntity.ok(response);
    }

    @PostMapping("/payments/bill-payment")
    public ResponseEntity<OrderResponse> payBill(
            @Valid @RequestBody BillPaymentRequest request,
            Authentication authentication) {
        String email = authentication.getName();
        OrderResponse response = paymentService.payBill(email, request);
        return ResponseEntity.ok(response);
    }
}
