package com.sellora.modules.auth.service;

/**
 * Outbound auth email port. Swap LoggingEmailSender with Resend/Brevo adapter in Member 3 integration.
 */
public interface EmailSender {
    void sendEmailVerification(String toEmail, String fullName, String verificationToken);

    void sendPasswordReset(String toEmail, String fullName, String resetToken);
}
