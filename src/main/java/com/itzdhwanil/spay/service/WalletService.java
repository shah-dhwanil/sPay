package com.itzdhwanil.spay.service;

import com.itzdhwanil.spay.dto.*;
import com.itzdhwanil.spay.entity.*;
import com.itzdhwanil.spay.enums.*;
import com.itzdhwanil.spay.exception.InsufficientBalanceException;
import com.itzdhwanil.spay.exception.ResourceNotFoundException;
import com.itzdhwanil.spay.repository.TransactionRepository;
import com.itzdhwanil.spay.repository.WalletRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class WalletService {

    private final WalletRepository walletRepository;
    private final TransactionRepository transactionRepository;

    public WalletBalanceResponse getBalance(UUID userId) {
        Wallet wallet = walletRepository.findByUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Wallet not found"));

        return WalletBalanceResponse.builder()
                .balance(wallet.getBalance())
                .currency(wallet.getCurrency())
                .status(wallet.getStatus().name())
                .build();
    }

    @Transactional
    public void creditWallet(UUID userId, BigDecimal amount, UUID orderId, String description) {
        Wallet wallet = walletRepository.findByUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Wallet not found"));

        BigDecimal oldBalance = wallet.getBalance();
        wallet.setBalance(wallet.getBalance().add(amount));
        walletRepository.save(wallet);

        // Create transaction record
        Transaction transaction = Transaction.builder()
                .orderId(orderId)
                .toUserId(userId)
                .transactionType(TransactionType.CREDIT)
                .amount(amount)
                .currency(wallet.getCurrency())
                .balanceBefore(oldBalance)
                .balanceAfter(wallet.getBalance())
                .description(description)
                .status(TransactionStatus.SUCCESS)
                .build();
        transactionRepository.save(transaction);
    }

    @Transactional
    public void debitWallet(UUID userId, BigDecimal amount, UUID orderId, String description) {
        Wallet wallet = walletRepository.findByUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Wallet not found"));

        if (wallet.getBalance().compareTo(amount) < 0) {
            throw new InsufficientBalanceException("Insufficient balance in wallet");
        }

        BigDecimal oldBalance = wallet.getBalance();
        wallet.setBalance(wallet.getBalance().subtract(amount));
        walletRepository.save(wallet);

        // Create transaction record
        Transaction transaction = Transaction.builder()
                .orderId(orderId)
                .fromUserId(userId)
                .transactionType(TransactionType.DEBIT)
                .amount(amount)
                .currency(wallet.getCurrency())
                .balanceBefore(oldBalance)
                .balanceAfter(wallet.getBalance())
                .description(description)
                .status(TransactionStatus.SUCCESS)
                .build();
        transactionRepository.save(transaction);
    }

    @Transactional
    public void transfer(UUID fromUserId, UUID toUserId, BigDecimal amount, UUID orderId, String description) {
        // Debit from sender
        Wallet fromWallet = walletRepository.findByUserId(fromUserId)
                .orElseThrow(() -> new ResourceNotFoundException("Sender wallet not found"));

        if (fromWallet.getBalance().compareTo(amount) < 0) {
            throw new InsufficientBalanceException("Insufficient balance in wallet");
        }

        BigDecimal fromOldBalance = fromWallet.getBalance();
        fromWallet.setBalance(fromWallet.getBalance().subtract(amount));
        walletRepository.save(fromWallet);

        // Credit to receiver
        Wallet toWallet = walletRepository.findByUserId(toUserId)
                .orElseThrow(() -> new ResourceNotFoundException("Receiver wallet not found"));

        BigDecimal toOldBalance = toWallet.getBalance();
        toWallet.setBalance(toWallet.getBalance().add(amount));
        walletRepository.save(toWallet);

        // Create debit transaction
        Transaction debitTxn = Transaction.builder()
                .orderId(orderId)
                .fromUserId(fromUserId)
                .toUserId(toUserId)
                .transactionType(TransactionType.DEBIT)
                .amount(amount)
                .currency(fromWallet.getCurrency())
                .balanceBefore(fromOldBalance)
                .balanceAfter(fromWallet.getBalance())
                .description(description)
                .status(TransactionStatus.SUCCESS)
                .build();
        transactionRepository.save(debitTxn);

        // Create credit transaction
        Transaction creditTxn = Transaction.builder()
                .orderId(orderId)
                .fromUserId(fromUserId)
                .toUserId(toUserId)
                .transactionType(TransactionType.CREDIT)
                .amount(amount)
                .currency(toWallet.getCurrency())
                .balanceBefore(toOldBalance)
                .balanceAfter(toWallet.getBalance())
                .description(description)
                .status(TransactionStatus.SUCCESS)
                .build();
        transactionRepository.save(creditTxn);
    }

    public Page<TransactionResponse> getTransactionHistory(UUID userId, Pageable pageable) {
        Page<Transaction> transactions = transactionRepository.findByUserId(userId, pageable);
        
        return transactions.map(txn -> TransactionResponse.builder()
                .id(txn.getId())
                .orderId(txn.getOrderId())
                .transactionType(txn.getTransactionType())
                .amount(txn.getAmount())
                .currency(txn.getCurrency())
                .description(txn.getDescription())
                .status(txn.getStatus())
                .balanceAfter(txn.getBalanceAfter())
                .createdAt(txn.getCreatedAt())
                .build());
    }
}
