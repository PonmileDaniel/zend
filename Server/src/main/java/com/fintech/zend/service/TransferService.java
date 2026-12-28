package com.fintech.zend.service;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.fasterxml.jackson.core.JsonProcessingException;

import com.fasterxml.jackson.databind.ObjectMapper;

import com.fintech.zend.dto.RecentAccountResponse;
import com.fintech.zend.dto.RecipientResponse;
import com.fintech.zend.model.BankAccount;
import com.fintech.zend.model.InsufficientFundsException;
import com.fintech.zend.model.Transactions.Transaction;
import com.fintech.zend.model.Transactions.TransactionDirection;
import com.fintech.zend.model.Transactions.TransactionStatus;
import com.fintech.zend.model.Transactions.TransactionType;
import com.fintech.zend.model.User;
import com.fintech.zend.repository.BankAccountRepository;
import com.fintech.zend.dto.transfer.TransferResponse;
import com.fintech.zend.model.idempotency.IdempotencyKey;
import com.fintech.zend.model.idempotency.IdempotencyStatus;
import com.fintech.zend.repository.IdempotencyKeyRepository;
import com.fintech.zend.repository.TransactionRepository;
import com.fintech.zend.repository.UserRepository;
import com.fintech.zend.security.SecurityUtils;
import com.fintech.zend.security.SessionPrincipal;
import com.fintech.zend.exception.IdempotencyConflictException;

import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
// import java.util.Objects;

@Service
public class TransferService {

        private final UserRepository userRepository;
        private final BankAccountRepository accountRepository;
        private final PasswordEncoder passwordEncoder;
        private final TransactionRepository transactionRepository;
        private final EntityManager entityManager;
        private final IdempotencyKeyRepository idempotencyKeyRepository;
        private final ObjectMapper objectMapper;

        public TransferService(UserRepository userRepository, BankAccountRepository accountRepository,
                        PasswordEncoder passwordEncoder, TransactionRepository transactionRepository,
                        EntityManager entityManager, IdempotencyKeyRepository idempotencyKeyRepository,
                        ObjectMapper objectMapper) {
                this.userRepository = userRepository;
                this.accountRepository = accountRepository;
                this.passwordEncoder = passwordEncoder;
                this.transactionRepository = transactionRepository;
                this.entityManager = entityManager;
                this.idempotencyKeyRepository = idempotencyKeyRepository;
                this.objectMapper = objectMapper;
        }

        public RecipientResponse findRecipient(String accountNumber) {

                long start = System.currentTimeMillis();

                System.out.println(
                                "LOOKING UP ACCOUNT: [" + accountNumber + "]");

                User user = userRepository
                                .findByBankAccount_AccountNumber(accountNumber)
                                .orElseThrow(() -> new RuntimeException(
                                                "Account not found: " + accountNumber));

                long end = System.currentTimeMillis();

                System.out.println(
                                "DATABASE LOOKUP TOOK: " + (end - start) + " ms");

                return new RecipientResponse(
                                user.getFirstName(),
                                user.getLastName());
        }

