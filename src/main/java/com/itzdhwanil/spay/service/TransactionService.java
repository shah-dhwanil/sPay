package com.itzdhwanil.spay.service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.itzdhwanil.spay.entity.Transaction;
import com.itzdhwanil.spay.entity.User;
import com.itzdhwanil.spay.entity.Wallet;
import com.itzdhwanil.spay.enums.AccountType;
import com.itzdhwanil.spay.enums.WalletStatus;
import com.itzdhwanil.spay.exception.InsufficientBalanceException;
import com.itzdhwanil.spay.exception.UserNotFoundException;
import com.itzdhwanil.spay.exception.ValidationException;
import com.itzdhwanil.spay.exception.WalletNotFoundException;
import com.itzdhwanil.spay.repository.TransactionRepository;
import com.itzdhwanil.spay.repository.UserRepository;
import com.itzdhwanil.spay.repository.WalletRepository;

@Service
public class TransactionService {

    private final TransactionRepository transactionRepository;
    private final UserRepository userRepository;
    private final WalletRepository walletRepository;

    @Autowired
    public TransactionService(TransactionRepository transactionRepository,
                            UserRepository userRepository,
                            WalletRepository walletRepository) {
        this.transactionRepository = transactionRepository;
        this.userRepository = userRepository;
        this.walletRepository = walletRepository;
    }

    /**
     * Transfer money from one user to another through their wallets
     * This is the main method for peer-to-peer money transfer
     *
     * @param payerId the UUID of the user sending money
     * @param payeeId the UUID of the user receiving money
     * @param amount the amount to transfer
     * @param remarks optional remarks/notes for the transaction
     * @return the created transaction record
     * @throws UserNotFoundException if either user is not found
     * @throws WalletNotFoundException if either user doesn't have a wallet
     * @throws ValidationException if validation fails
     * @throws InsufficientBalanceException if payer has insufficient balance
     */
    @Transactional
    public Transaction transferMoney(UUID payerId, UUID payeeId, Double amount, String remarks) {
        // Validate basic inputs
        if (payerId.equals(payeeId)) {
            throw new ValidationException("Cannot transfer money to yourself");
        }

        if (amount == null || amount <= 0) {
            throw new ValidationException("Transfer amount must be positive");
        }

        // Find both users
        User payer = userRepository.findById(payerId)
                .orElseThrow(() -> new UserNotFoundException(payerId));

        User payee = userRepository.findById(payeeId)
                .orElseThrow(() -> new UserNotFoundException(payeeId));

        // Get both wallets
        Wallet payerWallet = walletRepository.findByUser(payer)
                .orElseThrow(() -> new WalletNotFoundException("Payer does not have a wallet"));

        Wallet payeeWallet = walletRepository.findByUser(payee)
                .orElseThrow(() -> new WalletNotFoundException("Payee does not have a wallet"));

        // Validate wallet statuses
        if (payerWallet.getStatus() != WalletStatus.ACTIVE) {
            throw new ValidationException("Cannot transfer money from a " + 
                payerWallet.getStatus().toString().toLowerCase() + " wallet");
        }

        if (payeeWallet.getStatus() != WalletStatus.ACTIVE) {
            throw new ValidationException("Cannot transfer money to a " + 
                payeeWallet.getStatus().toString().toLowerCase() + " wallet");
        }
        
        // Check sufficient balance
        if (payerWallet.getUser().getAccountType() != AccountType.SYSTEM && payerWallet.getBalance() < amount) {
            throw new InsufficientBalanceException(amount, payerWallet.getBalance());
        }

        // Perform the transfer
        payerWallet.setBalance(payerWallet.getBalance() - amount);
        payeeWallet.setBalance(payeeWallet.getBalance() + amount);

        // Save updated wallet balances
        walletRepository.save(payerWallet);
        walletRepository.save(payeeWallet);

        // Create transaction record
        Transaction transaction = Transaction.builder()
                .payer(payer)
                .payee(payee)
                .amount(amount)
                .remarks(remarks)
                .build();

        return transactionRepository.save(transaction);
    }

    /**
     * Transfer money using spayId instead of UUID
     *
     * @param payerSpayId the spayId of the user sending money
     * @param payeeSpayId the spayId of the user receiving money
     * @param amount the amount to transfer
     * @param remarks optional remarks/notes for the transaction
     * @return the created transaction record
     */
    @Transactional
    public Transaction transferMoneyBySpayId(String payerSpayId, String payeeSpayId, 
                                            Double amount, String remarks) {
        User payer = userRepository.findBySpayId(payerSpayId)
                .orElseThrow(() -> new UserNotFoundException("User not found with spayId: " + payerSpayId));

        User payee = userRepository.findBySpayId(payeeSpayId)
                .orElseThrow(() -> new UserNotFoundException("User not found with spayId: " + payeeSpayId));

        return transferMoney(payer.getId(), payee.getId(), amount, remarks);
    }

