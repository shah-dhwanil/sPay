package com.itzdhwanil.spay.service;

import com.itzdhwanil.spay.entity.Order;
import com.itzdhwanil.spay.enums.OrderStatus;
import com.itzdhwanil.spay.enums.OrderType;
import com.itzdhwanil.spay.enums.PaymentMethodType;
import com.itzdhwanil.spay.exception.DuplicateTransactionException;
import com.itzdhwanil.spay.repository.OrderRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class OrderService {

    private final OrderRepository orderRepository;

    @Transactional
    public Order createOrder(UUID userId, OrderType orderType, BigDecimal amount, 
                            PaymentMethodType paymentMethod, String idempotencyKey, 
                            Map<String, Object> metadata) {
        // Check for duplicate order
        Optional<Order> existingOrder = orderRepository.findByIdempotencyKey(idempotencyKey);
        if (existingOrder.isPresent()) {
            Order order = existingOrder.get();
            if (order.getStatus() == OrderStatus.COMPLETED) {
                throw new DuplicateTransactionException("Transaction already completed");
            }
            // Return existing order if it's not completed (idempotent)
            return order;
        }

        Order order = Order.builder()
                .userId(userId)
                .orderType(orderType)
                .amount(amount)
                .currency("INR")
                .status(OrderStatus.PENDING)
                .paymentMethod(paymentMethod)
                .idempotencyKey(idempotencyKey)
                .metadata(metadata)
                .retryCount(0)
                .build();

        return orderRepository.save(order);
    }

    @Transactional
    public void updateOrderStatus(UUID orderId, OrderStatus status, String failureReason) {
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new RuntimeException("Order not found"));
        
        order.setStatus(status);
        if (status == OrderStatus.COMPLETED) {
            order.setCompletedAt(LocalDateTime.now());
        }
        if (failureReason != null) {
            order.setFailureReason(failureReason);
        }
        
        orderRepository.save(order);
    }

    @Transactional
    public void markOrderCompleted(UUID orderId) {
        updateOrderStatus(orderId, OrderStatus.COMPLETED, null);
    }

    @Transactional
    public void markOrderFailed(UUID orderId, String reason) {
        updateOrderStatus(orderId, OrderStatus.FAILED, reason);
    }

    public Order getOrder(UUID orderId) {
        return orderRepository.findById(orderId)
                .orElseThrow(() -> new RuntimeException("Order not found"));
    }
}
