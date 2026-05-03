package com.hiba.tamouili.controller;

import com.hiba.tamouili.dto.OtpRequestDTO;
import com.hiba.tamouili.dto.OtpResponseDTO;
import com.hiba.tamouili.otp.OtpService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/otp")
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
public class OtpController {
    
    private final OtpService otpService;
    
    /**
     * POST /api/otp/send
     * Generate and send OTP to the provided email
     */
    @PostMapping("/send")
    public ResponseEntity<OtpResponseDTO> sendOtp(@RequestBody OtpRequestDTO request) {
        try {
            String email = request.getEmail();
            
            // Validate email format (basic validation)
            if (email == null || email.trim().isEmpty() || !email.contains("@")) {
                return ResponseEntity.badRequest().body(
                    OtpResponseDTO.builder()
                        .success(false)
                        .message("Email invalide")
                        .build()
                );
            }
            
            // Check rate limit
            if (!otpService.checkOtpRateLimit(email)) {
                return ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS).body(
                    OtpResponseDTO.builder()
                        .success(false)
                        .message("Trop de demandes OTP. Veuillez réessayer plus tard.")
                        .build()
                );
            }
            
            // Clean up old OTPs
            otpService.cleanupExpiredOtps(email);
            
            // Generate and save OTP
            var otp = otpService.generateAndSaveOtp(email);
            
            // Send OTP by email
            otpService.sendOtpEmail(email, otp.getCode());
            
            return ResponseEntity.ok(
                OtpResponseDTO.builder()
                    .success(true)
                    .message("Code OTP envoyé avec succès à " + email)
                    .otpValide(false)
                    .build()
            );
            
        } catch (Exception e) {
            return ResponseEntity.internalServerError().body(
                OtpResponseDTO.builder()
                    .success(false)
                    .message("Erreur lors de l'envoi de l'OTP: " + e.getMessage())
                    .build()
            );
        }
    }
    
    /**
     * POST /api/otp/verify
     * Verify the OTP code entered by the user
     */
    @PostMapping("/verify")
    public ResponseEntity<OtpResponseDTO> verifyOtp(@RequestBody OtpRequestDTO request) {
        try {
            String email = request.getEmail();
            String code = request.getCode();
            
            // Validate inputs
            if (email == null || email.trim().isEmpty()) {
                return ResponseEntity.badRequest().body(
                    OtpResponseDTO.builder()
                        .success(false)
                        .message("Email requis")
                        .build()
                );
            }
            
            if (code == null || code.trim().isEmpty()) {
                return ResponseEntity.badRequest().body(
                    OtpResponseDTO.builder()
                        .success(false)
                        .message("Code OTP requis")
                        .build()
                );
            }
            
            // Verify OTP
            boolean isValid = otpService.verifyOtp(email, code);
            
            if (isValid) {
                return ResponseEntity.ok(
                    OtpResponseDTO.builder()
                        .success(true)
                        .message("Code OTP valide avec succès")
                        .otpValide(true)
                        .build()
                );
            } else {
                return ResponseEntity.badRequest().body(
                    OtpResponseDTO.builder()
                        .success(false)
                        .message("Code OTP invalide ou expiré")
                        .otpValide(false)
                        .build()
                );
            }
            
        } catch (Exception e) {
            return ResponseEntity.internalServerError().body(
                OtpResponseDTO.builder()
                    .success(false)
                    .message("Erreur lors de la vérification de l'OTP: " + e.getMessage())
                    .build()
            );
        }
    }
}
