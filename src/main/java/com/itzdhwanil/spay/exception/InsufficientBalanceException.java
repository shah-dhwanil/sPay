package com.itzdhwanil.spay.exception;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

@ResponseStatus(HttpStatus.BAD_REQUEST)
public class InsufficientBalanceException extends RuntimeException {

    public InsufficientBalanceException(Double requestedAmount, Double availableBalance) {
        super(String.format("Insufficient balance. Requested: %.2f, Available: %.2f", 
                requestedAmount, availableBalance));
    }

    public InsufficientBalanceException(String message) {
        super(message);
    }
}