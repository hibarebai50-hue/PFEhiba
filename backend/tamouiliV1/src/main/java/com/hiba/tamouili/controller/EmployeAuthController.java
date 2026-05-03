package com.hiba.tamouili.controller;

import com.hiba.tamouili.dto.AuthResponseDTO;
import com.hiba.tamouili.dto.EmployeLoginRequestDTO;
import com.hiba.tamouili.dto.EmployeRegisterDTO;
import com.hiba.tamouili.entity.Employe;
import com.hiba.tamouili.repository.EmployeRepository;
import com.hiba.tamouili.security.JwtTokenProvider;
import com.hiba.tamouili.security.UserPrincipal;
import com.hiba.tamouili.service.EmployeService;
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

import java.util.Collections;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
public class EmployeAuthController {

    private static final Logger logger = LoggerFactory.getLogger(EmployeAuthController.class);
    private static final String ALLOWED_EMAIL_DOMAIN = "@banquezitouna.com";

    private final EmployeService employeService;
    private final JwtTokenProvider jwtTokenProvider;
    private final AuthenticationManager authenticationManager;
    private final EmployeRepository employeRepository;

    /**
     * POST /api/auth/employe/login
     * Employee login endpoint - Uses Spring Security AuthenticationManager
     */
    @PostMapping("/employe/login")
    public ResponseEntity<AuthResponseDTO> employeeLogin(@RequestBody EmployeLoginRequestDTO request) {
        try {
            // Validate input
            if (request.getEmail() == null || request.getEmail().trim().isEmpty()) {
                logger.warn("Employee login attempt with empty email");
                return ResponseEntity.status(400).body(AuthResponseDTO.builder()
                        .success(false)
                        .message("Email is required")
                        .build());
            }

            if (request.getPassword() == null || request.getPassword().trim().isEmpty()) {
                logger.warn("Employee login attempt with empty password");
                return ResponseEntity.status(400).body(AuthResponseDTO.builder()
                        .success(false)
                        .message("Password is required")
                        .build());
            }

            // Normalize email: trim and lowercase
            String normalizedEmail = request.getEmail().trim().toLowerCase();
            logger.info("Employee login attempt for email: {}", normalizedEmail);

            // Verify email domain - only allow @banquezitouna.com
            if (!normalizedEmail.endsWith(ALLOWED_EMAIL_DOMAIN)) {
                logger.warn("Employee login rejected - invalid email domain: {}", normalizedEmail);
                return ResponseEntity.status(403).body(AuthResponseDTO.builder()
                        .success(false)
                        .message("Access restricted to bank employees. Email must end with " + ALLOWED_EMAIL_DOMAIN)
                        .build());
            }

            // Authenticate using Spring Security (CustomUserDetailsService will handle it)
            Authentication authentication = authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(
                            normalizedEmail,
                            request.getPassword()
                    )
            );

            SecurityContextHolder.getContext().setAuthentication(authentication);

            // Generate tokens using existing JWT service
            String accessToken = jwtTokenProvider.generateToken(authentication);
            String refreshToken = jwtTokenProvider.generateRefreshToken(authentication);

            UserPrincipal userPrincipal = (UserPrincipal) authentication.getPrincipal();
            
            // Fetch employee details for name
            Employe employe = employeRepository.findById(userPrincipal.getId())
                    .orElse(null);

            String role = userPrincipal.getAuthorities().iterator().next().getAuthority();
            logger.info("Employee login successful for: {} with role: {}", normalizedEmail, role);

            return ResponseEntity.ok(AuthResponseDTO.builder()
                    .success(true)
                    .token(accessToken)
                    .refreshToken(refreshToken)
                    .clientId(userPrincipal.getId())
                    .email(userPrincipal.getEmail())
                    .role(role)
                    .nom(employe != null ? employe.getNom() : "")
                    .prenom(employe != null ? employe.getPrenom() : "")
                    .message("Employee login successful")
                    .build());

        } catch (BadCredentialsException e) {
            logger.error("Bad credentials for employee login: {}", request.getEmail());
            return ResponseEntity.status(401).body(AuthResponseDTO.builder()
                    .success(false)
                    .message("Invalid email or password")
                    .build());
        } catch (Exception e) {
            logger.error("Employee login failed: {}", e.getMessage(), e);
            return ResponseEntity.status(401).body(AuthResponseDTO.builder()
                    .success(false)
                    .message("Authentication failed: Invalid credentials")
                    .build());
        }
    }

    /**
     * POST /api/auth/employe/register
     * Employee registration endpoint
     */
    @PostMapping("/employe/register")
    public ResponseEntity<?> employeeRegister(@RequestBody EmployeRegisterDTO dto) {
        try {
            // Validate input
            if (dto.getEmail() == null || dto.getEmail().trim().isEmpty()) {
                return ResponseEntity.badRequest().body("Email is required");
            }

            // Normalize email
            String normalizedEmail = dto.getEmail().trim().toLowerCase();

            // Validate email domain - only allow @banquezitouna.com
            if (!normalizedEmail.endsWith(ALLOWED_EMAIL_DOMAIN)) {
                logger.warn("Employee registration rejected - invalid email domain: {}", normalizedEmail);
                return ResponseEntity.badRequest().body(
                    "Access restricted to bank employees. Email must end with " + ALLOWED_EMAIL_DOMAIN
                );
            }

            // Update DTO with normalized email
            dto.setEmail(normalizedEmail);

            // Register employee
            Employe employe = employeService.registerEmploye(dto);

            logger.info("Employee registered successfully: {}", employe.getEmail());
            return ResponseEntity.ok().body(
                "Employee registered successfully: " + employe.getEmail()
            );

        } catch (IllegalArgumentException e) {
            logger.error("Employee registration failed - illegal argument: {}", e.getMessage());
            return ResponseEntity.badRequest().body(e.getMessage());
        } catch (Exception e) {
            logger.error("Employee registration failed: {}", e.getMessage(), e);
            return ResponseEntity.internalServerError().body(
                "Registration failed: " + e.getMessage()
            );
        }
    }
}
