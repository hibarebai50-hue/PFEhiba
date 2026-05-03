package com.hiba.tamouili.controller;

import com.hiba.tamouili.dto.AuthResponseDTO;
import com.hiba.tamouili.dto.LoginRequestDTO;
import com.hiba.tamouili.dto.RefreshTokenRequestDTO;
import com.hiba.tamouili.entity.Client;
import com.hiba.tamouili.entity.Employe;
import com.hiba.tamouili.repository.ClientRepository;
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

/**
 * Controller pour l'authentification et la gestion des tokens JWT
 */
@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
public class AuthController {

    private static final Logger logger = LoggerFactory.getLogger(AuthController.class);
    private static final String EMPLOYEE_EMAIL_DOMAIN = "@banquezitouna.com";

    private final AuthenticationManager authenticationManager;
    private final JwtTokenProvider jwtTokenProvider;
    private final ClientRepository clientRepository;
    private final EmployeRepository employeRepository;

    /**
     * POST /api/auth/login
     * Connexion générique pour clients et employés
     */
    @PostMapping("/login")
    public ResponseEntity<AuthResponseDTO> login(@RequestBody LoginRequestDTO request) {
        try {
            // Validate and normalize email
            if (request.getEmail() == null || request.getEmail().trim().isEmpty()) {
                logger.warn("Login attempt with empty email");
                return ResponseEntity.status(400).body(AuthResponseDTO.builder()
                        .success(false)
                        .message("Email is required")
                        .build());
            }

            // Normalize email: trim and lowercase
            String normalizedEmail = request.getEmail().trim().toLowerCase();
            logger.info("Login attempt for email: {}", normalizedEmail);

            // Authentification générique avec email/mot de passe
            Authentication authentication = authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(normalizedEmail, request.getMotDePasse()));

            SecurityContextHolder.getContext().setAuthentication(authentication);

            // Génération des tokens
            String accessToken = jwtTokenProvider.generateToken(authentication);
            String refreshToken = jwtTokenProvider.generateRefreshToken(authentication);

            UserPrincipal userPrincipal = (UserPrincipal) authentication.getPrincipal();

            // Déterminer le rôle basé sur le domaine email
            String role = normalizedEmail.endsWith(EMPLOYEE_EMAIL_DOMAIN) ? "EMPLOYEE" : "CLIENT";

            // Récupérer les informations utilisateur selon le type
            String nom = "";
            String prenom = "";

            if (role.equals("EMPLOYEE")) {
                // Pour employé, récupérer depuis EmployeRepository
                var employeOpt = employeRepository.findByEmail(normalizedEmail);
                if (employeOpt.isPresent()) {
                    var employe = employeOpt.get();
                    nom = employe.getNom();
                    prenom = employe.getPrenom();
                }
            } else {
                // Pour client, récupérer depuis ClientRepository
                nom = getClientNom(userPrincipal.getId());
                prenom = getClientPrenom(userPrincipal.getId());
            }

            logger.info("Login successful for: {} with role: {}", normalizedEmail, role);
            return ResponseEntity.ok(AuthResponseDTO.builder()
                    .success(true)
                    .token(accessToken)
                    .refreshToken(refreshToken)
                    .clientId(userPrincipal.getId())
                    .email(userPrincipal.getEmail())
                    .nom(nom)
                    .prenom(prenom)
                    .role(role)
                    .message("Connexion réussie")
                    .build());

        } catch (BadCredentialsException e) {
            logger.error("Bad credentials for login: {}", request.getEmail());
            return ResponseEntity.status(401).body(AuthResponseDTO.builder()
                    .success(false)
                    .message("Invalid email or password")
                    .build());
        } catch (Exception e) {
            logger.error("Login failed: {}", e.getMessage(), e);
            return ResponseEntity.status(401).body(AuthResponseDTO.builder()
                    .success(false)
                    .message("Authentication failed: Invalid credentials")
                    .build());
        }
    }

    /**
     * POST /api/auth/refresh
     * Rafraîchir le token JWT
     */
    @PostMapping("/refresh")
    public ResponseEntity<AuthResponseDTO> refreshToken(@RequestBody RefreshTokenRequestDTO request) {
        try {
            String refreshToken = request.getRefreshToken();

            if (!jwtTokenProvider.validateToken(refreshToken)) {
                return ResponseEntity.badRequest().body(AuthResponseDTO.builder()
                        .success(false)
                        .message("Refresh token invalide ou expiré")
                        .build());
            }

            Long userId = jwtTokenProvider.getUserIdFromToken(refreshToken);
            Authentication authentication = authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(userId, null));

            String newAccessToken = jwtTokenProvider.generateToken(authentication);
            String newRefreshToken = jwtTokenProvider.generateRefreshToken(authentication);

            UserPrincipal userPrincipal = (UserPrincipal) authentication.getPrincipal();

            return ResponseEntity.ok(AuthResponseDTO.builder()
                    .success(true)
                    .token(newAccessToken)
                    .refreshToken(newRefreshToken)
                    .clientId(userPrincipal.getId())
                    .email(userPrincipal.getEmail())
                    .message("Token rafraîchi avec succès")
                    .build());

        } catch (Exception e) {
            return ResponseEntity.badRequest().body(AuthResponseDTO.builder()
                    .success(false)
                    .message("Erreur lors du rafraîchissement: " + e.getMessage())
                    .build());
        }
    }

    /**
     * GET /api/auth/me
     * Récupérer les informations de l'utilisateur connecté
     */
    @GetMapping("/me")
    public ResponseEntity<?> getCurrentUser() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();

        if (authentication == null || !authentication.isAuthenticated()) {
            return ResponseEntity.status(401).body("{\"error\": \"Non authentifié\"}");
        }

        UserPrincipal userPrincipal = (UserPrincipal) authentication.getPrincipal();

        // Déterminer le rôle basé sur le domaine email
        String role = userPrincipal.getEmail().contains("@banquezitouna.tn") ? "EMPLOYEE" : "CLIENT";

        // Récupérer les informations utilisateur selon le type
        String nom = "";
        String prenom = "";

        if (role.equals("EMPLOYEE")) {
            // Pour employé, récupérer depuis EmployeRepository
            var employeOpt = employeRepository.findByEmail(userPrincipal.getEmail());
            if (employeOpt.isPresent()) {
                var employe = employeOpt.get();
                nom = employe.getNom();
                prenom = employe.getPrenom();
            }
        } else {
            // Pour client, récupérer depuis ClientRepository
            nom = getClientNom(userPrincipal.getId());
            prenom = getClientPrenom(userPrincipal.getId());
        }

        return ResponseEntity.ok(AuthResponseDTO.builder()
                .success(true)
                .clientId(userPrincipal.getId())
                .email(userPrincipal.getEmail())
                .nom(nom)
                .prenom(prenom)
                .role(role)
                .build());
    }

    // Méthodes utilitaires pour récupérer les infos client
    private String getClientNom(Long clientId) {
        return clientRepository.findById(clientId)
                .map(Client::getNom)
                .orElse("");
    }

    private String getClientPrenom(Long clientId) {
        return clientRepository.findById(clientId)
                .map(Client::getPrenom)
                .orElse("");
    }
}