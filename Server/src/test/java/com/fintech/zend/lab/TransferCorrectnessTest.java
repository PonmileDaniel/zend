package com.fintech.zend.lab;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import com.fintech.zend.model.BankAccount;
import com.fintech.zend.model.Transactions.Transaction;
import com.fintech.zend.model.Transactions.TransactionDirection;
import com.fintech.zend.model.Transactions.TransactionStatus;
import com.fintech.zend.model.Transactions.TransactionType;
import com.fintech.zend.model.User;
import com.fintech.zend.repository.BankAccountRepository;
import com.fintech.zend.repository.TransactionRepository;
import com.fintech.zend.repository.UserRepository;
import com.fintech.zend.security.SessionPrincipal;
import com.fintech.zend.service.TransferService;

/**
 * Phase 1 — financial correctness baseline.
 *
 * Verifies that a normal transfer preserves the core invariants:
 * exact debit, exact credit, and one pair of TRANSFER records
 * sharing a single reference (money neither created nor destroyed).
 *
 * Runs only against in-memory H2 with rollback; never touches the
 * development PostgreSQL database, Redis, or mail configuration.
 */
@DataJpaTest
class TransferCorrectnessTest {

    private static final String SENDER_ACCOUNT_NUMBER = "LAB-0001";
    private static final String RECIPIENT_ACCOUNT_NUMBER = "LAB-0002";
    private static final String RAW_PIN = "1234";

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private BankAccountRepository accountRepository;

    @Autowired
    private TransactionRepository transactionRepository;

    @Autowired
    private TestEntityManager entityManager;

    private final PasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

    private TransferService transferService;

    @BeforeEach
    void setUp() {
        transferService = new TransferService(
                userRepository,
                accountRepository,
                passwordEncoder,
                transactionRepository);
    }

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void normalTransfer_movesFundsExactlyAndRecordsBothSides() {
        User sender = createLabUser(
                "Lab", "Sender", "labsender",
                "sender@lab.test", "+10000000001",
                SENDER_ACCOUNT_NUMBER, new BigDecimal("500.00"));

        createLabUser(
                "Lab", "Recipient", "labrecipient",
                "recipient@lab.test", "+10000000002",
                RECIPIENT_ACCOUNT_NUMBER, new BigDecimal("100.00"));

        authenticateAs(sender);

        BigDecimal amount = new BigDecimal("200.00");
        transferService.transfer(
                SENDER_ACCOUNT_NUMBER,
                RECIPIENT_ACCOUNT_NUMBER,
                amount,
                "Lab baseline transfer",
                RAW_PIN);

        // Force everything through the database so we verify persisted
        // state, not just in-memory objects.
        entityManager.flush();
        entityManager.clear();

        BankAccount from = accountRepository
                .findByAccountNumber(SENDER_ACCOUNT_NUMBER).orElseThrow();
        BankAccount to = accountRepository
                .findByAccountNumber(RECIPIENT_ACCOUNT_NUMBER).orElseThrow();

        // Invariant 1+2: exact debit and exact credit.
        assertThat(from.getBalance()).isEqualByComparingTo("300.00");
        assertThat(to.getBalance()).isEqualByComparingTo("300.00");

        List<Transaction> transfers = transactionRepository.findAll().stream()
                .filter(t -> t.getTransactionType() == TransactionType.TRANSFER)
                .toList();

        // Invariant 3: exactly two transfer records, one shared reference.
        assertThat(transfers).hasSize(2);
        Set<String> references = transfers.stream()
                .map(Transaction::getReference)
                .collect(Collectors.toSet());
        assertThat(references).hasSize(1);

        Transaction outward = transfers.stream()
                .filter(t -> t.getDirection() == TransactionDirection.OUTWARD)
                .findFirst().orElseThrow();
        Transaction inward = transfers.stream()
                .filter(t -> t.getDirection() == TransactionDirection.INWARD)
                .findFirst().orElseThrow();

        // Invariant 4: correct sides, statuses, and conservation of money.
        assertThat(outward.getBankAccount().getId()).isEqualTo(from.getId());
        assertThat(inward.getBankAccount().getId()).isEqualTo(to.getId());
        assertThat(outward.getStatus()).isEqualTo(TransactionStatus.SUCCESS);
        assertThat(inward.getStatus()).isEqualTo(TransactionStatus.SUCCESS);
        assertThat(outward.getAmount()).isEqualByComparingTo(amount);
        assertThat(inward.getAmount()).isEqualByComparingTo(amount);
    }

    private User createLabUser(
            String firstName, String lastName, String username,
            String email, String phoneNumber,
            String accountNumber, BigDecimal startingBalance) {

        BankAccount account = new BankAccount(accountNumber);
        account.setBalance(startingBalance);

        User user = new User(
                firstName, lastName, username,
                phoneNumber, email,
                "unused-in-lab", account);
        user.setTransactionPin(passwordEncoder.encode(RAW_PIN));

        return userRepository.save(user);
    }

    private void authenticateAs(User user) {
        SessionPrincipal principal = new SessionPrincipal(
                user.getId(),
                user.getEmail(),
                user.getBankAccount().getAccountNumber());

        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(
                        principal, null, principal.getAuthorities()));
    }
}
