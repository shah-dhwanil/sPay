package com.itzdhwanil.spay.exception;

/**
 * Exception thrown when authentication fails due to incorrect credentials
 */
public class AuthenticationFailedException extends RuntimeException {
    
    public AuthenticationFailedException(String message) {
        super(message);
    }
    
    public AuthenticationFailedException() {
        super("Authentication failed: Invalid credentials");
    }
}