
package com.fintech.zend.service;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

import jakarta.persistence.EntityManager;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import com.fintech.zend.model.BankAccount;
import com.fintech.zend.model.User;
import com.fintech.zend.model.Transactions.Transaction;
import com.fintech.zend.model.Transactions.TransactionDirection;
import com.fintech.zend.model.Transactions.TransactionType;
import com.fintech.zend.repository.BankAccountRepository;
import com.fintech.zend.repository.TransactionRepository;
import com.fintech.zend.repository.UserRepository;
import com.fintech.zend.security.SessionPrincipal;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Testcontainers
@Import({
        TransferService.class,
        TransferConcurrencyIntegrationTest.TestConfig.class
})
@Transactional(propagation = Propagation.NOT_SUPPORTED)
class TransferConcurrencyIntegrationTest {

    private static final String SENDER_ACCOUNT = "ZEND-0001";
    private static final String RECIPIENT_ACCOUNT = "ZEND-0002";
    private static final String SENDER_EMAIL = "concurrency-sender@zend.test";
    private static final String RAW_PIN = "1234";

    private static final int CONCURRENT_REQUESTS = 10;

    private static final BigDecimal INITIAL_SENDER_BALANCE = new BigDecimal("500.00");

    private static final BigDecimal INITIAL_RECIPIENT_BALANCE = new BigDecimal("0.00");

    private static final BigDecimal TRANSFER_AMOUNT = new BigDecimal("100.00");

    @Container
    static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:16-alpine");

    @DynamicPropertySource
    static void configurePostgres(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", POSTGRES::getJdbcUrl);
        registry.add("spring.datasource.username", POSTGRES::getUsername);
        registry.add("spring.datasource.password", POSTGRES::getPassword);
        registry.add("spring.datasource.driver-class-name",
                POSTGRES::getDriverClassName);
        registry.add("spring.jpa.hibernate.ddl-auto", () -> "create-drop");
        registry.add(
                "spring.jpa.properties.hibernate.dialect",
                () -> "org.hibernate.dialect.PostgreSQLDialect");
    }

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private BankAccountRepository accountRepository;

    @Autowired
    private TransactionRepository transactionRepository;

    @Autowired
    private TransferService transferService;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private PlatformTransactionManager transactionManager;

    @Autowired
    private EntityManager entityManager;

