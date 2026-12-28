package com.fintech.zend.exception;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import com.fintech.zend.dto.transfer.TransferApiErrorResponse;


@RestControllerAdvice
public class GlobalExceptionHandler {
    @ExceptionHandler(IdempotencyConflictException.class)
    public ResponseEntity<TransferApiErrorResponse> handleIdempotencyConflict(IdempotencyConflictException e) {
        return ResponseEntity.status(HttpStatus.CONFLICT).body(new TransferApiErrorResponse(
                        e.getMessage(),
                        "CONFLICT"
                ));
    }

    @ExceptionHandler(SecurityException.class)
    public ResponseEntity<TransferApiErrorResponse> handleSecurityException(SecurityException e) {
        return ResponseEntity.status(HttpStatus.FORBIDDEN).body(new TransferApiErrorResponse(e.getMessage(), "FORBIDDEN"));
    }

    @ExceptionHandler({IllegalArgumentException.class, IllegalStateException.class})
    public ResponseEntity<TransferApiErrorResponse> handleBadRequest(RuntimeException e) {
        return ResponseEntity.badRequest().body(new TransferApiErrorResponse(e.getMessage(), "FAILED"));
    }
}
