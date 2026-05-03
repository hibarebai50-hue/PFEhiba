package com.hiba.tamouili.otp;

import lombok.RequiredArgsConstructor;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class OtpService {
    
    private final OtpRepository otpRepository;
    private final JavaMailSender mailSender;
    
    // Constants for OTP configuration
    private static final int OTP_LENGTH = 6;
    private static final int EXPIRATION_MINUTES = 5;
    private static final int MAX_OTP_PER_PERIOD = 3;
    private static final int RATE_LIMIT_PERIOD_MINUTES = 10;
    
    /**
     * Generate a 6-digit OTP code
     */
    public String generateOtpCode() {
        SecureRandom random = new SecureRandom();
        StringBuilder otp = new StringBuilder();
        
        for (int i = 0; i < OTP_LENGTH; i++) {
            otp.append(random.nextInt(10));
        }
        
        return otp.toString();
    }
    
    /**
     * Check if the email has exceeded the OTP rate limit
     * Max 3 OTPs per 10 minutes
     */
    public boolean checkOtpRateLimit(String email) {
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime periodStart = now.minusMinutes(RATE_LIMIT_PERIOD_MINUTES);
        
        List<Otp> recentOtps = otpRepository.findByEmailAndDateGenerationAfter(email, periodStart);
        
        return recentOtps.size() < MAX_OTP_PER_PERIOD;
    }
    
    /**
     * Generate and save OTP in database
     */
    public Otp generateAndSaveOtp(String email) {
        String otpCode = generateOtpCode();
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime expiration = now.plusMinutes(EXPIRATION_MINUTES);
        
        Otp otp = Otp.builder()
                .email(email)
                .code(otpCode)
                .dateGeneration(now)
                .dateExpiration(expiration)
                .utilise(false)
                .build();
        
        return otpRepository.save(otp);
    }
    
    /**
     * Send OTP by email
     */
    public void sendOtpEmail(String email, String otpCode) {
        SimpleMailMessage message = new SimpleMailMessage();
        message.setTo(email);
        message.setSubject("Code de vérification Tamouili");
        message.setText("Votre code OTP est : " + otpCode);
        
        mailSender.send(message);
    }
    
    /**
     * Verify OTP code
     * @return true if OTP is valid and not expired
     */
    public boolean verifyOtp(String email, String code) {
        System.out.println("=== DEBUG VERIFY OTP ===");
        System.out.println("Email: " + email);
        System.out.println("Code: " + code);
        System.out.println("Calling repository.findByEmailAndCode...");
        
        Optional<Otp> optionalOtp = otpRepository.findByEmailAndCode(email, code);
        
        System.out.println("Repository returned: " + (optionalOtp.isPresent() ? "FOUND" : "NOT FOUND"));
        
        if (optionalOtp.isEmpty()) {
            return false;
        }
        
        Otp otp = optionalOtp.get();
        System.out.println("OTP found - Used: " + otp.getUtilise() + ", Expired: " + LocalDateTime.now().isAfter(otp.getDateExpiration()));
        
        // Check if OTP is already used
        if (otp.getUtilise()) {
            return false;
        }
        
        // Check if OTP is expired
        if (LocalDateTime.now().isAfter(otp.getDateExpiration())) {
            return false;
        }
        
        // Mark OTP as used
        otp.setUtilise(true);
        otpRepository.save(otp);
        
        System.out.println("OTP verified successfully!");
        return true;
    }
    
    /**
     * Clean up old/expired OTPs for an email
     */
    public void cleanupExpiredOtps(String email) {
        LocalDateTime now = LocalDateTime.now();
        List<Otp> allOtps = otpRepository.findByEmailAndDateGenerationAfter(email, now.minusDays(1));
        
        for (Otp otp : allOtps) {
            if (otp.getUtilise() || now.isAfter(otp.getDateExpiration())) {
                otpRepository.delete(otp);
            }
        }
    }
}
