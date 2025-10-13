package com.itzdhwanil.spay.service;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Lazy;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.itzdhwanil.spay.entity.User;
import com.itzdhwanil.spay.entity.Wallet;
import com.itzdhwanil.spay.enums.AccountType;
import com.itzdhwanil.spay.enums.Currency;
import com.itzdhwanil.spay.enums.WalletStatus;
import com.itzdhwanil.spay.exception.InsufficientBalanceException;
import com.itzdhwanil.spay.exception.UserNotFoundException;
import com.itzdhwanil.spay.exception.ValidationException;
import com.itzdhwanil.spay.exception.WalletNotFoundException;
import com.itzdhwanil.spay.repository.UserRepository;
import com.itzdhwanil.spay.repository.WalletRepository;

@Service
public class WalletService {

    private final WalletRepository walletRepository;
    private final UserRepository userRepository;
    private final TransactionService transactionService;

    @Autowired
    public WalletService(WalletRepository walletRepository, @Lazy UserRepository userRepository, @Lazy TransactionService transactionService) {
        this.walletRepository = walletRepository;
        this.userRepository = userRepository;
        this.transactionService = transactionService;
    }

    /**
     * Create a new wallet for a user
     *
     * @param userId the ID of the user to create a wallet for
     * @param initialBalance the initial balance for the wallet
     * @param currency the currency for the wallet
     * @return the created wallet
     * @throws UserNotFoundException if the user is not found
     * @throws ValidationException if the user already has a wallet
     */
    @Transactional
    public Wallet createWallet(UUID userId, Double initialBalance, Currency currency) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new UserNotFoundException(userId));

        return createWalletForUser(user, initialBalance, currency);
    }
    
    /**
     * Create a new wallet for an existing user object
     *
     * @param user the user to create a wallet for
     * @param initialBalance the initial balance for the wallet
     * @param currency the currency for the wallet
     * @return the created wallet
     * @throws ValidationException if the user already has a wallet
     */
    @Transactional
    public Wallet createWalletForUser(User user, Double initialBalance, Currency currency) {
        if (walletRepository.existsByUser(user)) {
            throw new ValidationException("User already has a wallet");
        }

        if (initialBalance == null) {
            initialBalance = 0.0;
        }

        if (initialBalance < 0) {
            throw new ValidationException("Initial balance cannot be negative");
        }

        Wallet wallet = Wallet.builder()
                .user(user)
                .balance(initialBalance)
                .currency(currency)
                .status(WalletStatus.ACTIVE)
                .build();

        wallet = walletRepository.save(wallet);
        
        // Update user reference to wallet
        user.setWallet(wallet);
        userRepository.save(user);
        
        return wallet;
    }

    /**
     * Get a wallet by its ID
     *
     * @param id the wallet ID
     * @return the wallet
     * @throws WalletNotFoundException if the wallet is not found
     */
    public Wallet getWalletById(UUID id) {
        return walletRepository.findById(id)
                .orElseThrow(() -> new WalletNotFoundException(id));
    }

    /**
     * Get a wallet by user ID
     *
     * @param userId the user ID
     * @return the wallet
     * @throws UserNotFoundException if the user is not found
     * @throws WalletNotFoundException if the wallet is not found
     */
    public Wallet getWalletByUserId(UUID userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new UserNotFoundException(userId));

        return walletRepository.findByUser(user)
                .orElseThrow(() -> new WalletNotFoundException("Wallet not found for user ID: " + userId));
    }

    /**
     * Add money to a wallet
     *
     * @param walletId the wallet ID
     * @param amount the amount to add
     * @return the updated wallet
     * @throws WalletNotFoundException if the wallet is not found
     * @throws ValidationException if the amount is not positive
     */
    @Transactional
    public Wallet addMoney(UUID walletId, Double amount) {
        if (amount <= 0) {
            throw new ValidationException("Amount to add must be positive");
        }

        Wallet wallet = walletRepository.findById(walletId)
                .orElseThrow(() -> new WalletNotFoundException(walletId));

        if (wallet.getStatus() != WalletStatus.ACTIVE) {
            throw new ValidationException("Cannot add money to a " + wallet.getStatus().toString().toLowerCase() + " wallet");
        }
        transactionService.transferMoney(userRepository.findByAccountType(AccountType.SYSTEM).get().getId(), wallet.getUser().getId(), amount, "Added money to wallet");
        //wallet.setBalance(wallet.getBalance() + amount);
        return walletRepository.save(wallet);
    }

    /**
     * Remove money from a wallet
     *
     * @param walletId the wallet ID
     * @param amount the amount to remove
     * @return the updated wallet
     * @throws WalletNotFoundException if the wallet is not found
     * @throws ValidationException if the amount is not positive
     * @throws InsufficientBalanceException if the wallet has insufficient balance
     */
    @Transactional
    public Wallet removeMoney(UUID walletId, Double amount) {
        if (amount <= 0) {
            throw new ValidationException("Amount to remove must be positive");
        }

        Wallet wallet = walletRepository.findById(walletId)
                .orElseThrow(() -> new WalletNotFoundException(walletId));

        if (wallet.getStatus() != WalletStatus.ACTIVE) {
            throw new ValidationException("Cannot remove money from a " + wallet.getStatus().toString().toLowerCase() + " wallet");
        }

        if (wallet.getBalance() < amount) {
            throw new InsufficientBalanceException(amount, wallet.getBalance());
        }
        transactionService.transferMoney(wallet.getUser().getId(), userRepository.findByAccountType(AccountType.SYSTEM).get().getId(), amount, "Withdrawed money from wallet");
        //wallet.setBalance(wallet.getBalance() - amount);
        return walletRepository.save(wallet);
    }

    /**
     * Update wallet status
     *
     * @param walletId the wallet ID
     * @param status the new status
     * @return the updated wallet
     * @throws WalletNotFoundException if the wallet is not found
     */
    @Transactional
    public Wallet updateWalletStatus(UUID walletId, WalletStatus status) {
        Wallet wallet = walletRepository.findById(walletId)
                .orElseThrow(() -> new WalletNotFoundException(walletId));

        wallet.setStatus(status);
        return walletRepository.save(wallet);
    }

    /**
     * Delete a wallet
     *
     * @param walletId the wallet ID
     * @throws WalletNotFoundException if the wallet is not found
     */
    @Transactional
    public void deleteWallet(UUID walletId) {
        if (!walletRepository.existsById(walletId)) {
            throw new WalletNotFoundException(walletId);
        }
        
        // Get wallet to access user before deletion
        Wallet wallet = walletRepository.findById(walletId)
                .orElseThrow(() -> new WalletNotFoundException(walletId));
        
        // Break bidirectional relationship before deleting
        if (wallet.getUser() != null) {
            User user = wallet.getUser();
            user.setWallet(null);
            userRepository.save(user);
        }
        
        walletRepository.deleteById(walletId);
    }

    // /**
    //  * Transfer money between wallets
    //  *
    //  * @param sourceWalletId the source wallet ID
    //  * @param targetWalletId the target wallet ID
    //  * @param amount the amount to transfer
    //  * @throws WalletNotFoundException if either wallet is not found
    //  * @throws ValidationException if the amount is not positive
    //  * @throws InsufficientBalanceException if the source wallet has insufficient balance
    //  */
    // @Transactional
    // public void transferMoney(UUID sourceWalletId, UUID targetWalletId, Double amount) {
    //     if (sourceWalletId.equals(targetWalletId)) {
    //         throw new ValidationException("Source and target wallets cannot be the same");
    //     }

    //     if (amount <= 0) {
    //         throw new ValidationException("Transfer amount must be positive");
    //     }

    //     Wallet sourceWallet = walletRepository.findById(sourceWalletId)
    //             .orElseThrow(() -> new WalletNotFoundException(sourceWalletId));

    //     Wallet targetWallet = walletRepository.findById(targetWalletId)
    //             .orElseThrow(() -> new WalletNotFoundException(targetWalletId));

    //     if (sourceWallet.getStatus() != WalletStatus.ACTIVE) {
    //         throw new ValidationException("Cannot transfer money from a " + sourceWallet.getStatus().toString().toLowerCase() + " wallet");
    //     }

    //     if (targetWallet.getStatus() != WalletStatus.ACTIVE) {
    //         throw new ValidationException("Cannot transfer money to a " + targetWallet.getStatus().toString().toLowerCase() + " wallet");
    //     }

    //     if (sourceWallet.getBalance() < amount) {
    //         throw new InsufficientBalanceException(amount, sourceWallet.getBalance());
    //     }

    //     // Perform transfer
    //     sourceWallet.setBalance(sourceWallet.getBalance() - amount);
    //     targetWallet.setBalance(targetWallet.getBalance() + amount);

    //     walletRepository.save(sourceWallet);
    //     walletRepository.save(targetWallet);
    // }
}