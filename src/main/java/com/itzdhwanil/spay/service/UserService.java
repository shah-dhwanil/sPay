package com.itzdhwanil.spay.service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.itzdhwanil.spay.entity.User;
import com.itzdhwanil.spay.entity.Wallet;
import com.itzdhwanil.spay.enums.AccountType;
import com.itzdhwanil.spay.enums.Currency;
import com.itzdhwanil.spay.exception.AuthenticationFailedException;
import com.itzdhwanil.spay.exception.DuplicateUserFoundException;
import com.itzdhwanil.spay.exception.UserNotFoundException;
import com.itzdhwanil.spay.repository.UserRepository;

@Service
public class UserService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final WalletService walletService;

    @Autowired
    public UserService(UserRepository userRepository, PasswordEncoder passwordEncoder, WalletService walletService) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.walletService = walletService;
    }

    /**
     * Create a new user with a default wallet
     * 
     * @param name user's full name
     * @param spayId unique spayId
     * @param email user's email
     * @param phoneNumber user's phone number
     * @param password raw password (will be encoded)
     * @param accountType type of account
     * @param profilePictureUrl optional profile picture URL
     * @return the created user with wallet
     * @throws DuplicateUserFoundException if any unique field already exists
     */
    @Transactional
    public User createUser(String name, String spayId, String email, String phoneNumber, 
                           String password, AccountType accountType, String profilePictureUrl) {
        
        // Check if unique fields already exist
        if (userRepository.existsBySpayId(spayId)) {
            throw new DuplicateUserFoundException("SpayId", spayId);
        }
        
        if (userRepository.existsByEmail(email)) {
            throw new DuplicateUserFoundException("Email", email);
        }
        
        if (userRepository.existsByPhoneNumber(phoneNumber)) {
            throw new DuplicateUserFoundException("Phone number", phoneNumber);
        }
        
        // Create new user
        User user = User.builder()
                .name(name)
                .spayId(spayId)
                .email(email)
                .phoneNumber(phoneNumber)
                .password(passwordEncoder.encode(password))
                .accountType(accountType)
                .profilePictureUrl(profilePictureUrl)
                .build();
        
        // Save the user first to generate an ID
        user = userRepository.save(user);
        
        // Create a default wallet with zero balance and the default system currency
        Currency defaultCurrency = Currency.INR; // Using USD as default

        // Create and associate wallet with user
        walletService.createWalletForUser(user, 0.0, defaultCurrency);
        
        // Return the user with the wallet already associated
        return user;
    }
    
    /**
     * Find a user by ID
     * 
     * @param id the user's UUID
     * @return an Optional containing the user if found
     */
    public Optional<User> findById(UUID id) {
        return userRepository.findById(id);
    }
    
    /**
     * Find a user by spayId
     * 
     * @param spayId the spayId to search for
     * @return an Optional containing the user if found
     */
    public Optional<User> findBySpayId(String spayId) {
        return userRepository.findBySpayId(spayId);
    }
    
    /**
     * Find a user by email
     * 
     * @param email the email to search for
     * @return an Optional containing the user if found
     */
    public Optional<User> findByEmail(String email) {
        return userRepository.findByEmail(email);
    }
    
    /**
     * Find a user by phone number
     * 
     * @param phoneNumber the phone number to search for
     * @return an Optional containing the user if found
     */
    public Optional<User> findByPhoneNumber(String phoneNumber) {
        return userRepository.findByPhoneNumber(phoneNumber);
    }
    
    /**
     * Get all users
     * 
     * @return a list of all users
     */
    public List<User> findAllUsers() {
        return userRepository.findAll();
    }
    
    /**
     * Get all users with pagination
     * 
     * @param pageable pagination information
     * @return a page of users
     */
    public Page<User> findAllUsersPaginated(Pageable pageable) {
        return userRepository.findAll(pageable);
    }
    
    /**
     * Update a user's details
     * 
     * @param id the user's UUID
     * @param name updated name (can be null to keep unchanged)
     * @param email updated email (can be null to keep unchanged)
     * @param phoneNumber updated phone number (can be null to keep unchanged)
     * @param profilePictureUrl updated profile picture URL (can be null to keep unchanged)
     * @return the updated user
     * @throws UserNotFoundException if user not found
     * @throws DuplicateUserFoundException if unique fields already exist
     */
    public User updateUser(UUID id, String name, String email, String phoneNumber, String profilePictureUrl) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new UserNotFoundException(id));
        
        if (name != null) {
            user.setName(name);
        }
        
        if (email != null && !email.equals(user.getEmail())) {
            if (userRepository.existsByEmail(email)) {
                throw new DuplicateUserFoundException("Email", email);
            }
            user.setEmail(email);
        }
        
        if (phoneNumber != null && !phoneNumber.equals(user.getPhoneNumber())) {
            if (userRepository.existsByPhoneNumber(phoneNumber)) {
                throw new DuplicateUserFoundException("Phone number", phoneNumber);
            }
            user.setPhoneNumber(phoneNumber);
        }
        
        if (profilePictureUrl != null) {
            user.setProfilePictureUrl(profilePictureUrl);
        }
        
        return userRepository.save(user);
    }
    
    /**
     * Change user's password
     * 
     * @param id the user's UUID
     * @param currentPassword current password for verification
     * @param newPassword new password to set
     * @return the updated user
     * @throws UserNotFoundException if user not found
     * @throws AuthenticationFailedException if current password is incorrect
     */
    public User changePassword(UUID id, String currentPassword, String newPassword) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new UserNotFoundException(id));
        
        if (!passwordEncoder.matches(currentPassword, user.getPassword())) {
            throw new AuthenticationFailedException("Current password is incorrect");
        }
        
        user.setPassword(passwordEncoder.encode(newPassword));
        return userRepository.save(user);
    }
    
    /**
     * Delete a user by ID
     * 
     * @param id the user's UUID
     * @throws UserNotFoundException if user not found
     */
    public void deleteUser(UUID id) {
        if (!userRepository.existsById(id)) {
            throw new UserNotFoundException(id);
        }
        userRepository.deleteById(id);
    }
    
    /**
     * Authenticate a user and update last login timestamp
     * 
     * @param identifier email, spayId, or phone number
     * @param password the password to check
     * @return the authenticated user
     * @throws UserNotFoundException if user is not found
     * @throws AuthenticationFailedException if password is incorrect
     */
    @Transactional
    public User authenticateUser(String identifier, String password) {
        // Try to find the user by different identifiers
        Optional<User> userOpt = userRepository.findByEmail(identifier);
        
        if (userOpt.isEmpty()) {
            userOpt = userRepository.findBySpayId(identifier);
        }
        
        if (userOpt.isEmpty()) {
            userOpt = userRepository.findByPhoneNumber(identifier);
        }
        
        if (userOpt.isEmpty()) {
            throw new UserNotFoundException("User not found with identifier: " + identifier);
        }
        
        User user = userOpt.get();
        
        if (!passwordEncoder.matches(password, user.getPassword())) {
            throw new AuthenticationFailedException();
        }
        
        
        // Update last login timestamp
        user.setLastLoginAt(LocalDateTime.now());
        return userRepository.save(user);
    }
    
}
