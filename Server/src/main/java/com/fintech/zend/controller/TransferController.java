
package com.fintech.zend.controller;

import java.util.List;
import java.util.Map;

import com.fintech.zend.dto.RecipientResponse;
import com.fintech.zend.dto.RecentAccountResponse;
import com.fintech.zend.dto.transfer.TransferApiResponse;
import com.fintech.zend.dto.transfer.TransferRequest;
import com.fintech.zend.exception.IdempotencyConflictException;
import com.fintech.zend.security.SecurityUtils;
import com.fintech.zend.security.SessionPrincipal;
import com.fintech.zend.service.TransferService;
import com.fintech.zend.service.TransferResult;
import com.fintech.zend.dto.transfer.TransferResponse;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/transfers")
public class TransferController {

        private final TransferService transferService;

        public TransferController(TransferService transferService) {
                this.transferService = transferService;
        }

        @GetMapping("/recipient")
        public ResponseEntity<RecipientResponse> getRecipient(
                        @RequestParam String accountNumber) {

                RecipientResponse recipient = transferService.findRecipient(accountNumber);

                return ResponseEntity.ok(recipient);
        }

        @GetMapping("/recent-accounts")
        public ResponseEntity<List<RecentAccountResponse>> getAccount() {

                return ResponseEntity.ok(
                                transferService.getRecentAccounts());
        }

        /**
         * Transfers money from the authenticated user's account.
         *
         * Requires an Idempotency-Key HTTP header.
         */
        @PostMapping("/transfer")
        public ResponseEntity<TransferApiResponse> transfer(
                        @RequestHeader("Idempotency-Key") String idempotencyKey,
                        @RequestBody TransferRequest request) {

                SessionPrincipal user = SecurityUtils.getCurrentUser();

                String fromAccount = user.getAccountNumber();

                TransferResult result = transferService.transfer(
                                fromAccount,
                                request.getTo(),
                                request.getAmount(),
                                request.getDescription(),
                                request.getPin(),
                                idempotencyKey);

                return ResponseEntity.ok()
                                .header("Idempotency-Replayed",
                                                Boolean.toString(result.replayed()))
                                .body(result.response());
        }
}