        /**
         * Transfer money from one account to another.
         * 
         * @param fromNum The account number to transfer from.
         * @param toNum   The account number to transfer to.
         * @param amount  The amount of money to transfer.
         * 
         * @throws SecurityException        If the user is not authorized to transfer
         *                                  from the given account.
         * @throws IllegalArgumentException If the sender or receiver account is not
         *                                  found, or if the sender and receiver are the
         *                                  same account.
         * @throws IllegalStateException    If the sender account does not have
         *                                  sufficient funds to make the transfer.
         */
        @Transactional
        public TransferResult transfer(String fromNum, String toNum, BigDecimal amount, String description,
                        String rawPin,
                        String idempotencyKey) {
                if (idempotencyKey == null || idempotencyKey.isBlank() || idempotencyKey.length() > 255) {
                        throw new IllegalArgumentException("A valid Idempotency key is required.");
                }
                SessionPrincipal user = SecurityUtils.getCurrentUser();

                if (!user.getAccountNumber().equals(fromNum)) {
                        throw new SecurityException("You are not authorized to transfer from this account");
                }

                User sender = userRepository.findByEmail(user.getEmail())
                                .orElseThrow(() -> new IllegalArgumentException("Sender record not found"));

                if (!sender.hasTransactionPin()) {
                        throw new IllegalStateException(
                                        "You must set up a 4-digit transaction PIN before making transfers.");
                }

                if (rawPin == null || !passwordEncoder.matches(rawPin, sender.getTransactionPin())) {
                        throw new IllegalArgumentException("Invalid transaction PIN.");
                }

                if (fromNum.equals(toNum)) {
                        throw new IllegalArgumentException("Cannot transfer to the same account");
                }

                // Generate request fingerprint
                String requestHash = generateRequestHash(
                                fromNum,
                                toNum,
                                amount,
                                description);
                Long userId = sender.getId();
                // Automaticaly register the idempotency key.
                int registered = idempotencyKeyRepository.registerKey(
                                userId,
                                idempotencyKey,
                                requestHash);

                // 8. If the key already exists, handle the duplicate.
                if (registered == 0) {
                        return handleDuplicateRequest(
                                        userId,
                                        idempotencyKey,
                                        requestHash);
                }
                if (registered != 1) {
                        throw new IllegalStateException("Unexpected idempotency registration result.");
                }

                // Acquire locks in a consistent order to reduce deadlock
                String firstAccountNumber = fromNum.compareTo(toNum) < 0 ? fromNum : toNum;
                String secondAccountNumber = fromNum.compareTo(toNum) < 0 ? toNum : fromNum;

                BankAccount firstAccount = accountRepository.findByAccountNumberForUpdate(firstAccountNumber)
                                .orElseThrow(() -> new IllegalArgumentException("Account not found"));
                BankAccount secondAccount = accountRepository.findByAccountNumberForUpdate(secondAccountNumber)
                                .orElseThrow(() -> new IllegalArgumentException("Account not found"));
                entityManager.refresh(firstAccount, LockModeType.PESSIMISTIC_WRITE);
                entityManager.refresh(secondAccount, LockModeType.PESSIMISTIC_WRITE);

                // Restore sender and receiver references
                BankAccount from = fromNum.equals(firstAccountNumber)
                                ? firstAccount
                                : secondAccount;

                BankAccount to = toNum.equals(firstAccountNumber)
                                ? firstAccount
                                : secondAccount;

                String reference = generateTransactionReference();
                try {
                        from.withdraw(amount, description, reference);

                        to.receiveTransfer(amount, description, reference);
                } catch (InsufficientFundsException e) {
                        throw new IllegalStateException(e.getMessage());
                }
                TransferResponse response = new TransferResponse(
                                "Transfer successful",
                                reference,
                                "SUCCESS");
                String responseBody = serializeResponse(response);
                int completed = idempotencyKeyRepository.completeKey(userId, idempotencyKey, responseBody, reference);
                if (completed != 1) {
                        throw new IllegalStateException("Failed to complete idempotency record.");
                }
                return new TransferResult(response, false);
        }

