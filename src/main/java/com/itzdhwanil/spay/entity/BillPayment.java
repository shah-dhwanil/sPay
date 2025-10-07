package com.itzdhwanil.spay.entity;

import com.itzdhwanil.spay.enums.BillCategory;
import com.itzdhwanil.spay.enums.BillPaymentStatus;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "bill_payments", indexes = {
        @Index(name = "idx_order_id", columnList = "order_id"),
        @Index(name = "idx_user_id", columnList = "user_id")
})
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BillPayment {
    
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;
    
    @Column(name = "order_id", nullable = false)
    private UUID orderId;
    
    @Column(name = "user_id", nullable = false)
    private UUID userId;
    
    @Column(name = "biller_name", nullable = false)
    private String billerName;
    
    @Enumerated(EnumType.STRING)
    @Column(name = "biller_category", nullable = false)
    private BillCategory billerCategory;
    
    @Column(name = "biller_id", nullable = false)
    private String billerId;
    
    @Column(name = "consumer_number", nullable = false)
    private String consumerNumber;
    
    @Column(name = "bill_amount", nullable = false, precision = 19, scale = 2)
    private BigDecimal billAmount;
    
    @Column(name = "due_date")
    private LocalDate dueDate;
    
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private BillPaymentStatus status;
    
    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;
    
    @Column(name = "paid_at")
    private LocalDateTime paidAt;
}
