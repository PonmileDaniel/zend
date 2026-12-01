package com.fintech.zend.dto.transaction;

import java.math.BigDecimal;
import java.time.Instant;

public class TransactionResponse {

    private final String description;
    private final BigDecimal amount;
    private final String transactionType;
    private final String direction;
    private final String status;
    private final Instant timestamp;
    private final String reference;
    private final String name;

    public TransactionResponse(
            String reference,
            String description,
            BigDecimal amount,
            String transactionType,
            String direction,
            String status,
            Instant timestamp, String name) {

        this.reference = reference;
        this.description = description;
        this.amount = amount;
        this.transactionType = transactionType;
        this.direction = direction;
        this.status = status;
        this.timestamp = timestamp;
        this.name = name;
    }

    public String getReference() {
        return reference;
    }

    public String getDescription() {
        return description;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public String getTransactionType() {
        return transactionType;
    }

    public String getDirection() {
        return direction;
    }

    public String getStatus() {
        return status;
    }

    public Instant getTimestamp() {
        return timestamp;
    }

    public String getName() {
        return name;
    } 
}