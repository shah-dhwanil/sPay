package com.itzdhwanil.spay.repository;

import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.itzdhwanil.spay.entity.User;
import com.itzdhwanil.spay.entity.Wallet;
import com.itzdhwanil.spay.enums.WalletStatus;

@Repository
public interface WalletRepository extends JpaRepository<Wallet, UUID> {
    
    /**
     * Find a wallet by the associated user
     * 
     * @param user the user whose wallet to find
     * @return an Optional containing the wallet if found
     */
    Optional<Wallet> findByUser(User user);
    
    
    /**
     * Check if a wallet exists for a specific user
     * 
     * @param user the user to check for
     * @return true if the user has a wallet, false otherwise
     */
    boolean existsByUser(User user);
}