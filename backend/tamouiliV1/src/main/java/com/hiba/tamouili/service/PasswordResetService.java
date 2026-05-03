package com.hiba.tamouili.service;

import com.hiba.tamouili.entity.Client;
import com.hiba.tamouili.entity.Employe;
import com.hiba.tamouili.entity.PasswordResetToken;
import com.hiba.tamouili.otp.Otp;
import com.hiba.tamouili.otp.OtpService;
import com.hiba.tamouili.repository.ClientRepository;
import com.hiba.tamouili.repository.EmployeRepository;
import com.hiba.tamouili.repository.PasswordResetTokenRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;
import java.util.Random;

@Service
@RequiredArgsConstructor
@Transactional
public class PasswordResetService {

    private final ClientRepository clientRepository;
    private final EmployeRepository employeRepository;
    private final PasswordResetTokenRepository tokenRepository;
    private final JavaMailSender mailSender;
    private final PasswordEncoder passwordEncoder;
    private final OtpService otpService; // Added to integrate with OTP system

    /**
     * Request password reset - generates OTP and sends email
     */
    public void requestPasswordReset(String email) {
        // Check if email exists in Client or Employe table
        Optional<Client> clientOpt = clientRepository.findByEmail(email);
        Optional<Employe> employeOpt = employeRepository.findByEmail(email);

        if (clientOpt.isEmpty() && employeOpt.isEmpty()) {
            // Don't reveal whether email exists or not for security
            return;
        }

        // Determine entity type
        String entityType = clientOpt.isPresent() ? "CLIENT" : "EMPLOYE";

        // Generate OTP using OtpService and save it in otp table
        Otp otpEntry = otpService.generateAndSaveOtp(email);
        String otpCode = otpEntry.getCode();

        // Delete any existing tokens for this email
        deleteExistingTokens(email);

        // Create and save new token in password_reset_token table with the SAME OTP code
        PasswordResetToken resetToken = PasswordResetToken.builder()
                .email(email)
                .token(otpCode)  // Use the same OTP code from otp table
                .entityType(entityType)
                .build();

        tokenRepository.save(resetToken);

        // Send email with OTP
        sendResetEmail(email, otpCode);
    }

    /**
     * Reset password with OTP token
     */
    public void resetPassword(String email, String token, String newPassword) {
        // Find and validate token
        PasswordResetToken resetToken = tokenRepository.findByEmailAndToken(email, token)
                .orElseThrow(() -> new RuntimeException("Invalid reset token"));

        // Check if token is expired
        if (resetToken.isExpired()) {
            tokenRepository.delete(resetToken);
            throw new RuntimeException("Reset token has expired");
        }

        // Check if token was already used
        if (resetToken.getUsed()) {
            throw new RuntimeException("Reset token has already been used");
        }

        // Update password based on entity type
        if ("CLIENT".equals(resetToken.getEntityType())) {
            Client client = clientRepository.findByEmail(email)
                    .orElseThrow(() -> new RuntimeException("Client not found"));
            
            client.setMotDePasse(passwordEncoder.encode(newPassword));
            clientRepository.save(client);
        } else if ("EMPLOYE".equals(resetToken.getEntityType())) {
            Employe employe = employeRepository.findByEmail(email)
                    .orElseThrow(() -> new RuntimeException("Employee not found"));
            
            employe.setPassword(passwordEncoder.encode(newPassword));
            employeRepository.save(employe);
        }

        // Mark token as used
        resetToken.setUsed(true);
        tokenRepository.save(resetToken);
    }

    /**
     * Generate 6-digit OTP
     */
    private String generateOtp() {
        Random random = new Random();
        int otp = 100000 + random.nextInt(900000);
        return String.valueOf(otp);
    }

    /**
     * Send reset email with OTP
     */
    private void sendResetEmail(String email, String otp) {
        SimpleMailMessage message = new SimpleMailMessage();
        message.setTo(email);
        message.setSubject("Tamouili - Réinitialisation de mot de passe");
        message.setText(
            "Bonjour,\n\n" +
            "Vous avez demandé la réinitialisation de votre mot de passe.\n\n" +
            "Votre code de vérification est : " + otp + "\n\n" +
            "Ce code expirera dans 15 minutes.\n\n" +
            "Si vous n'avez pas demandé cette réinitialisation, veuillez ignorer cet email.\n\n" +
            "Cordialement,\n" +
            "L'équipe Tamouili"
        );

        try {
            mailSender.send(message);
        } catch (Exception e) {
            throw new RuntimeException("Failed to send reset email: " + e.getMessage());
        }
    }

    /**
     * Delete existing tokens for an email
     */
    private void deleteExistingTokens(String email) {
        // Delete all tokens for this email (cleanup old ones)
        tokenRepository.findAll().stream()
                .filter(t -> t.getEmail().equals(email))
                .forEach(token -> tokenRepository.delete(token));
    }
}
