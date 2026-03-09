package com.skyhigh.core.exception;

public class SeatAlreadyConfirmedException extends RuntimeException {
    public SeatAlreadyConfirmedException(String message) {
        super(message);
    }
}

