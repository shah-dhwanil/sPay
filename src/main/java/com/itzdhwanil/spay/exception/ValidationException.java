package com.itzdhwanil.spay.exception;

/**
 * Exception thrown when input validation fails
 */
public class ValidationException extends RuntimeException {
    
    private final String fieldName;
    
    public ValidationException(String message, String fieldName) {
        super(message);
        this.fieldName = fieldName;
    }
    
    public ValidationException(String message) {
        super(message);
        this.fieldName = null;
    }
    
    public String getFieldName() {
        return fieldName;
    }
}