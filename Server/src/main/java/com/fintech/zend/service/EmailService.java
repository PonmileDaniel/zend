package com.fintech.zend.service;

import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;

import java.util.Objects;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;
import org.thymeleaf.TemplateEngine;
import org.thymeleaf.context.Context;

import io.micrometer.common.lang.NonNull;

@Service
public class EmailService {

    private final JavaMailSender mailSender;
    private final TemplateEngine templateEngine;

    @Value("${zend.mail.from}")
    private @NonNull String fromEmail;

    public EmailService(JavaMailSender mailSender, TemplateEngine templateEngine) {
        this.mailSender = mailSender;
        this.templateEngine = templateEngine;
    }

    public void sendLoginOtp(@NonNull String email, String otp) {
        Context context = new Context();
        context.setVariable("otp", otp);
        context.setVariable("expiryMinutes", 5);

        String htmlContent = templateEngine.process(
                "emails/login-otp", context);

        String plainText = """
                        Welcome back to ZEND.

                        Your login verification code is: %s

                        This code expires in 5 minutes.
                        Never share this code with anyone.

                        If you did not attempt to log in, please ignore this email.

                """.formatted(otp);
        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");
            helper.setFrom(Objects.requireNonNull(fromEmail));
            helper.setTo(Objects.requireNonNull(email));
            helper.setSubject("Your ZEND login verification code");
            helper.setText(Objects.requireNonNull(plainText), Objects.requireNonNull(htmlContent));
            mailSender.send(message);
        } catch (MessagingException e) {
            throw new IllegalStateException(
                    "Unable to prepare ZEND login email", e);
        }
    }

    public void sendRegOtp(@NonNull String email, String otp) {
        Context context = new Context();
        context.setVariable("otp", otp);
        context.setVariable("expiryMinutes", 5);

        String htmlContent = templateEngine.process(
                "emails/Registration-otp", context);

        String plainText = """
                        Welcome back to ZEND.

                        Your Registration verification code is: %s

                        This code expires in 5 minutes.
                        Never share this code with anyone.

                        If you did not attempt to log in, please ignore this email.

                """.formatted(otp);
        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");
            helper.setFrom(Objects.requireNonNull(fromEmail));
            helper.setTo(Objects.requireNonNull(email));
            helper.setSubject("Your ZEND Registration verification code");
            helper.setText(Objects.requireNonNull(plainText), Objects.requireNonNull(htmlContent));
            mailSender.send(message);
        } catch (MessagingException e) {
            throw new IllegalStateException(
                    "Unable to prepare ZEND Registration email", e);
        }
    }
}