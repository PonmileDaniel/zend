package com.fintech.zend.service;

import com.fintech.zend.dto.transfer.TransferResponse;

public record TransferResult(TransferResponse response, boolean replayed) {
}
