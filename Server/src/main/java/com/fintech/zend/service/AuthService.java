package com.fintech.zend.service;

import java.security.SecureRandom;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import java.math.BigDecimal;
import java.time.LocalDateTime;

import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.stereotype.Service;

import com.fintech.zend.config.CustomUserDetails;
import com.fintech.zend.dto.login.LoginRequest;
import com.fintech.zend.dto.login.LoginResponse;
import com.fintech.zend.dto.signup.SignupRequest;
import com.fintech.zend.dto.signup.SignupResponse;
import com.fintech.zend.model.BankAccount;
import com.fintech.zend.model.User;
import com.fintech.zend.repository.BankAccountRepository;
import com.fintech.zend.repository.UserRepository;
import com.fintech.zend.security.SessionPrincipal;
import com.fintech.zend.model.welcome.WelcomeCredit;
import com.fintech.zend.repository.WelcomeCreditRepository;

import jakarta.servlet.http.HttpServletRequest;

@Service
public class AuthService {

    private final CustomUserDetailsService customUserDetailsService;
    private final UserRepository userRepository;
    private final BankAccountRepository accountRepository;
    private final BCryptPasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final SecureRandom random = new SecureRandom();
    private final StringRedisTemplate redisTemplate;
    private final WelcomeCreditRepository welcomeCreditRepository;
    private final EmailService emailService;

    public AuthService(UserRepository userRepository, BankAccountRepository accountRepository,
            BCryptPasswordEncoder passwordEncoder, AuthenticationManager authenticationManager,
            StringRedisTemplate redisTemplate, EmailService emailService,
            CustomUserDetailsService customUserDetailsService, WelcomeCreditRepository welcomeCreditRepository) {
        this.userRepository = userRepository;
        this.accountRepository = accountRepository;
        this.passwordEncoder = passwordEncoder;
        this.authenticationManager = authenticationManager;
        this.redisTemplate = redisTemplate;
        this.emailService = emailService;
        this.customUserDetailsService = customUserDetailsService;
        this.welcomeCreditRepository = welcomeCreditRepository;
    }

    /**
     * Registers a new user account.
     * 
     * @param request the details of the user to be created
     * @return a response containing the username and account number of the created
     *         user, or an error message if the creation failed
     * @throws IllegalArgumentException if the email or phone number already exists
     */
    public SignupResponse signup(SignupRequest request) {
        if (userRepository.findByEmail(request.getEmail()).isPresent()) {
            throw new IllegalArgumentException("Email already exists.");
        }

        if (userRepository.findByPhoneNumber(request.getPhoneNumber()).isPresent()) {
            throw new IllegalArgumentException("Phone number already exists.");
        }

        String username = generateUsername(request.getFirstName(), request.getLastName());
        String accountNumber = generateAccountNumber();

        BankAccount account = new BankAccount(accountNumber);
        String encryptedPassword = passwordEncoder.encode(request.getPassword());

        accountRepository.save(account);

        WelcomeCredit welcomeCredit = new WelcomeCredit(
                account,
                new BigDecimal("100000.00"),
                "WELCOME-" + accountNumber,
                LocalDateTime.now().plusSeconds(10));
        welcomeCreditRepository.save(welcomeCredit);

        User user = new User(
                request.getFirstName(),
                request.getLastName(),
                username,
                request.getPhoneNumber(),
                request.getEmail(),
                encryptedPassword,
                account);

        userRepository.save(user);

        String otp = generateOtp();
        String hashedOtp = passwordEncoder.encode(otp);
        if (hashedOtp == null) {
            throw new IllegalStateException("Failed to hash OTP");
        }

        String redisKey = "otp:signup:" + request.getEmail();

        redisTemplate.opsForValue().set(
                redisKey,
                hashedOtp,
                5,
                TimeUnit.MINUTES);

        emailService.sendRegOtp(request.getEmail(), otp);

        return new SignupResponse(
                "User Registered Successfully",
                username,
                accountNumber);
    }

