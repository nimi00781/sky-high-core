package com.skyhigh.core.api;

import com.skyhigh.core.exception.*;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;

import java.time.OffsetDateTime;
import java.util.HashMap;
import java.util.Map;

@ControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler({
            SeatNotAvailableException.class,
            SeatAlreadyHeldException.class,
            SeatAlreadyConfirmedException.class
    })
    public ResponseEntity<Map<String, Object>> handleSeatConflicts(RuntimeException ex) {
        return error(HttpStatus.CONFLICT, "SEAT_CONFLICT", ex.getMessage());
    }

    @ExceptionHandler(SeatHoldExpiredException.class)
    public ResponseEntity<Map<String, Object>> handleSeatHoldExpired(SeatHoldExpiredException ex) {
        return error(HttpStatus.GONE, "SEAT_HOLD_EXPIRED", ex.getMessage());
    }

    @ExceptionHandler(CheckInStateException.class)
    public ResponseEntity<Map<String, Object>> handleCheckInState(CheckInStateException ex) {
        return error(HttpStatus.BAD_REQUEST, "CHECKIN_STATE_INVALID", ex.getMessage());
    }

    @ExceptionHandler(PaymentRequiredException.class)
    public ResponseEntity<Map<String, Object>> handlePaymentRequired(PaymentRequiredException ex) {
        return error(HttpStatus.PAYMENT_REQUIRED, "PAYMENT_REQUIRED", ex.getMessage());
    }

    @ExceptionHandler(RateLimitExceededException.class)
    public ResponseEntity<Map<String, Object>> handleRateLimitExceeded(RateLimitExceededException ex) {
        return error(HttpStatus.TOO_MANY_REQUESTS, "RATE_LIMIT_EXCEEDED", ex.getMessage());
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Map<String, Object>> handleValidation(MethodArgumentNotValidException ex) {
        String message = ex.getBindingResult().getFieldErrors().stream()
                .findFirst()
                .map(err -> err.getField() + " " + err.getDefaultMessage())
                .orElse("Validation failed");
        return error(HttpStatus.BAD_REQUEST, "VALIDATION_ERROR", message);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<Map<String, Object>> handleGeneric(Exception ex) {
        return error(HttpStatus.INTERNAL_SERVER_ERROR, "INTERNAL_ERROR", "Unexpected error");
    }

    private ResponseEntity<Map<String, Object>> error(HttpStatus status, String code, String message) {
        Map<String, Object> body = new HashMap<>();
        body.put("timestamp", OffsetDateTime.now());
        body.put("status", status.value());
        body.put("errorCode", code);
        body.put("message", message);
        return ResponseEntity.status(status).body(body);
    }
}

