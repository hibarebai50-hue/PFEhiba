package com.hiba.tamouili.controller;

import com.hiba.tamouili.dto.AdminLoginRequestDTO;
import com.hiba.tamouili.dto.AuthResponseDTO;
import com.hiba.tamouili.entity.Employe;
import com.hiba.tamouili.repository.EmployeRepository;
import com.hiba.tamouili.security.JwtTokenProvider;
import com.hiba.tamouili.security.UserPrincipal;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/admin")
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
public class AdminAuthController {

    private static final Logger logger = LoggerFactory.getLogger(AdminAuthController.class);
    private static final String ALLOWED_EMAIL_DOMAIN = "@banquezitouna.com";

    private final AuthenticationManager authenticationManager;
    private final JwtTokenProvider jwtTokenProvider;
    private final EmployeRepository employeRepository;

    /**
     * POST /api/admin/login
     * Admin login endpoint - Validates email domain and ROLE_ADMIN
     */
    @PostMapping("/login")
    public ResponseEntity<AuthResponseDTO> adminLogin(@RequestBody AdminLoginRequestDTO request) {
        try {
            // Validate input
            if (request.getEmail() == null || request.getEmail().trim().isEmpty()) {
                logger.warn("Admin login attempt with empty email");
                return ResponseEntity.status(400).body(AuthResponseDTO.builder()
                        .success(false)
                        .message("Email is required")
                        .build());
            }

            if (request.getPassword() == null || request.getPassword().trim().isEmpty()) {
                logger.warn("Admin login attempt with empty password");
                return ResponseEntity.status(400).body(AuthResponseDTO.builder()
                        .success(false)
                        .message("Password is required")
                        .build());
            }

            // Normalize email: trim and lowercase
            String normalizedEmail = request.getEmail().trim().toLowerCase();
            logger.info("Admin login attempt for email: {}", normalizedEmail);

            // Verify email domain - only allow @banquezitouna.com
            if (!normalizedEmail.endsWith(ALLOWED_EMAIL_DOMAIN)) {
                logger.warn("Admin login rejected - invalid email domain: {}", normalizedEmail);
                return ResponseEntity.status(403).body(AuthResponseDTO.builder()
                        .success(false)
                        .message("Access restricted to bank employees. Email must end with " + ALLOWED_EMAIL_DOMAIN)
                        .build());
            }

            // Authenticate using Spring Security
            Authentication authentication = authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(
                            normalizedEmail,
                            request.getPassword()
                    )
            );

            SecurityContextHolder.getContext().setAuthentication(authentication);

            // Get user principal
            UserPrincipal userPrincipal = (UserPrincipal) authentication.getPrincipal();
            
            // Fetch employee details
            Employe employe = employeRepository.findById(userPrincipal.getId())
                    .orElse(null);

            // Check if user has ROLE_ADMIN
            String role = userPrincipal.getAuthorities().iterator().next().getAuthority();
            if (!role.equals("ROLE_ADMIN")) {
                logger.warn("Access denied for user {} - role: {}", normalizedEmail, role);
                return ResponseEntity.status(403).body(AuthResponseDTO.builder()
                        .success(false)
                        .message("Access denied. Admin privileges required.")
                        .build());
            }

            // Generate tokens
            String accessToken = jwtTokenProvider.generateToken(authentication);
            String refreshToken = jwtTokenProvider.generateRefreshToken(authentication);

            logger.info("Admin login successful for: {}", normalizedEmail);
            return ResponseEntity.ok(AuthResponseDTO.builder()
                    .success(true)
                    .token(accessToken)
                    .refreshToken(refreshToken)
                    .clientId(userPrincipal.getId())
                    .email(userPrincipal.getEmail())
                    .role(role)
                    .nom(employe != null ? employe.getNom() : "")
                    .prenom(employe != null ? employe.getPrenom() : "")
                    .message("Admin login successful")
                    .build());

        } catch (BadCredentialsException e) {
            logger.error("Bad credentials for admin login: {}", request.getEmail());
            return ResponseEntity.status(401).body(AuthResponseDTO.builder()
                    .success(false)
                    .message("Invalid email or password")
                    .build());
        } catch (Exception e) {
            logger.error("Admin login failed: {}", e.getMessage(), e);
            return ResponseEntity.status(401).body(AuthResponseDTO.builder()
                    .success(false)
                    .message("Authentication failed: Invalid credentials")
                    .build());
        }
    }
}