    /**
     * Logs in a user to the system.
     * 
     * @param request        the email or account number and password of the user to
     *                       log in
     * @param servletRequest the HTTP request used to log in
     * @return a response containing a successful login message if the login was
     *         successful, or an error message if the login failed
     * @throws IllegalArgumentException if the email or account number and password
     *                                  are invalid
     */
    public LoginResponse login(LoginRequest request) {
        try {
            Authentication authentication = authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(request.getemailorAccountNumber(), request.getPassword()));

            CustomUserDetails user = (CustomUserDetails) authentication.getPrincipal();

            String otp = generateOtp();
            String hashedOtp = passwordEncoder.encode(otp);
            String challengeId = UUID.randomUUID().toString();
            // Stored hashed otp in Redis
            String OtpKey = "otp:login:" + challengeId;
            String emailKey = "otp:login:email:" + challengeId;

            redisTemplate.opsForValue().set(OtpKey, hashedOtp, 5, TimeUnit.MINUTES);

            String email = user.getEmail();

            if (email == null) {
                throw new IllegalStateException("User email cannot be null.");
            }

            // Store email associated with this challenge
            redisTemplate.opsForValue().set(
                    emailKey,
                    email,
                    5,
                    TimeUnit.MINUTES);

            // Send otp
            emailService.sendLoginOtp(user.getEmail(), otp);
            return new LoginResponse("Verification code sent to your registered email.", challengeId,
                    maskEmail(user.getEmail()));
        } catch (BadCredentialsException e) {
            throw new IllegalArgumentException("Invalid credentials");

        }
    }

    /**
     * Generates a unique username for a user based on their first and last name.
     * The generated username is in the format of "firstname.lastnameXXXX" where
     * XXXX is a random number between 100 and 999.
     * The username is guaranteed to be unique by checking against the existing
     * usernames in the database.
     * 
     * @param firstName the first name of the user
     * @param lastName  the last name of the user
     * @return a unique username for the user
     */
    private String generateUsername(String firstName, String lastName) {

        String username;

        do {
            username = firstName.toLowerCase()
                    + "."
                    + lastName.toLowerCase()
                    + (100 + random.nextInt(900));

        } while (userRepository.findByUsername(username).isPresent());

        return username;
    }

    /**
     * Configures a transaction PIN for a user.
     * 
     * @param email      the email address of the user
     * @param pin        the transaction PIN to be configured
     * @param confirmPin the confirmation of the transaction PIN
     * @throws IllegalArgumentException if the transaction PIN is not exactly 4
     *                                  digits, or if the
     *                                  two transaction PINs do not match, or if the
     *                                  transaction PIN has already been
     *                                  configured
     */
    public void createTransactionPin(String email, String pin, String confirmPin) {
        if (pin == null || !pin.matches("\\d{4}")) {
            throw new IllegalArgumentException("Transaction PIN must be exactly 4 digits.");
        }

        if (!pin.equals(confirmPin)) {
            throw new IllegalArgumentException("Transaction PINs do not match");
        }

        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new IllegalArgumentException("User not found."));

        if (user.hasTransactionPin()) {
            throw new IllegalArgumentException("Transaction PIN has already been configured.");
        }

        String hashedPin = passwordEncoder.encode(pin);

        user.setTransactionPin(hashedPin);

        userRepository.save(user);
    }

    /**
     * Verifies a user's account using an OTP sent to their registered email
     * address.
     * 
     * @param email   the email address of the user
     * @param otp     the OTP sent to the user's email address
     * @param request the HTTP request used to verify the user
     * @throws IllegalArgumentException if the user is not found, or if the account
     *                                  is
     *                                  already verified, or if the OTP has expired,
     *                                  or if the OTP is
     *                                  invalid
     */
    public void verifyOtp(String email, String otp, HttpServletRequest request) {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new IllegalArgumentException("User not found."));

        if (user.isVerified()) {
            throw new IllegalArgumentException("Account is already verified.");
        }

        String redisKey = "otp:signup:" + email;

        String storedOtp = redisTemplate.opsForValue().get(redisKey);

        if (storedOtp == null) {
            throw new IllegalArgumentException(
                    "OTP has expired. Please request a new code.");
        }

        if (!passwordEncoder.matches(otp, storedOtp)) {
            throw new IllegalArgumentException("Invalid OTP.");
        }

        // OTP is correct
        redisTemplate.delete(redisKey);

        // Mark account as verified
        user.setVerified(true);
        userRepository.save(user);

        CustomUserDetails userDetails = (CustomUserDetails) customUserDetailsService
                .loadUserByUsername(user.getEmail());

        SessionPrincipal principal = new SessionPrincipal(
                userDetails.getId(),
                userDetails.getEmail(),
                userDetails.getAccountNumber());

        Authentication authentication = new UsernamePasswordAuthenticationToken(principal, null,
                principal.getAuthorities());

        SecurityContext securityContext = SecurityContextHolder.createEmptyContext();
        securityContext.setAuthentication(authentication);
        SecurityContextHolder.setContext(securityContext);
        request.getSession(true).setAttribute(
                HttpSessionSecurityContextRepository.SPRING_SECURITY_CONTEXT_KEY,
                securityContext);
    }

    /**
     * Verifies a login OTP for a user.
     * 
     * @param email   the email address of the user
     * @param otp     the OTP to be verified
     * @param request the HTTP request used to verify the OTP
     * @throws IllegalArgumentException if the user is not found, or if the OTP has
     *                                  expired,
     *                                  or if the OTP is invalid
     */
    public void verifyLoginOtp(String challengeId, String otp, HttpServletRequest request) {
        String otpKey = "otp:login:" + challengeId;
        String emailKey = "otp:login:email:" + challengeId;

        String storedHashedOtp = redisTemplate.opsForValue().get(otpKey);

        if (storedHashedOtp == null) {
            throw new IllegalArgumentException(
                    "OTP has expired. Please request a new code.");
        }

        String email = redisTemplate.opsForValue().get(emailKey);
        if (email == null) {
            throw new IllegalArgumentException(
                    "Login challenge has expired. Please request a new OTP.");
        }

        if (!passwordEncoder.matches(otp, storedHashedOtp)) {
            throw new IllegalArgumentException("Invalid OTP.");
        }

        // OTP is correct, so delete it.
        redisTemplate.delete(otpKey);
        redisTemplate.delete(emailKey);
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new IllegalArgumentException("User not found."));

        CustomUserDetails userDetails = (CustomUserDetails) customUserDetailsService
                .loadUserByUsername(user.getEmail());

        SessionPrincipal principal = new SessionPrincipal(
                userDetails.getId(),
                userDetails.getEmail(),
                userDetails.getAccountNumber());

        Authentication authentication = new UsernamePasswordAuthenticationToken(
                principal,
                null,
                principal.getAuthorities());

        SecurityContext securityContext = SecurityContextHolder.createEmptyContext();

        securityContext.setAuthentication(authentication);

        SecurityContextHolder.setContext(securityContext);

        request.getSession(true).setAttribute(
                HttpSessionSecurityContextRepository.SPRING_SECURITY_CONTEXT_KEY,
                securityContext);

    }

    /**
     * Resends an OTP to a user's registered email address.
     * 
     * @param email the email address of the user
     * @throws IllegalArgumentException if the user is not found, or if the account
     *                                  is
     *                                  already verified, or if the 60 seconds
     *                                  cooldown has not
     *                                  expired
     */
    public void resendOtp(String email) {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new IllegalArgumentException("User not found."));

        if (user.isVerified()) {
            throw new IllegalArgumentException("Account is already verified.");
        }

        String cooldownKey = "otp:resend-cooldown:" + email;
        Boolean cooldownExists = redisTemplate.hasKey(cooldownKey);
        if (Boolean.TRUE.equals(cooldownExists)) {
            throw new IllegalArgumentException(
                    "Please wait 60 seconds before requesting another OTP.");
        }
        String otp = generateOtp();
        String hashedOtp = passwordEncoder.encode(otp);
        String otpKey = "otp:signup:" + email;

        // Replace the exisiting OTP and reset its 5 minutes expiration
        redisTemplate.opsForValue().set(
                otpKey,
                hashedOtp,
                5,
                TimeUnit.MINUTES);
        // Prevent another resend for 60 seconds
        redisTemplate.opsForValue().set(
                cooldownKey,
                "1",
                60,
                TimeUnit.SECONDS);
        emailService.sendRegOtp(email, otp);
    }

    public void resendLoginOtp(String challengeId) {
        // User user = userRepository.findByEmail(email).orElseThrow(() -> new
        // IllegalArgumentException("User not found"));
        String emailKey = "otp:login:email:" + challengeId;
        String email = redisTemplate.opsForValue().get(emailKey);

        if (email == null) {
            throw new IllegalArgumentException(
                    "Login challenge has expired. Please start login again.");
        }

        String cooldownKey = "otp:login:resend-cooldown:" + challengeId;
        Boolean cooldownExists = redisTemplate.hasKey(cooldownKey);

        if (Boolean.TRUE.equals(cooldownExists)) {
            throw new IllegalArgumentException("Please wait 60 seconds before requesting another OTP.");
        }
        String otp = generateOtp();
        String hashedOtp = passwordEncoder.encode(otp);
        String otpKey = "otp:login:" + challengeId;
        redisTemplate.opsForValue().set(
                otpKey,
                hashedOtp,
                5,
                TimeUnit.MINUTES);

        // Prevent another resend for 60 seconds.
        redisTemplate.opsForValue().set(
                cooldownKey,
                "1",
                60,
                TimeUnit.SECONDS);
        emailService.sendLoginOtp(email, otp);
    }

    /**
     * Generates a unique account number for a user.
     * The generated account number is in the format of a 10-digit number between
     * 1,000,000,000 and 9,999,999,999.
     * The account number is guaranteed to be unique by checking against the
     * existing account numbers in the database.
     * 
     * @return a unique account number for the user
     */
    public String generateAccountNumber() {
        String accountNumber;

        do {
            long number = 1_000_000_000L + (long) (random.nextDouble() * 9_000_000_000L);
            accountNumber = String.valueOf(number);

        } while (accountRepository.findByAccountNumber(accountNumber).isPresent());
        return accountNumber;
    }

    private String generateOtp() {
        int otp = 10000 + random.nextInt(90000);
        return String.valueOf(otp);
    }

    /**
     * Masks an email address by replacing all but the first two characters
     * of the username with asterisks.
     * 
     * @param email the email address to be masked
     * @return the masked email address
     */
    private String maskEmail(String email) {
        String[] parts = email.split("@");

        if (parts.length != 2) {
            return email;
        }
        String username = parts[0];
        String domain = parts[1];

        if (username.length() <= 2) {
            return username.charAt(0) + "****@" + domain;
        }
        return username.substring(0, 2) + "****@" + domain;
    }
}
