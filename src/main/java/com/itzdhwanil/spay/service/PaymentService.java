package com.itzdhwanil.spay.service;

import com.itzdhwanil.spay.dto.*;
import com.itzdhwanil.spay.entity.BillPayment;
import com.itzdhwanil.spay.entity.Order;
import com.itzdhwanil.spay.entity.User;
import com.itzdhwanil.spay.enums.*;
import com.itzdhwanil.spay.exception.TransactionLimitExceededException;
import com.itzdhwanil.spay.repository.BillPaymentRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class PaymentService {

    private final OrderService orderService;
    private final WalletService walletService;
    private final UserService userService;
    private final BillPaymentRepository billPaymentRepository;

    // Transaction limits
    private static final BigDecimal INDIVIDUAL_MAX_TRANSACTION = new BigDecimal("25000");
    private static final BigDecimal BUSINESS_MAX_TRANSACTION = new BigDecimal("200000");
    private static final BigDecimal MIN_ADD_MONEY = new BigDecimal("100");
    private static final BigDecimal MIN_WITHDRAW = new BigDecimal("500");

    @Transactional
    public OrderResponse addMoney(String email, AddMoneyRequest request) {
        User user = userService.findByEmail(email);
        
        // Validate minimum amount
        if (request.getAmount().compareTo(MIN_ADD_MONEY) < 0) {
            throw new IllegalArgumentException("Minimum add money amount is " + MIN_ADD_MONEY);
        }

        // Check transaction limits
        validateTransactionLimit(user, request.getAmount());

        String idempotencyKey = request.getIdempotencyKey() != null ? 
                request.getIdempotencyKey() : UUID.randomUUID().toString();

        Map<String, Object> metadata = new HashMap<>();
        metadata.put("source", "add_money");
        metadata.put("payment_method", request.getPaymentMethod().name());

        // Create order
        Order order = orderService.createOrder(
                user.getId(),
                OrderType.ADD_MONEY,
                request.getAmount(),
                request.getPaymentMethod(),
                idempotencyKey,
                metadata
        );

        // Simulate payment gateway processing
        // In real scenario, this would integrate with payment gateway
        try {
            // Credit wallet
            walletService.creditWallet(
                    user.getId(),
                    request.getAmount(),
                    order.getId(),
                    "Added money via " + request.getPaymentMethod()
            );

            // Mark order as completed
            orderService.markOrderCompleted(order.getId());
            order.setStatus(OrderStatus.COMPLETED);
            order.setCompletedAt(LocalDateTime.now());

        } catch (Exception e) {
            orderService.markOrderFailed(order.getId(), e.getMessage());
            throw e;
        }

        return mapToOrderResponse(order);
    }

    @Transactional
    public OrderResponse withdraw(String email, WithdrawRequest request) {
        User user = userService.findByEmail(email);

        // Validate minimum amount
        if (request.getAmount().compareTo(MIN_WITHDRAW) < 0) {
            throw new IllegalArgumentException("Minimum withdrawal amount is " + MIN_WITHDRAW);
        }

        String idempotencyKey = request.getIdempotencyKey() != null ? 
                request.getIdempotencyKey() : UUID.randomUUID().toString();

        Map<String, Object> metadata = new HashMap<>();
        metadata.put("source", "withdrawal");
        metadata.put("payment_method_id", request.getPaymentMethodId().toString());

        // Create order
        Order order = orderService.createOrder(
                user.getId(),
                OrderType.WITHDRAW,
                request.getAmount(),
                PaymentMethodType.BANK_ACCOUNT,
                idempotencyKey,
                metadata
        );

        try {
            // Debit from wallet (includes withdrawal fee)
            BigDecimal totalAmount = request.getAmount().add(new BigDecimal("10")); // ₹10 fee
            walletService.debitWallet(
                    user.getId(),
                    totalAmount,
                    order.getId(),
                    "Withdrawal to bank account"
            );

            // Mark order as completed
            orderService.markOrderCompleted(order.getId());
            order.setStatus(OrderStatus.COMPLETED);
            order.setCompletedAt(LocalDateTime.now());

        } catch (Exception e) {
            orderService.markOrderFailed(order.getId(), e.getMessage());
            throw e;
        }

        return mapToOrderResponse(order);
    }

    @Transactional
    public OrderResponse sendMoney(String senderEmail, SendMoneyRequest request) {
        User sender = userService.findByEmail(senderEmail);
        User recipient = userService.findByIdentifier(request.getRecipientIdentifier());

        // Check transaction limits
        validateTransactionLimit(sender, request.getAmount());

        String idempotencyKey = request.getIdempotencyKey() != null ? 
                request.getIdempotencyKey() : UUID.randomUUID().toString();

        Map<String, Object> metadata = new HashMap<>();
        metadata.put("source", "send_money");
        metadata.put("recipient_id", recipient.getId().toString());
        metadata.put("description", request.getDescription());

        // Create order
        Order order = orderService.createOrder(
                sender.getId(),
                OrderType.SEND_MONEY,
                request.getAmount(),
                PaymentMethodType.WALLET,
                idempotencyKey,
                metadata
        );

        try {
            // Transfer money
            walletService.transfer(
                    sender.getId(),
                    recipient.getId(),
                    request.getAmount(),
                    order.getId(),
                    request.getDescription() != null ? request.getDescription() : "Money transfer"
            );

            // Mark order as completed
            orderService.markOrderCompleted(order.getId());
            order.setStatus(OrderStatus.COMPLETED);
            order.setCompletedAt(LocalDateTime.now());

        } catch (Exception e) {
            orderService.markOrderFailed(order.getId(), e.getMessage());
            throw e;
        }

        return mapToOrderResponse(order);
    }

    @Transactional
    public OrderResponse payBill(String email, BillPaymentRequest request) {
        User user = userService.findByEmail(email);

        String idempotencyKey = request.getIdempotencyKey() != null ? 
                request.getIdempotencyKey() : UUID.randomUUID().toString();

        Map<String, Object> metadata = new HashMap<>();
        metadata.put("source", "bill_payment");
        metadata.put("biller_name", request.getBillerName());
        metadata.put("biller_category", request.getBillerCategory().name());
        metadata.put("consumer_number", request.getConsumerNumber());

        // Calculate total with convenience fee if not using wallet
        BigDecimal totalAmount = request.getBillAmount();
        if (request.getPaymentMethod() != PaymentMethodType.WALLET) {
            BigDecimal fee = request.getBillAmount().multiply(new BigDecimal("0.01")); // 1% fee
            totalAmount = totalAmount.add(fee);
        }

        // Create order
        Order order = orderService.createOrder(
                user.getId(),
                OrderType.BILL_PAYMENT,
                totalAmount,
                request.getPaymentMethod(),
                idempotencyKey,
                metadata
        );

        try {
            // Create bill payment record
            BillPayment billPayment = BillPayment.builder()
                    .orderId(order.getId())
                    .userId(user.getId())
                    .billerName(request.getBillerName())
                    .billerCategory(request.getBillerCategory())
                    .billerId(request.getBillerId())
                    .consumerNumber(request.getConsumerNumber())
                    .billAmount(request.getBillAmount())
                    .dueDate(request.getDueDate())
                    .status(BillPaymentStatus.PENDING)
                    .build();
            billPaymentRepository.save(billPayment);

            // Debit from wallet if payment method is wallet
            if (request.getPaymentMethod() == PaymentMethodType.WALLET) {
                walletService.debitWallet(
                        user.getId(),
                        totalAmount,
                        order.getId(),
                        "Bill payment: " + request.getBillerName()
                );
            }

            // Update bill payment status
            billPayment.setStatus(BillPaymentStatus.PAID);
            billPayment.setPaidAt(LocalDateTime.now());
            billPaymentRepository.save(billPayment);

            // Mark order as completed
            orderService.markOrderCompleted(order.getId());
            order.setStatus(OrderStatus.COMPLETED);
            order.setCompletedAt(LocalDateTime.now());

        } catch (Exception e) {
            orderService.markOrderFailed(order.getId(), e.getMessage());
            throw e;
        }

        return mapToOrderResponse(order);
    }

    private void validateTransactionLimit(User user, BigDecimal amount) {
        BigDecimal limit = user.getAccountType() == AccountType.INDIVIDUAL ? 
                INDIVIDUAL_MAX_TRANSACTION : BUSINESS_MAX_TRANSACTION;
        
        if (amount.compareTo(limit) > 0) {
            throw new TransactionLimitExceededException(
                    "Transaction amount exceeds limit of " + limit);
        }
    }

    private OrderResponse mapToOrderResponse(Order order) {
        return OrderResponse.builder()
                .id(order.getId())
                .orderType(order.getOrderType().name())
                .amount(order.getAmount())
                .currency(order.getCurrency())
                .status(order.getStatus())
                .paymentMethod(order.getPaymentMethod() != null ? order.getPaymentMethod().name() : null)
                .createdAt(order.getCreatedAt())
                .completedAt(order.getCompletedAt())
                .build();
    }
}
