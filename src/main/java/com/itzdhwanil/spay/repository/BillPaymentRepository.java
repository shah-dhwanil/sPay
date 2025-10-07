package com.itzdhwanil.spay.repository;

import com.itzdhwanil.spay.entity.BillPayment;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.UUID;

@Repository
public interface BillPaymentRepository extends JpaRepository<BillPayment, UUID> {
    
    Page<BillPayment> findByUserIdOrderByCreatedAtDesc(UUID userId, Pageable pageable);
}
