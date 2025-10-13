package com.itzdhwanil.spay.repository;

import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.itzdhwanil.spay.entity.User;
import com.itzdhwanil.spay.enums.AccountType;

@Repository
public interface UserRepository extends JpaRepository<User, UUID> {
    
    /**
     * Find a user by their spayId
     * 
     * @param spayId the spayId to search for
     * @return an Optional containing the user if found
     */
    Optional<User> findBySpayId(String spayId);
    
    /**
     * Find a user by their email
     * 
     * @param email the email to search for
     * @return an Optional containing the user if found
     */
    Optional<User> findByEmail(String email);
    
    /**
     * Find a user by their phone number
     * 
     * @param phoneNumber the phone number to search for
     * @return an Optional containing the user if found
     */
    Optional<User> findByPhoneNumber(String phoneNumber);
    
    /**
     * Check if a spayId already exists
     * 
     * @param spayId the spayId to check
     * @return true if the spayId exists, false otherwise
     */
    boolean existsBySpayId(String spayId);
    
    /**
     * Check if an email already exists
     * 
     * @param email the email to check
     * @return true if the email exists, false otherwise
     */
    boolean existsByEmail(String email);
    
    /**
     * Check if a phone number already exists
     * 
     * @param phoneNumber the phone number to check
     * @return true if the phone number exists, false otherwise
     */
    boolean existsByPhoneNumber(String phoneNumber);

    /**
     * Find a user by account type SYSTEM
     * 
     * @param accountType the account type to search for
     * @return an Optional containing the user if found
     */
    Optional<User> findByAccountType(AccountType accountType);
    
}
