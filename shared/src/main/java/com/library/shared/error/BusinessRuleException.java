package com.library.shared.error;

/** Maps to 409. The message names the business rule that failed. */
public class BusinessRuleException extends RuntimeException {
    public BusinessRuleException(String message) {
        super(message);
    }
}
