package com.qanycom.networkchaos.api;

import com.qanycom.networkchaos.service.GatewayConflictException;
import com.qanycom.networkchaos.service.GatewayTimeoutException;
import com.qanycom.networkchaos.service.GatewayUnavailableException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingRequestHeaderException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(GatewayUnavailableException.class)
    ResponseEntity<ApiError> handleUnavailable(GatewayUnavailableException exception) {
        return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                .body(new ApiError("PAYMENT_TEMPORARILY_UNAVAILABLE", exception.getMessage(), true));
    }

    @ExceptionHandler(GatewayTimeoutException.class)
    ResponseEntity<ApiError> handleTimeout(GatewayTimeoutException exception) {
        return ResponseEntity.status(HttpStatus.GATEWAY_TIMEOUT)
                .body(new ApiError("PAYMENT_RESPONSE_TIMEOUT", exception.getMessage(), true));
    }

    @ExceptionHandler(GatewayConflictException.class)
    ResponseEntity<ApiError> handleConflict(GatewayConflictException exception) {
        return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(new ApiError("IDEMPOTENCY_CONFLICT", exception.getMessage(), false));
    }

    @ExceptionHandler({MethodArgumentNotValidException.class, MissingRequestHeaderException.class})
    ResponseEntity<ApiError> handleValidation(Exception exception) {
        return ResponseEntity.badRequest()
                .body(new ApiError("INVALID_REQUEST", "The checkout request is invalid", false));
    }
}
