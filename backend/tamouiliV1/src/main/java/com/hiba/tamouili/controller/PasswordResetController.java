package com.hiba.tamouili.controller;

import com.hiba.tamouili.dto.ForgotPasswordRequestDTO;
import com.hiba.tamouili.dto.ResetPasswordRequestDTO;
import com.hiba.tamouili.service.PasswordResetService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
public class PasswordResetController {

    private final PasswordResetService passwordResetService;

    /**
     * POST /api/auth/forgot-password
     * Request password reset - sends OTP to email
     */
    @PostMapping("/forgot-password")
    public ResponseEntity<?> forgotPassword(@RequestBody ForgotPasswordRequestDTO request) {
        try {
            passwordResetService.requestPasswordReset(request.getEmail());
            
            return ResponseEntity.ok().body("""
                {
                    "success": true,
                    "message": "If your email is registered, you will receive a password reset code shortly."
                }
                """);
        } catch (Exception e) {
            return ResponseEntity.badRequest().body("""
                {
                    "success": false,
                    "message": "Failed to process request: %s"
                }
                """.formatted(e.getMessage()));
        }
    }

    /**
     * POST /api/auth/reset-password
     * Reset password with OTP token
     */
    @PostMapping("/reset-password")
    public ResponseEntity<?> resetPassword(@RequestBody ResetPasswordRequestDTO request) {
        try {
            passwordResetService.resetPassword(
                    request.getEmail(),
                    request.getToken(),
                    request.getNewPassword()
            );

            return ResponseEntity.ok().body("""
                {
                    "success": true,
                    "message": "Your password has been reset successfully. You can now login with your new password."
                }
                """);
        } catch (Exception e) {
            return ResponseEntity.badRequest().body("""
                {
                    "success": false,
                    "message": "%s"
                }
                """.formatted(e.getMessage()));
        }
    }
}
