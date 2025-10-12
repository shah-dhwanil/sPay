package com.itzdhwanil.spay.exception;

/**
 * Exception thrown when a unique constraint is violated (duplicate spayId, email or phone number)
 */
public class DuplicateUserFoundException extends RuntimeException {
    
    private final String fieldName;
    private final String fieldValue;
    
    public DuplicateUserFoundException(String fieldName, String fieldValue) {
        super(fieldName + " already exists: " + fieldValue);
        this.fieldName = fieldName;
        this.fieldValue = fieldValue;
    }
    
    public String getFieldName() {
        return fieldName;
    }
    
    public String getFieldValue() {
        return fieldValue;
    }
}