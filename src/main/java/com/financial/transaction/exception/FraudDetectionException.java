package com.financial.transaction.exception;

@SuppressWarnings("serial")
public class FraudDetectionException extends RuntimeException {
    public FraudDetectionException(String message) {
        super(message);
    }
}