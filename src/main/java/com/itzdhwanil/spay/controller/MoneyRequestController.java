package com.itzdhwanil.spay.controller;

import com.itzdhwanil.spay.dto.*;
import com.itzdhwanil.spay.service.MoneyRequestService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/money-requests")
@RequiredArgsConstructor
public class MoneyRequestController {

    private final MoneyRequestService moneyRequestService;

    @PostMapping("/create")
    public ResponseEntity<MoneyRequestResponse> createMoneyRequest(
            @Valid @RequestBody CreateMoneyRequestRequest request,
            Authentication authentication) {
        String email = authentication.getName();
        MoneyRequestResponse response = moneyRequestService.createMoneyRequest(email, request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping("/received")
    public ResponseEntity<Page<MoneyRequestResponse>> getReceivedRequests(
            Authentication authentication,
            Pageable pageable) {
        String email = authentication.getName();
        Page<MoneyRequestResponse> requests = moneyRequestService.getReceivedRequests(email, pageable);
        return ResponseEntity.ok(requests);
    }

    @GetMapping("/sent")
    public ResponseEntity<Page<MoneyRequestResponse>> getSentRequests(
            Authentication authentication,
            Pageable pageable) {
        String email = authentication.getName();
        Page<MoneyRequestResponse> requests = moneyRequestService.getSentRequests(email, pageable);
        return ResponseEntity.ok(requests);
    }

    @PostMapping("/{id}/pay")
    public ResponseEntity<OrderResponse> payMoneyRequest(
            @PathVariable UUID id,
            Authentication authentication) {
        String email = authentication.getName();
        OrderResponse response = moneyRequestService.payMoneyRequest(email, id);
        return ResponseEntity.ok(response);
    }

    @PostMapping("/{id}/decline")
    public ResponseEntity<Void> declineMoneyRequest(
            @PathVariable UUID id,
            @RequestBody DeclineMoneyRequestRequest request,
            Authentication authentication) {
        String email = authentication.getName();
        moneyRequestService.declineMoneyRequest(email, id, request);
        return ResponseEntity.ok().build();
    }
}
