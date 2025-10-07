package com.itzdhwanil.spay.service;

import com.itzdhwanil.spay.dto.*;
import com.itzdhwanil.spay.entity.MoneyRequest;
import com.itzdhwanil.spay.entity.Order;
import com.itzdhwanil.spay.entity.User;
import com.itzdhwanil.spay.enums.MoneyRequestStatus;
import com.itzdhwanil.spay.enums.OrderType;
import com.itzdhwanil.spay.enums.PaymentMethodType;
import com.itzdhwanil.spay.exception.ResourceNotFoundException;
import com.itzdhwanil.spay.repository.MoneyRequestRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class MoneyRequestService {

    private final MoneyRequestRepository moneyRequestRepository;
    private final UserService userService;
    private final WalletService walletService;
    private final OrderService orderService;

    @Transactional
    public MoneyRequestResponse createMoneyRequest(String requesterEmail, CreateMoneyRequestRequest request) {
        User requester = userService.findByEmail(requesterEmail);
        User recipient = userService.findByIdentifier(request.getRecipientIdentifier());

        MoneyRequest moneyRequest = MoneyRequest.builder()
                .requesterId(requester.getId())
                .recipientId(recipient.getId())
                .amount(request.getAmount())
                .currency("INR")
                .description(request.getDescription())
                .status(MoneyRequestStatus.PENDING)
                .dueDate(request.getDueDate())
                .build();

        moneyRequest = moneyRequestRepository.save(moneyRequest);

        return mapToResponse(moneyRequest, requester, recipient);
    }

    public Page<MoneyRequestResponse> getReceivedRequests(String email, Pageable pageable) {
        User user = userService.findByEmail(email);
        Page<MoneyRequest> requests = moneyRequestRepository.findByRecipientIdOrderByCreatedAtDesc(
                user.getId(), pageable);

        return requests.map(req -> {
            User requester = userService.findByIdentifier(req.getRequesterId().toString());
            User recipient = userService.findByIdentifier(req.getRecipientId().toString());
            return mapToResponse(req, requester, recipient);
        });
    }

    public Page<MoneyRequestResponse> getSentRequests(String email, Pageable pageable) {
        User user = userService.findByEmail(email);
        Page<MoneyRequest> requests = moneyRequestRepository.findByRequesterIdOrderByCreatedAtDesc(
                user.getId(), pageable);

        return requests.map(req -> {
            User requester = userService.findByIdentifier(req.getRequesterId().toString());
            User recipient = userService.findByIdentifier(req.getRecipientId().toString());
            return mapToResponse(req, requester, recipient);
        });
    }

    @Transactional
    public OrderResponse payMoneyRequest(String recipientEmail, UUID requestId) {
        User recipient = userService.findByEmail(recipientEmail);
        MoneyRequest moneyRequest = moneyRequestRepository.findById(requestId)
                .orElseThrow(() -> new ResourceNotFoundException("Money request not found"));

        if (!moneyRequest.getRecipientId().equals(recipient.getId())) {
            throw new IllegalArgumentException("You are not authorized to pay this request");
        }

        if (moneyRequest.getStatus() != MoneyRequestStatus.PENDING) {
            throw new IllegalArgumentException("Money request is not pending");
        }

        // Create order for this payment
        Map<String, Object> metadata = new HashMap<>();
        metadata.put("source", "money_request_payment");
        metadata.put("money_request_id", requestId.toString());
        metadata.put("requester_id", moneyRequest.getRequesterId().toString());

        String idempotencyKey = "money_request_" + requestId.toString();

        Order order = orderService.createOrder(
                recipient.getId(),
                OrderType.MONEY_REQUEST_PAYMENT,
                moneyRequest.getAmount(),
                PaymentMethodType.WALLET,
                idempotencyKey,
                metadata
        );

        try {
            // Transfer money from recipient to requester
            walletService.transfer(
                    recipient.getId(),
                    moneyRequest.getRequesterId(),
                    moneyRequest.getAmount(),
                    order.getId(),
                    "Payment for money request: " + moneyRequest.getDescription()
            );

            // Update money request status
            moneyRequest.setStatus(MoneyRequestStatus.PAID);
            moneyRequest.setPaidAt(LocalDateTime.now());
            moneyRequestRepository.save(moneyRequest);

            // Mark order as completed
            orderService.markOrderCompleted(order.getId());
            order.setStatus(com.itzdhwanil.spay.enums.OrderStatus.COMPLETED);
            order.setCompletedAt(LocalDateTime.now());

        } catch (Exception e) {
            orderService.markOrderFailed(order.getId(), e.getMessage());
            throw e;
        }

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

    @Transactional
    public void declineMoneyRequest(String recipientEmail, UUID requestId, DeclineMoneyRequestRequest request) {
        User recipient = userService.findByEmail(recipientEmail);
        MoneyRequest moneyRequest = moneyRequestRepository.findById(requestId)
                .orElseThrow(() -> new ResourceNotFoundException("Money request not found"));

        if (!moneyRequest.getRecipientId().equals(recipient.getId())) {
            throw new IllegalArgumentException("You are not authorized to decline this request");
        }

        if (moneyRequest.getStatus() != MoneyRequestStatus.PENDING) {
            throw new IllegalArgumentException("Money request is not pending");
        }

        moneyRequest.setStatus(MoneyRequestStatus.DECLINED);
        moneyRequest.setDeclinedReason(request.getReason());
        moneyRequestRepository.save(moneyRequest);
    }

    private MoneyRequestResponse mapToResponse(MoneyRequest request, User requester, User recipient) {
        return MoneyRequestResponse.builder()
                .id(request.getId())
                .requesterPaypalId(requester.getPaypalId())
                .recipientPaypalId(recipient.getPaypalId())
                .amount(request.getAmount())
                .currency(request.getCurrency())
                .description(request.getDescription())
                .status(request.getStatus())
                .dueDate(request.getDueDate())
                .createdAt(request.getCreatedAt())
                .paidAt(request.getPaidAt())
                .build();
    }
}
