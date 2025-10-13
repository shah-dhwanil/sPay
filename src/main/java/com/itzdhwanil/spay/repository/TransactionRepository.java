package com.itzdhwanil.spay.repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.itzdhwanil.spay.entity.Transaction;
import com.itzdhwanil.spay.entity.User;

@Repository
public interface TransactionRepository extends JpaRepository<Transaction, UUID> {
    
    /**
     * Find all transactions where the user is the payer (sent money)
     * 
     * @param payer the User who sent the money
     * @param pageable pagination information
     * @return a page of transactions
     */
    Page<Transaction> findByPayer(User payer, Pageable pageable);
    
    /**
     * Find all transactions where the user is the payee (received money)
     * 
     * @param payee the User who received the money
     * @param pageable pagination information
     * @return a page of transactions
     */
    Page<Transaction> findByPayee(User payee, Pageable pageable);
    
    /**
     * Get complete transaction history for a user (both sent and received)
     * This method returns all transactions where the user is either the payer or payee
     * 
     * @param userId the UUID of the user
     * @param pageable pagination information
     * @return a page of transactions sorted by creation date (newest first)
     */
    @Query("SELECT t FROM Transaction t WHERE t.payer.id = :userId OR t.payee.id = :userId ORDER BY t.createdAt DESC")
    Page<Transaction> findTransactionHistoryByUserId(@Param("userId") UUID userId, Pageable pageable);
    
    /**
     * Get complete transaction history for a user (both sent and received) as a list
     * 
     * @param userId the UUID of the user
     * @return a list of all transactions for the user
     */
    @Query("SELECT t FROM Transaction t WHERE t.payer.id = :userId OR t.payee.id = :userId ORDER BY t.createdAt DESC")
    List<Transaction> findAllTransactionsByUserId(@Param("userId") UUID userId);
    
    /**
     * Get transaction history within a date range
     * 
     * @param userId the UUID of the user
     * @param startDate the start date
     * @param endDate the end date
     * @param pageable pagination information
     * @return a page of transactions within the date range
     */
    @Query("SELECT t FROM Transaction t WHERE (t.payer.id = :userId OR t.payee.id = :userId) " +
           "AND t.createdAt BETWEEN :startDate AND :endDate ORDER BY t.createdAt DESC")
    Page<Transaction> findTransactionHistoryByUserIdAndDateRange(
            @Param("userId") UUID userId,
            @Param("startDate") LocalDateTime startDate,
            @Param("endDate") LocalDateTime endDate,
            Pageable pageable);
    
    /**
     * Count total transactions for a user
     * 
     * @param userId the UUID of the user
     * @return the total number of transactions
     */
    @Query("SELECT COUNT(t) FROM Transaction t WHERE t.payer.id = :userId OR t.payee.id = :userId")
    Long countTransactionsByUserId(@Param("userId") UUID userId);
    
    /**
     * Find transactions between two specific users
     * 
     * @param userId1 the first user's UUID
     * @param userId2 the second user's UUID
     * @param pageable pagination information
     * @return a page of transactions between the two users
     */
    @Query("SELECT t FROM Transaction t WHERE " +
           "(t.payer.id = :userId1 AND t.payee.id = :userId2) OR " +
           "(t.payer.id = :userId2 AND t.payee.id = :userId1) " +
           "ORDER BY t.createdAt DESC")
    Page<Transaction> findTransactionsBetweenUsers(
            @Param("userId1") UUID userId1,
            @Param("userId2") UUID userId2,
            Pageable pageable);
    
    /**
     * Find transactions by amount range for a user
     * 
     * @param userId the UUID of the user
     * @param minAmount the minimum amount
     * @param maxAmount the maximum amount
     * @param pageable pagination information
     * @return a page of transactions within the amount range
     */
    @Query("SELECT t FROM Transaction t WHERE (t.payer.id = :userId OR t.payee.id = :userId) " +
           "AND t.amount BETWEEN :minAmount AND :maxAmount ORDER BY t.createdAt DESC")
    Page<Transaction> findTransactionsByUserIdAndAmountRange(
            @Param("userId") UUID userId,
            @Param("minAmount") Double minAmount,
            @Param("maxAmount") Double maxAmount,
            Pageable pageable);
}
