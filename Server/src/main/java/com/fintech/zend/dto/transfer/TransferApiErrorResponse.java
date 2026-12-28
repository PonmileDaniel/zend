package com.fintech.zend.dto.transfer;

public record TransferApiErrorResponse (
    String message,
    String status
    
) implements TransferApiResponse {
}
