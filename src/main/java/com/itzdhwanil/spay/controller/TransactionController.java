package com.itzdhwanil.spay.controller;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.itzdhwanil.spay.dto.PaginatedResponse;
import com.itzdhwanil.spay.dto.TransactionResponse;
import com.itzdhwanil.spay.dto.TransferMoneyRequest;
import com.itzdhwanil.spay.entity.Transaction;
import com.itzdhwanil.spay.entity.User;
import com.itzdhwanil.spay.exception.UnauthorizedAccessException;
import com.itzdhwanil.spay.exception.UserNotFoundException;
import com.itzdhwanil.spay.service.TransactionService;
import com.itzdhwanil.spay.service.UserService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/v1/transactions")
@Tag(name = "Transaction", description = "Transaction management APIs")
@SecurityRequirement(name = "bearer-jwt")
public class TransactionController {

    private final TransactionService transactionService;
    private final UserService userService;

    @Autowired
    public TransactionController(TransactionService transactionService, UserService userService) {
        this.transactionService = transactionService;
        this.userService = userService;
    }

    /**
     * Get the authenticated user from the security context
     */
    private User getAuthenticatedUser() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        String identifier = authentication.getName();
        
        return userService.findByEmail(identifier)
                .or(() -> userService.findBySpayId(identifier))
                .or(() -> userService.findByPhoneNumber(identifier))
                .orElseThrow(() -> new UserNotFoundException("Authenticated user not found"));
    }

    /**
     * Helper method to convert Page<Transaction> to PaginatedResponse<List<TransactionResponse>>
     */
    private PaginatedResponse<List<TransactionResponse>> toPaginatedResponse(Page<Transaction> page) {
        List<TransactionResponse> transactions = page.getContent().stream()
                .map(TransactionResponse::fromEntity)
                .collect(Collectors.toList());
        
        return PaginatedResponse.<List<TransactionResponse>>builder()
                .content(transactions)
                .pageNumber(page.getNumber())
                .pageSize(page.getSize())
                .totalElements(page.getTotalElements())
                .totalPages(page.getTotalPages())
                .first(page.isFirst())
                .last(page.isLast())
                .build();
    }

    @PostMapping("/transfer")
    @Operation(summary = "Transfer money to another user", 
               description = "Transfer money from your wallet to another user's wallet using their spayId")
    public ResponseEntity<TransactionResponse> transferMoney(
            @Valid @RequestBody TransferMoneyRequest request) {
        
        User payer = getAuthenticatedUser();
        
        Transaction transaction = transactionService.transferMoneyBySpayId(
                payer.getSpayId(),
                request.getPayeeSpayId(),
                request.getAmount(),
                request.getRemarks()
        );
        
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(TransactionResponse.fromEntity(transaction));
    }

    @GetMapping("/history")
    @Operation(summary = "Get transaction history", 
               description = "Get paginated transaction history for the authenticated user (both sent and received)")
    public ResponseEntity<PaginatedResponse<List<TransactionResponse>>> getTransactionHistory(
            @Parameter(description = "Page number (0-indexed)") 
            @RequestParam(defaultValue = "0") int page,
            @Parameter(description = "Page size") 
            @RequestParam(defaultValue = "10") int size,
            @Parameter(description = "Sort by field") 
            @RequestParam(defaultValue = "createdAt") String sortBy,
            @Parameter(description = "Sort direction (asc or desc)") 
            @RequestParam(defaultValue = "desc") String direction) {
        
        User user = getAuthenticatedUser();
        
        Sort sort = direction.equalsIgnoreCase("asc") 
                ? Sort.by(sortBy).ascending() 
                : Sort.by(sortBy).descending();
        Pageable pageable = PageRequest.of(page, size, sort);
        
        Page<Transaction> transactionPage = transactionService.getTransactionHistory(
                user.getId(), pageable);
        
        return ResponseEntity.ok(toPaginatedResponse(transactionPage));
    }

    @GetMapping("/sent")
    @Operation(summary = "Get sent transactions", 
               description = "Get paginated list of transactions where the user sent money")
    public ResponseEntity<PaginatedResponse<List<TransactionResponse>>> getSentTransactions(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        
        User user = getAuthenticatedUser();
        Pageable pageable = PageRequest.of(page, size, Sort.by("createdAt").descending());
        
        Page<Transaction> transactionPage = transactionService.getSentTransactions(
                user.getId(), pageable);
        
        return ResponseEntity.ok(toPaginatedResponse(transactionPage));
    }

    @GetMapping("/received")
    @Operation(summary = "Get received transactions", 
               description = "Get paginated list of transactions where the user received money")
    public ResponseEntity<PaginatedResponse<List<TransactionResponse>>> getReceivedTransactions(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        
        User user = getAuthenticatedUser();
        Pageable pageable = PageRequest.of(page, size, Sort.by("createdAt").descending());
        
        Page<Transaction> transactionPage = transactionService.getReceivedTransactions(
                user.getId(), pageable);
        
        return ResponseEntity.ok(toPaginatedResponse(transactionPage));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get transaction by ID", 
               description = "Get a specific transaction by its ID")
    public ResponseEntity<TransactionResponse> getTransactionById(@PathVariable UUID id) {
        User user = getAuthenticatedUser();
        Transaction transaction = transactionService.getTransactionById(id);
        
        // Ensure the user is either the payer or payee
        if (!transaction.getPayer().getId().equals(user.getId()) && 
            !transaction.getPayee().getId().equals(user.getId())) {
            throw new UnauthorizedAccessException("You don't have permission to view this transaction");
        }
        
        return ResponseEntity.ok(TransactionResponse.fromEntity(transaction));
    }

    @GetMapping("/between/{otherUserId}")
    @Operation(summary = "Get transactions with another user", 
               description = "Get all transactions between the authenticated user and another specific user")
    public ResponseEntity<PaginatedResponse<List<TransactionResponse>>> getTransactionsBetweenUsers(
            @PathVariable UUID otherUserId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        
        User user = getAuthenticatedUser();
        Pageable pageable = PageRequest.of(page, size, Sort.by("createdAt").descending());
        
        Page<Transaction> transactionPage = transactionService.getTransactionsBetweenUsers(
                user.getId(), otherUserId, pageable);
        
        return ResponseEntity.ok(toPaginatedResponse(transactionPage));
    }

    @GetMapping("/date-range")
    @Operation(summary = "Get transactions by date range", 
               description = "Get transactions within a specific date range")
    public ResponseEntity<PaginatedResponse<List<TransactionResponse>>> getTransactionsByDateRange(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime startDate,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime endDate,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        
        User user = getAuthenticatedUser();
        Pageable pageable = PageRequest.of(page, size, Sort.by("createdAt").descending());
        
        Page<Transaction> transactionPage = transactionService.getTransactionHistoryByDateRange(
                user.getId(), startDate, endDate, pageable);
        
        return ResponseEntity.ok(toPaginatedResponse(transactionPage));
    }

    @GetMapping("/amount-range")
    @Operation(summary = "Get transactions by amount range", 
               description = "Get transactions within a specific amount range")
    public ResponseEntity<PaginatedResponse<List<TransactionResponse>>> getTransactionsByAmountRange(
            @RequestParam Double minAmount,
            @RequestParam Double maxAmount,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        
        User user = getAuthenticatedUser();
        Pageable pageable = PageRequest.of(page, size, Sort.by("createdAt").descending());
        
        Page<Transaction> transactionPage = transactionService.getTransactionsByAmountRange(
                user.getId(), minAmount, maxAmount, pageable);
        
        return ResponseEntity.ok(toPaginatedResponse(transactionPage));
    }

    @GetMapping("/count")
    @Operation(summary = "Count user transactions", 
               description = "Get total count of transactions for the authenticated user")
    public ResponseEntity<Long> countUserTransactions() {
        User user = getAuthenticatedUser();
        Long count = transactionService.countUserTransactions(user.getId());
        return ResponseEntity.ok(count);
    }
}