        @Transactional(readOnly = true)
        public List<RecentAccountResponse> getRecentAccounts() {

                SessionPrincipal currentUser = SecurityUtils.getCurrentUser();

                BankAccount senderAccount = accountRepository
                                .findByAccountNumber(currentUser.getAccountNumber())
                                .orElseThrow(() -> new IllegalArgumentException("Sender account not found"));

                List<RecentAccountResponse> recentAccounts = new ArrayList<>();
                Set<String> seenAccountNumbers = new HashSet<>();

                Page<Transaction> transactions = transactionRepository
                                .findByBankAccountAndDirectionAndTransactionTypeAndStatusOrderByTimestampDesc(
                                                senderAccount,
                                                TransactionDirection.OUTWARD,
                                                TransactionType.TRANSFER,
                                                TransactionStatus.SUCCESS,
                                                PageRequest.of(0, 50));

                for (Transaction transaction : transactions.getContent()) {

                        List<Transaction> matchingTransactions = transactionRepository.findByReferenceAndBankAccountNot(
                                        transaction.getReference(),
                                        senderAccount);

                        for (Transaction recipientTransaction : matchingTransactions) {

                                if (recipientTransaction.getDirection() != TransactionDirection.INWARD
                                                || recipientTransaction.getTransactionType() != TransactionType.TRANSFER
                                                || recipientTransaction.getStatus() != TransactionStatus.SUCCESS) {
                                        continue;
                                }

                                BankAccount recipientAccount = recipientTransaction.getBankAccount();
                                String accountNumber = recipientAccount.getAccountNumber();

                                if (!seenAccountNumbers.add(accountNumber)) {
                                        continue;
                                }

                                userRepository.findByBankAccount_AccountNumber(accountNumber)
                                                .ifPresent(recipient -> {
                                                        String name = (recipient.getFirstName() + " "
                                                                        + recipient.getLastName()).trim();

                                                        recentAccounts.add(
                                                                        new RecentAccountResponse(name, accountNumber));
                                                });

                                if (recentAccounts.size() == 3) {
                                        return recentAccounts;
                                }
                        }
                }

                return recentAccounts;
        }

        private String generateTransactionReference() {
                return "TXN-" + UUID.randomUUID().toString().replace("-", "").toUpperCase();
        }

        private String generateRequestHash(String fromNum,
                        String toNum,
                        BigDecimal amount,
                        String description) {
                try {
                        MessageDigest digest = MessageDigest.getInstance("SHA-256");
                        String normalizedAmount = amount == null ? null : amount.stripTrailingZeros().toPlainString();
                        String canonicalRequest = encodeField(fromNum) + encodeField(toNum)
                                        + encodeField(normalizedAmount) + encodeField(description);
                        byte[] hash = digest.digest(canonicalRequest.getBytes(StandardCharsets.UTF_8));
                        return HexFormat.of().formatHex(hash);

                } catch (NoSuchAlgorithmException e) {
                        throw new IllegalStateException(
                                        "SHA-256 algorithm unavailable", e);

                }

        }

        private String encodeField(String value) {
                if (value == null) {
                        return "-1:";
                }
                return value.length() + ":" + value;
        }

        private TransferResult handleDuplicateRequest(
                        Long userId,
                        String idempotencyKey,
                        String requestHash) {
                // Retrieve the existing idempotency record.
                IdempotencyKey existing = idempotencyKeyRepository
                                .findByUserIdAndIdempotencyKey(userId, idempotencyKey)
                                .orElseThrow(() -> new IllegalStateException(
                                                "Idempotency record not found after duplicate registration"));

                // Compare the incoming request with the original request.
                if (!MessageDigest.isEqual(
                                existing.getRequestHash().getBytes(StandardCharsets.UTF_8),
                                requestHash.getBytes(StandardCharsets.UTF_8))) {
                        throw new IdempotencyConflictException(
                                        "This idempotency key was already used with a different request.");
                }

                // A completed request can safely be replayed.
                if (existing.getStatus() == IdempotencyStatus.COMPLETED) {

                        if (existing.getResponseBody() == null) {
                                throw new IllegalStateException(
                                                "Completed idempotency record has no response body");
                        }

                        return new TransferResult(
                                        deserializeResponse(existing.getResponseBody()),
                                        true);
                }

                // Never execute a transfer again for an existing PROCESSING key.
                throw new IdempotencyConflictException(
                                "This transfer request is already being processed.");
        }

        private String serializeResponse(TransferResponse response) {
                try {
                        return objectMapper.writeValueAsString(response);
                } catch (JsonProcessingException e) {
                        throw new IllegalStateException(
                                        "Failed to serialize transfer response", e);

                }
        }

        private TransferResponse deserializeResponse(String responseBody) {
                try {
                        return objectMapper.readValue(responseBody, TransferResponse.class);
                } catch (JsonProcessingException e) {
                        throw new IllegalStateException(
                                        "Failed to deserialize stored transfer response", e);
                }

        }
}
