package com.fintech.zend.dto.transfer;

public record TransferResponse(
        String message,
        String transactionReference,
        String status
) implements TransferApiResponse {
}