    @Test
    void concurrentTransfers_doNotAllowSenderToSpendMoreThanAvailableBalance()
            throws Exception {

        /*
         * IMPORTANT:
         * This test itself is NOT wrapped in one transaction.
         * Each call to TransferService.transfer() must start its own
         * independent database transaction on its worker thread.
         */

        TransactionTemplate transactionTemplate = new TransactionTemplate(transactionManager);

        transactionTemplate.setPropagationBehavior(
                TransactionDefinition.PROPAGATION_REQUIRES_NEW);

        // ---------------------------------------------------------
        // 1. Create the sender and recipient in PostgreSQL.
        // ---------------------------------------------------------

        Long senderId = transactionTemplate.execute(status -> {

            BankAccount senderAccount = new BankAccount(SENDER_ACCOUNT);
            senderAccount.setBalance(INITIAL_SENDER_BALANCE);

            User sender = new User(
                    "Concurrency",
                    "Sender",
                    "concurrency_sender",
                    "+10000000001",
                    SENDER_EMAIL,
                    "unused-test-password",
                    senderAccount);

            sender.setTransactionPin(passwordEncoder.encode(RAW_PIN));

            userRepository.saveAndFlush(sender);

            BankAccount recipientAccount = new BankAccount(RECIPIENT_ACCOUNT);

            recipientAccount.setBalance(INITIAL_RECIPIENT_BALANCE);

            User recipient = new User(
                    "Concurrency",
                    "Recipient",
                    "concurrency_recipient",
                    "+10000000002",
                    "concurrency-recipient@zend.test",
                    "unused-test-password",
                    recipientAccount);

            recipient.setTransactionPin(passwordEncoder.encode(RAW_PIN));

            userRepository.saveAndFlush(recipient);

            return sender.getId();
        });

        SessionPrincipal senderPrincipal = new SessionPrincipal(
                senderId,
                SENDER_EMAIL,
                SENDER_ACCOUNT);

        System.out.println("\n");
        System.out.println("==================================================");
        System.out.println(" ZEND TRANSFER CONCURRENCY INTEGRATION TEST");
        System.out.println("==================================================");
        System.out.println("Database: PostgreSQL Testcontainer");
        System.out.println("Concurrent transfer requests: " + CONCURRENT_REQUESTS);
        System.out.println("Sender starting balance: ₦" + INITIAL_SENDER_BALANCE);
        System.out.println("Recipient starting balance: ₦" + INITIAL_RECIPIENT_BALANCE);
        System.out.println("Amount per transfer: ₦" + TRANSFER_AMOUNT);
        System.out.println("Total amount requested: ₦"
                + TRANSFER_AMOUNT.multiply(BigDecimal.valueOf(CONCURRENT_REQUESTS)));
        System.out.println("==================================================");

        // ---------------------------------------------------------
        // 2. Prepare all workers and release them simultaneously.
        // ---------------------------------------------------------

        ExecutorService executor = Executors.newFixedThreadPool(CONCURRENT_REQUESTS);

        CountDownLatch ready = new CountDownLatch(CONCURRENT_REQUESTS);
        CountDownLatch start = new CountDownLatch(1);

        List<Future<TransferOutcome>> futures = new ArrayList<>();

        try {

            for (int i = 1; i <= CONCURRENT_REQUESTS; i++) {

                final int workerId = i;

                Future<TransferOutcome> future = executor.submit(() -> {

                    // SecurityContext is thread-local.
                    // Every worker must authenticate independently.
                    SecurityContext context = SecurityContextHolder.createEmptyContext();

                    context.setAuthentication(
                            new UsernamePasswordAuthenticationToken(
                                    senderPrincipal,
                                    null,
                                    senderPrincipal.getAuthorities()));

                    SecurityContextHolder.setContext(context);

                    ready.countDown();

                    try {

                        // Wait until every worker is ready.
                        if (!start.await(15, TimeUnit.SECONDS)) {
                            return new TransferOutcome(
                                    workerId,
                                    false,
                                    "Worker timed out waiting for start signal");
                        }

                        transferService.transfer(
                                SENDER_ACCOUNT,
                                RECIPIENT_ACCOUNT,
                                TRANSFER_AMOUNT,
                                "Concurrent integration test - worker " + workerId,
                                RAW_PIN);

                        return new TransferOutcome(
                                workerId,
                                true,
                                "Transfer completed");

                    } catch (InterruptedException exception) {

                        Thread.currentThread().interrupt();

                        return new TransferOutcome(
                                workerId,
                                false,
                                "Worker interrupted");

                    } catch (Exception exception) {

                        return new TransferOutcome(
                                workerId,
                                false,
                                exception.getClass().getSimpleName()
                                        + ": " + exception.getMessage());

                    } finally {

                        SecurityContextHolder.clearContext();
                    }
                });

                futures.add(future);
            }

            // Make sure all ten threads have reached the start gate.
            boolean allWorkersReady = ready.await(20, TimeUnit.SECONDS);

            assertThat(allWorkersReady)
                    .as("All concurrent workers should be ready")
                    .isTrue();

            System.out.println("\nAll " + CONCURRENT_REQUESTS
                    + " workers are ready.");

            System.out.println("Releasing all transfer requests now...\n");

            // All workers are released together.
            start.countDown();

            // -----------------------------------------------------
            // 3. Collect the result from every transfer request.
            // -----------------------------------------------------

            List<TransferOutcome> outcomes = new ArrayList<>();

            for (Future<TransferOutcome> future : futures) {
                outcomes.add(future.get(60, TimeUnit.SECONDS));
            }

            int successfulTransfers = (int) outcomes.stream()
                    .filter(TransferOutcome::success)
                    .count();

            int failedTransfers = CONCURRENT_REQUESTS - successfulTransfers;

            System.out.println("--------------- WORKER RESULTS ----------------");

            for (TransferOutcome outcome : outcomes) {

                String result = outcome.success() ? "SUCCESS" : "FAILED";

                System.out.println(
                        "Worker " + outcome.workerId()
                                + " | " + result
                                + " | " + outcome.message());
            }

            System.out.println("------------------------------------------------");
            System.out.println("Successful transfers: " + successfulTransfers);
            System.out.println("Failed transfers: " + failedTransfers);

            // -----------------------------------------------------
            // 4. Read the final persisted database state.
            // -----------------------------------------------------

            transactionTemplate.executeWithoutResult(status -> {

                entityManager.clear();

                BankAccount sender = accountRepository
                        .findByAccountNumber(SENDER_ACCOUNT)
                        .orElseThrow();

                BankAccount recipient = accountRepository
                        .findByAccountNumber(RECIPIENT_ACCOUNT)
                        .orElseThrow();

                List<Transaction> transfers = transactionRepository.findAll()
                        .stream()
                        .filter(transaction -> transaction.getTransactionType() == TransactionType.TRANSFER)
                        .toList();

                BigDecimal senderFinalBalance = sender.getBalance();
                BigDecimal recipientFinalBalance = recipient.getBalance();

                System.out.println("\n--------------- DATABASE RESULTS ----------------");

                System.out.println("Sender final balance: ₦" + senderFinalBalance);
                System.out.println("Recipient final balance: ₦" + recipientFinalBalance);
                System.out.println("Persisted transfer records: " + transfers.size());

                System.out.println("\nExpected sender balance: ₦0.00");
                System.out.println("Expected recipient balance: ₦500.00");
                System.out.println("Expected transaction records: 10");

                // -------------------------------------------------
                // 5. Verify the financial invariants.
                // -------------------------------------------------

                assertThat(successfulTransfers).isEqualTo(5);
                assertThat(failedTransfers).isEqualTo(5);

                assertThat(senderFinalBalance)
                        .isEqualByComparingTo("0.00");

                assertThat(recipientFinalBalance)
                        .isEqualByComparingTo("500.00");

                assertThat(senderFinalBalance.add(recipientFinalBalance))
                        .isEqualByComparingTo("500.00");

                assertThat(senderFinalBalance)
                        .isGreaterThanOrEqualTo(BigDecimal.ZERO);

                assertThat(transfers).hasSize(10);

                // Every successful transfer must have exactly two
                // records sharing the same reference:
                // one OUTWARD and one INWARD.
                Map<String, List<Transaction>> transactionsByReference = transfers.stream().collect(
                        Collectors.groupingBy(Transaction::getReference));

                assertThat(transactionsByReference).hasSize(5);

                for (Map.Entry<String, List<Transaction>> entry : transactionsByReference.entrySet()) {

                    List<Transaction> pair = entry.getValue();

                    assertThat(pair).hasSize(2);

                    List<Transaction> outward = pair.stream()
                            .filter(transaction -> transaction.getDirection() == TransactionDirection.OUTWARD)
                            .toList();

                    List<Transaction> inward = pair.stream()
                            .filter(transaction -> transaction.getDirection() == TransactionDirection.INWARD)
                            .toList();

                    assertThat(outward).hasSize(1);
                    assertThat(inward).hasSize(1);

                    assertThat(outward.get(0).getAmount())
                            .isEqualByComparingTo(TRANSFER_AMOUNT);

                    assertThat(inward.get(0).getAmount())
                            .isEqualByComparingTo(TRANSFER_AMOUNT);

                    assertThat(outward.get(0).getAmount())
                            .isEqualByComparingTo(inward.get(0).getAmount());

                    System.out.println(
                            "Reference: " + entry.getKey()
                                    + " | OUTWARD: ₦" + outward.get(0).getAmount()
                                    + " | INWARD: ₦" + inward.get(0).getAmount()
                                    + " | MATCHED");
                }

                System.out.println("\nMoney conservation: VERIFIED");
                System.out.println("Negative sender balance: NOT DETECTED");
                System.out.println("Unmatched transfer records: NOT DETECTED");

                System.out.println("\n==================================================");
                System.out.println(" ALL CONCURRENCY ASSERTIONS PASSED");
                System.out.println("==================================================");
            });

        } finally {

            // Always release waiting workers, even if an assertion fails.
            start.countDown();

            executor.shutdownNow();

            executor.awaitTermination(10, TimeUnit.SECONDS);
        }
    }

    private record TransferOutcome(
            int workerId,
            boolean success,
            String message) {
    }

    @TestConfiguration
    static class TestConfig {

        @Bean
        PasswordEncoder passwordEncoder() {
            return new BCryptPasswordEncoder();
        }
    }
}
