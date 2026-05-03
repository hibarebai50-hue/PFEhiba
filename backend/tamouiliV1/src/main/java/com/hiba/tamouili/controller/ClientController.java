package com.hiba.tamouili.controller;

import com.hiba.tamouili.dto.ClientRegisterDTO;
import com.hiba.tamouili.dto.ClientRegisterResponseDTO;
import com.hiba.tamouili.entity.Client;
import com.hiba.tamouili.entity.StatutClient;
import com.hiba.tamouili.service.ClientService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

/**
 * Controller pour la gestion des clients
 * Gère l'inscription, la connexion et la gestion des comptes clients
 */
@RestController
@RequestMapping("/api/client")
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
public class ClientController {
    
    private final ClientService clientService;
    private final PasswordEncoder passwordEncoder;
    
    /**
     * POST /api/client/register
     * Inscription d'un nouveau client (SANS vérification OTP)
     * 
     * Workflow:
     * 1. Vérifier que l'email n'existe pas déjà
     * 2. Créer le client avec mot de passe encodé
     * 3. Retourner les informations du client créé
     */
    @PostMapping("/register")
    public ResponseEntity<ClientRegisterResponseDTO> registerClient(@RequestBody ClientRegisterDTO request) {
        try {
            // Étape 1: Vérifier que l'email n'existe pas déjà
            if (clientService.existsByEmail(request.getEmail())) {
                return ResponseEntity.status(HttpStatus.CONFLICT).body(
                    ClientRegisterResponseDTO.builder()
                        .success(false)
                        .message("Un compte avec cet email existe déjà: " + request.getEmail())
                        .build()
                );
            }
            
           
            // Étape 3: Créer le client (OTP NOT REQUIRED)
            Client client = Client.builder()
                    .nom(request.getNom())
                    .prenom(request.getPrenom())
                    .email(request.getEmail())
                    .telephone(request.getTelephone())
                    .motDePasse(passwordEncoder.encode(request.getMotDePasse()))
                    .dateNaissance(LocalDate.parse(request.getDateNaissance(), DateTimeFormatter.ISO_LOCAL_DATE))
                    .adresse(request.getAdresse())
                    .statutClient(StatutClient.ACTIF) // Directly set as active
                    .build();
            
            Client savedClient = clientService.createClient(client);
            
            // Étape 4: Retourner la réponse
            return ResponseEntity.ok(
                ClientRegisterResponseDTO.builder()
                    .success(true)
                    .message("Client inscrit avec succès")
                    .clientId(savedClient.getIdClient())
                    .email(savedClient.getEmail())
                    .nom(savedClient.getNom())
                    .prenom(savedClient.getPrenom())
                    .build()
            );
            
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(
                ClientRegisterResponseDTO.builder()
                    .success(false)
                    .message("Erreur: " + e.getMessage())
                    .build()
            );
        } catch (Exception e) {
            return ResponseEntity.internalServerError().body(
                ClientRegisterResponseDTO.builder()
                    .success(false)
                    .message("Erreur lors de l'inscription: " + e.getMessage())
                    .build()
            );
        }
    }
    
    /**
     * POST /api/client/check-email
     * Vérifier si un email est déjà utilisé
     */
    @PostMapping("/check-email")
    public ResponseEntity<?> checkEmailAvailability(@RequestParam String email) {
        System.out.println("=== CHECK EMAIL AVAILABILITY ===");
        System.out.println("Email: " + email);
        boolean exists = clientService.existsByEmail(email);
        System.out.println("Email exists: " + exists);
        System.out.println("Available: " + !exists);
        return ResponseEntity.ok()
                .body("{\"available\": " + !exists + "}");
    }
}
