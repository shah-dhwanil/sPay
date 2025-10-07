package com.itzdhwanil.spay.repository;

import com.itzdhwanil.spay.entity.PaymentMethod;
import com.itzdhwanil.spay.enums.PaymentMethodStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface PaymentMethodRepository extends JpaRepository<PaymentMethod, UUID> {
    
    List<PaymentMethod> findByUserIdAndStatus(UUID userId, PaymentMethodStatus status);
    
    Optional<PaymentMethod> findByUserIdAndIsDefaultTrue(UUID userId);
    
    List<PaymentMethod> findByUserId(UUID userId);
}
