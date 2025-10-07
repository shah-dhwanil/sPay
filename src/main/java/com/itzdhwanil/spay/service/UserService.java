package com.itzdhwanil.spay.service;

import com.itzdhwanil.spay.dto.*;
import com.itzdhwanil.spay.entity.User;
import com.itzdhwanil.spay.entity.Wallet;
import com.itzdhwanil.spay.enums.AccountStatus;
import com.itzdhwanil.spay.enums.KycStatus;
import com.itzdhwanil.spay.enums.WalletStatus;
import com.itzdhwanil.spay.exception.DuplicateUserException;
import com.itzdhwanil.spay.exception.UserNotFoundException;
import com.itzdhwanil.spay.repository.UserRepository;
import com.itzdhwanil.spay.repository.WalletRepository;
import com.itzdhwanil.spay.security.JwtService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Random;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class UserService {

    private final UserRepository userRepository;
    private final WalletRepository walletRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    @Transactional
    public AuthResponse register(RegisterRequest request) {
        // Check if user already exists
        if (userRepository.existsByEmail(request.getEmail())) {
            throw new DuplicateUserException("Email already registered");
        }
        if (userRepository.existsByPhoneNumber(request.getPhoneNumber())) {
            throw new DuplicateUserException("Phone number already registered");
        }

        // Generate unique PayPal ID
        String paypalId = generatePaypalId();
        while (userRepository.existsByPaypalId(paypalId)) {
            paypalId = generatePaypalId();
        }

        // Create user
        User user = User.builder()
                .paypalId(paypalId)
                .email(request.getEmail())
                .phoneNumber(request.getPhoneNumber())
                .passwordHash(passwordEncoder.encode(request.getPassword()))
                .firstName(request.getFirstName())
                .lastName(request.getLastName())
                .accountType(request.getAccountType())
                .dateOfBirth(request.getDateOfBirth())
                .businessName(request.getBusinessName())
                .businessRegistrationNumber(request.getBusinessRegistrationNumber())
                .kycStatus(KycStatus.PENDING)
                .status(AccountStatus.ACTIVE)
                .build();

        user = userRepository.save(user);

        // Create wallet for user
        Wallet wallet = Wallet.builder()
                .userId(user.getId())
                .balance(BigDecimal.ZERO)
                .currency("INR")
                .status(WalletStatus.ACTIVE)
                .build();
        walletRepository.save(wallet);

        // Generate JWT token
        String token = jwtService.generateToken(user.getEmail());

        return AuthResponse.builder()
                .token(token)
                .paypalId(user.getPaypalId())
                .email(user.getEmail())
                .firstName(user.getFirstName())
                .lastName(user.getLastName())
                .build();
    }

    public AuthResponse login(LoginRequest request) {
        User user = userRepository.findByEmail(request.getEmail())
                .orElseThrow(() -> new UserNotFoundException("Invalid credentials"));

        if (!passwordEncoder.matches(request.getPassword(), user.getPasswordHash())) {
            throw new UserNotFoundException("Invalid credentials");
        }

        if (user.getStatus() == AccountStatus.SUSPENDED) {
            throw new UserNotFoundException("Account is suspended");
        }

        // Update last login
        user.setLastLoginAt(LocalDateTime.now());
        userRepository.save(user);

        // Generate JWT token
        String token = jwtService.generateToken(user.getEmail());

        return AuthResponse.builder()
                .token(token)
                .paypalId(user.getPaypalId())
                .email(user.getEmail())
                .firstName(user.getFirstName())
                .lastName(user.getLastName())
                .build();
    }

    public UserProfileResponse getProfile(String email) {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new UserNotFoundException("User not found"));

        return UserProfileResponse.builder()
                .paypalId(user.getPaypalId())
                .email(user.getEmail())
                .phoneNumber(user.getPhoneNumber())
                .firstName(user.getFirstName())
                .lastName(user.getLastName())
                .accountType(user.getAccountType())
                .dateOfBirth(user.getDateOfBirth())
                .businessName(user.getBusinessName())
                .kycStatus(user.getKycStatus())
                .status(user.getStatus())
                .emailVerified(user.getEmailVerified())
                .phoneVerified(user.getPhoneVerified())
                .createdAt(user.getCreatedAt())
                .build();
    }

    public User findByEmail(String email) {
        return userRepository.findByEmail(email)
                .orElseThrow(() -> new UserNotFoundException("User not found"));
    }

    public User findByIdentifier(String identifier) {
        // Try to find by PayPal ID first
        return userRepository.findByPaypalId(identifier)
                .orElseGet(() -> userRepository.findByEmail(identifier)
                        .orElseGet(() -> userRepository.findByPhoneNumber(identifier)
                                .orElseThrow(() -> new UserNotFoundException("User not found with identifier: " + identifier))));
    }

    private String generatePaypalId() {
        Random random = new Random();
        long number = 100000000L + (long) (random.nextDouble() * 900000000L);
        return "PAY_USER_" + number;
    }
}
