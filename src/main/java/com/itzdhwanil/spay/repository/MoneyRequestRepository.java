package com.itzdhwanil.spay.repository;

import com.itzdhwanil.spay.entity.MoneyRequest;
import com.itzdhwanil.spay.enums.MoneyRequestStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.UUID;

@Repository
public interface MoneyRequestRepository extends JpaRepository<MoneyRequest, UUID> {
    
    Page<MoneyRequest> findByRequesterIdOrderByCreatedAtDesc(UUID requesterId, Pageable pageable);
    
    Page<MoneyRequest> findByRecipientIdOrderByCreatedAtDesc(UUID recipientId, Pageable pageable);
    
    Page<MoneyRequest> findByRecipientIdAndStatusOrderByCreatedAtDesc(UUID recipientId, MoneyRequestStatus status, Pageable pageable);
}
