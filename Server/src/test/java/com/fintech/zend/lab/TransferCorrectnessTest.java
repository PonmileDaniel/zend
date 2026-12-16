package com.fintech.zend.lab;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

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
import jakarta.persistence.EntityManager;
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

    /**
     * Whole-table audit: for every successful transfer reference, the
     * outward total must equal the inward total. Any returned row is a
     * conservation violation (money created or destroyed).
     * Same query as experiments/sql/invariants.sql.
     */
    private static final String MONEY_CONSERVATION_SQL = """
            SELECT reference,
                   SUM(CASE WHEN direction = 'OUTWARD' THEN amount ELSE 0 END) AS total_out,
                   SUM(CASE WHEN direction = 'INWARD'  THEN amount ELSE 0 END) AS total_in
            FROM transactions
            WHERE transaction_type = 'TRANSFER' AND status = 'SUCCESS'
            GROUP BY reference
            HAVING SUM(CASE WHEN direction = 'OUTWARD' THEN amount ELSE 0 END)
                <> SUM(CASE WHEN direction = 'INWARD'  THEN amount ELSE 0 END)
            """;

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
                transactionRepository, entityManager.getEntityManager());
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

    @Test
    void insufficientFunds_rejectsTransferAndPersistsNothing() {
        User sender = createLabUser(
                "Lab", "Sender", "labsender",
                "sender@lab.test", "+10000000001",
                SENDER_ACCOUNT_NUMBER, new BigDecimal("100.00"));

        createLabUser(
                "Lab", "Recipient", "labrecipient",
                "recipient@lab.test", "+10000000002",
                RECIPIENT_ACCOUNT_NUMBER, new BigDecimal("10.00"));

        authenticateAs(sender);

        // Sender holds 100.00 and attempts 500.00 — must be rejected.
        assertThatThrownBy(() -> transferService.transfer(
                SENDER_ACCOUNT_NUMBER,
                RECIPIENT_ACCOUNT_NUMBER,
                new BigDecimal("500.00"),
                "Lab overdraft attempt",
                RAW_PIN))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Insufficient funds");

        entityManager.flush();
        entityManager.clear();

        BankAccount from = accountRepository
                .findByAccountNumber(SENDER_ACCOUNT_NUMBER).orElseThrow();
        BankAccount to = accountRepository
                .findByAccountNumber(RECIPIENT_ACCOUNT_NUMBER).orElseThrow();

        // A rejected transfer must leave the database completely untouched:
        // both balances unchanged and no transaction records persisted.
        assertThat(from.getBalance()).isEqualByComparingTo("100.00");
        assertThat(to.getBalance()).isEqualByComparingTo("10.00");
        assertThat(transactionRepository.findAll()).isEmpty();
    }

    @Test
    void selfTransfer_isRejectedAndPersistsNothing() {
        User sender = createLabUser(
                "Lab", "Sender", "labsender",
                "sender@lab.test", "+10000000001",
                SENDER_ACCOUNT_NUMBER, new BigDecimal("500.00"));

        authenticateAs(sender);

        // Sender targets their own account — must be rejected.
        assertThatThrownBy(() -> transferService.transfer(
                SENDER_ACCOUNT_NUMBER,
                SENDER_ACCOUNT_NUMBER,
                new BigDecimal("50.00"),
                "Lab self-transfer attempt",
                RAW_PIN))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Cannot transfer to the same account");

        entityManager.flush();
        entityManager.clear();

        BankAccount from = accountRepository
                .findByAccountNumber(SENDER_ACCOUNT_NUMBER).orElseThrow();

        // Balance unchanged, nothing persisted.
        assertThat(from.getBalance()).isEqualByComparingTo("500.00");
        assertThat(transactionRepository.findAll()).isEmpty();
    }

    @Test
    void moneyConservation_invariantHoldsAfterNormalTransfer() {
        User sender = createLabUser(
                "Lab", "Sender", "labsender",
                "sender@lab.test", "+10000000001",
                SENDER_ACCOUNT_NUMBER, new BigDecimal("500.00"));

        createLabUser(
                "Lab", "Recipient", "labrecipient",
                "recipient@lab.test", "+10000000002",
                RECIPIENT_ACCOUNT_NUMBER, new BigDecimal("100.00"));

        authenticateAs(sender);

        transferService.transfer(
                SENDER_ACCOUNT_NUMBER,
                RECIPIENT_ACCOUNT_NUMBER,
                new BigDecimal("200.00"),
                "Lab conservation transfer",
                RAW_PIN);

        entityManager.flush();
        entityManager.clear();

        // Whole-table audit: no reference may exist whose outward and
        // inward totals disagree.
        List<?> violations = entityManager.getEntityManager()
                .createNativeQuery(MONEY_CONSERVATION_SQL)
                .getResultList();

        assertThat(violations).isEmpty();
    }

    @Test
    void moneyConservation_checkDetectsAViolation() {
        // Negative control: plant a lopsided pair — 200.00 out but only
        // 150.00 in under one shared reference, as if money vanished.
        BankAccount a = new BankAccount("LAB-0003");
        BankAccount b = new BankAccount("LAB-0004");

        String brokenReference = "TXN-LAB-BROKEN";
        a.addTransaction("Lab broken outward", new BigDecimal("200.00"),
                TransactionType.TRANSFER, TransactionDirection.OUTWARD, brokenReference);
        b.addTransaction("Lab broken inward", new BigDecimal("150.00"),
                TransactionType.TRANSFER, TransactionDirection.INWARD, brokenReference);

        accountRepository.save(a);
        accountRepository.save(b);

        entityManager.flush();
        entityManager.clear();

        // The same audit query must now flag exactly the planted reference —
        // a check that cannot fail proves nothing.
        List<?> violations = entityManager.getEntityManager()
                .createNativeQuery(MONEY_CONSERVATION_SQL)
                .getResultList();

        assertThat(violations).hasSize(1);
        Object[] row = (Object[]) violations.get(0);
        assertThat(row[0]).isEqualTo(brokenReference);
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
