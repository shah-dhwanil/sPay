package com.itzdhwanil.spay.dto;

import com.itzdhwanil.spay.enums.AccountStatus;
import com.itzdhwanil.spay.enums.AccountType;
import com.itzdhwanil.spay.enums.KycStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UserProfileResponse {
    private String paypalId;
    private String email;
    private String phoneNumber;
    private String firstName;
    private String lastName;
    private AccountType accountType;
    private LocalDate dateOfBirth;
    private String businessName;
    private KycStatus kycStatus;
    private AccountStatus status;
    private Boolean emailVerified;
    private Boolean phoneVerified;
    private LocalDateTime createdAt;
}