    /**
     * Get transaction history for a user (both sent and received)
     *
     * @param userId the UUID of the user
     * @param pageable pagination information
     * @return a page of transactions
     */
    public Page<Transaction> getTransactionHistory(UUID userId, Pageable pageable) {
        if (!userRepository.existsById(userId)) {
            throw new UserNotFoundException(userId);
        }
        return transactionRepository.findTransactionHistoryByUserId(userId, pageable);
    }

    /**
     * Get all transactions for a user as a list
     *
     * @param userId the UUID of the user
     * @return a list of all transactions
     */
    public List<Transaction> getAllTransactionsByUserId(UUID userId) {
        if (!userRepository.existsById(userId)) {
            throw new UserNotFoundException(userId);
        }
        return transactionRepository.findAllTransactionsByUserId(userId);
    }

    /**
     * Get transactions where the user sent money
     *
     * @param userId the UUID of the user
     * @param pageable pagination information
     * @return a page of transactions
     */
    public Page<Transaction> getSentTransactions(UUID userId, Pageable pageable) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new UserNotFoundException(userId));
        return transactionRepository.findByPayer(user, pageable);
    }

    /**
     * Get transactions where the user received money
     *
     * @param userId the UUID of the user
     * @param pageable pagination information
     * @return a page of transactions
     */
    public Page<Transaction> getReceivedTransactions(UUID userId, Pageable pageable) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new UserNotFoundException(userId));
        return transactionRepository.findByPayee(user, pageable);
    }

    /**
     * Get transaction history within a date range
     *
     * @param userId the UUID of the user
     * @param startDate the start date
     * @param endDate the end date
     * @param pageable pagination information
     * @return a page of transactions within the date range
     */
    public Page<Transaction> getTransactionHistoryByDateRange(UUID userId, 
                                                             LocalDateTime startDate,
                                                             LocalDateTime endDate,
                                                             Pageable pageable) {
        if (!userRepository.existsById(userId)) {
            throw new UserNotFoundException(userId);
        }

        if (startDate.isAfter(endDate)) {
            throw new ValidationException("Start date cannot be after end date");
        }

        return transactionRepository.findTransactionHistoryByUserIdAndDateRange(
                userId, startDate, endDate, pageable);
    }

    /**
     * Get transactions between two specific users
     *
     * @param userId1 the first user's UUID
     * @param userId2 the second user's UUID
     * @param pageable pagination information
     * @return a page of transactions between the two users
     */
    public Page<Transaction> getTransactionsBetweenUsers(UUID userId1, UUID userId2, 
                                                        Pageable pageable) {
        if (!userRepository.existsById(userId1)) {
            throw new UserNotFoundException(userId1);
        }
        if (!userRepository.existsById(userId2)) {
            throw new UserNotFoundException(userId2);
        }

        return transactionRepository.findTransactionsBetweenUsers(userId1, userId2, pageable);
    }

    /**
     * Get a specific transaction by ID
     *
     * @param transactionId the transaction UUID
     * @return the transaction
     */
    public Transaction getTransactionById(UUID transactionId) {
        return transactionRepository.findById(transactionId)
                .orElseThrow(() -> new ValidationException("Transaction not found with ID: " + transactionId));
    }

    /**
     * Get transactions by amount range for a user
     *
     * @param userId the UUID of the user
     * @param minAmount the minimum amount
     * @param maxAmount the maximum amount
     * @param pageable pagination information
     * @return a page of transactions within the amount range
     */
    public Page<Transaction> getTransactionsByAmountRange(UUID userId, 
                                                         Double minAmount,
                                                         Double maxAmount,
                                                         Pageable pageable) {
        if (!userRepository.existsById(userId)) {
            throw new UserNotFoundException(userId);
        }

        if (minAmount < 0 || maxAmount < 0) {
            throw new ValidationException("Amount cannot be negative");
        }

        if (minAmount > maxAmount) {
            throw new ValidationException("Minimum amount cannot be greater than maximum amount");
        }

        return transactionRepository.findTransactionsByUserIdAndAmountRange(
                userId, minAmount, maxAmount, pageable);
    }

    /**
     * Count total transactions for a user
     *
     * @param userId the UUID of the user
     * @return the total number of transactions
     */
    public Long countUserTransactions(UUID userId) {
        if (!userRepository.existsById(userId)) {
            throw new UserNotFoundException(userId);
        }
        return transactionRepository.countTransactionsByUserId(userId);
    }

    /**
     * Get all transactions (admin function)
     *
     * @param pageable pagination information
     * @return a page of all transactions
     */
    public Page<Transaction> getAllTransactions(Pageable pageable) {
        return transactionRepository.findAll(pageable);
    }
}
