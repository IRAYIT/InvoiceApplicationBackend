package com.ikonicit.invoice.service;

import com.ikonicit.invoice.entity.OtpPurpose;
import jakarta.mail.internet.MimeMessage;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

/**
 * Security emails (codes and notices). Sent in the background so the response time
 * does not reveal anything. Never logs the code or the recipient.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AuthMailService {

    private final JavaMailSender mailSender;

    @Value("${app.mail.from-address}")  private String fromAddress;
    @Value("${app.mail.from-name}")     private String fromName;
    @Value("${app.otp.ttl-minutes:10}") private long ttlMinutes;

    @Async
    public void sendOtp(String to, String firstName, OtpPurpose purpose, String code) {
        boolean verify = purpose == OtpPurpose.EMAIL_VERIFICATION;
        String subject = verify ? "Your verification code" : "Your password reset code";
        String intro = verify
                ? "Use this code to verify your email address and finish setting up your account."
                : "Use this code to reset your password.";
        send(to, subject, """
                <p style="margin:0 0 16px;">Hi %s,</p>
                <p style="margin:0 0 16px;">%s</p>
                <p style="margin:0 0 16px;font-size:30px;font-weight:700;letter-spacing:6px;color:#1f2933;">%s</p>
                <p style="margin:0;font-size:13px;color:#6b7280;">The code is valid for %d minutes. If you did not request it, you can ignore this email.</p>
                """.formatted(esc(firstName), intro, code, ttlMinutes));
    }

    @Async
    public void sendPasswordChanged(String to, String firstName) {
        send(to, "Your password was changed", """
                <p style="margin:0 0 16px;">Hi %s,</p>
                <p style="margin:0 0 16px;">The password for your account was just changed.</p>
                <p style="margin:0;font-size:13px;color:#6b7280;">If this was not you, reset your password immediately using "Forgot password" on the login page.</p>
                """.formatted(esc(firstName)));
    }

    @Async
    public void sendAlreadyRegistered(String to, String firstName) {
        send(to, "You already have an account", """
                <p style="margin:0 0 16px;">Hi %s,</p>
                <p style="margin:0 0 16px;">Someone tried to create an account with this email address, but you already have one.</p>
                <p style="margin:0;font-size:13px;color:#6b7280;">You can log in, or use "Forgot password" if you cannot remember your password. If this was not you, no action is needed.</p>
                """.formatted(esc(firstName)));
    }

    private void send(String to, String subject, String innerHtml) {
        try {
            MimeMessage msg = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(msg, false, "UTF-8");
            helper.setFrom(fromAddress, fromName);
            helper.setTo(to);
            helper.setSubject(subject);
            helper.setText(wrap(innerHtml), true);
            mailSender.send(msg);
        } catch (Exception e) {
            log.warn("Could not send '{}' email: {}", subject, e.getMessage());
        }
    }

    private String wrap(String inner) {
        return """
                <div style="background:#f4f6f8;padding:32px 16px;font-family:Arial,sans-serif;">
                  <div style="max-width:520px;margin:0 auto;background:#ffffff;border-radius:8px;padding:32px;font-size:14px;color:#444;">
                    %s
                    <div style="margin-top:28px;font-weight:800;font-size:15px;color:#37474f;">I-Ray</div>
                  </div>
                </div>
                """.formatted(inner);
    }

    private String esc(String s) {
        return s == null ? "" : s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }
}