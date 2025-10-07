package com.itzdhwanil.spay.entity;

import com.itzdhwanil.spay.enums.PaymentMethodStatus;
import com.itzdhwanil.spay.enums.PaymentMethodType;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "payment_methods", indexes = {
        @Index(name = "idx_user_id", columnList = "user_id")
})
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PaymentMethod {
    
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;
    
    @Column(name = "user_id", nullable = false)
    private UUID userId;
    
    @Enumerated(EnumType.STRING)
    @Column(name = "method_type", nullable = false)
    private PaymentMethodType methodType;
    
    @Builder.Default
    @Column(name = "is_default", nullable = false)
    private Boolean isDefault = false;
    
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private PaymentMethodStatus status;
    
    @Column(name = "card_last_four", length = 4)
    private String cardLastFour;
    
    @Column(name = "card_brand", length = 50)
    private String cardBrand;
    
    @Column(name = "card_expiry_month")
    private Integer cardExpiryMonth;
    
    @Column(name = "card_expiry_year")
    private Integer cardExpiryYear;
    
    @Column(name = "bank_name")
    private String bankName;
    
    @Column(name = "account_number")
    private String accountNumber; // Should be encrypted
    
    @Column(name = "ifsc_code")
    private String ifscCode;
    
    @Column(name = "upi_id")
    private String upiId;
    
    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;
    
    @Column(name = "verified_at")
    private LocalDateTime verifiedAt;
}
