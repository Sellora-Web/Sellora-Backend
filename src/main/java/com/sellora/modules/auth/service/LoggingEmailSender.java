package com.sellora.modules.auth.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/**
 * Default local/dev email sender that logs verification and password reset tokens instead of sending real emails.
 */
@Component
public class LoggingEmailSender implements EmailSender {
    private static final Logger log = LoggerFactory.getLogger(LoggingEmailSender.class);

    @Override
    public void sendEmailVerification(String toEmail, String fullName, String verificationToken) {
        log.info("[DEV EMAIL] Verification email to={} name={} token={}", toEmail, fullName, verificationToken);
    }

    @Override
    public void sendPasswordReset(String toEmail, String fullName, String resetToken) {
        log.info("[DEV EMAIL] Password reset email to={} name={} token={}", toEmail, fullName, resetToken);
    }
}
