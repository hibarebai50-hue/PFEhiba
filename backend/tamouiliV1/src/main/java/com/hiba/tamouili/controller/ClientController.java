package com.hiba.tamouili.controller;

import com.hiba.tamouili.dto.ClientProfileDTO;
import com.hiba.tamouili.dto.ClientProfileUpdateDTO;
import com.hiba.tamouili.dto.ClientRegisterDTO;
import com.hiba.tamouili.dto.ClientRegisterResponseDTO;
import com.hiba.tamouili.entity.Client;
import com.hiba.tamouili.repository.ClientRepository;
import com.hiba.tamouili.security.UserPrincipal;
import com.hiba.tamouili.service.ClientService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Map;

/**
 * Controller pour la gestion des clients
 */
@RestController
@RequestMapping("/api/client")
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
public class ClientController {

    private final ClientService clientService;
    private final ClientRepository clientRepository;
    private final PasswordEncoder passwordEncoder;

    // ─────────────────────────────────────────────────────────────────────────
    // POST /api/client/register  (public)
    // ─────────────────────────────────────────────────────────────────────────
    @PostMapping("/register")
    public ResponseEntity<ClientRegisterResponseDTO> registerClient(@RequestBody ClientRegisterDTO request) {
        try {
            if (clientService.existsByEmail(request.getEmail())) {
                return ResponseEntity.status(HttpStatus.CONFLICT).body(
                    ClientRegisterResponseDTO.builder()
                        .success(false)
                        .message("Un compte avec cet email existe déjà: " + request.getEmail())
                        .build()
                );
            }

            Client client = Client.builder()
                    .nom(request.getNom())
                    .prenom(request.getPrenom())
                    .email(request.getEmail())
                    .telephone(request.getTelephone())
                    .motDePasse(passwordEncoder.encode(request.getMotDePasse()))
                    .dateNaissance(LocalDate.parse(request.getDateNaissance(), DateTimeFormatter.ISO_LOCAL_DATE))
                    .adresse(request.getAdresse())
                    .cin(request.getCin())
                    .statutProfessionnel(request.getStatutProfessionnel())
                    .secteurTravail(request.getSecteurTravail())
                    .build();

            Client savedClient = clientService.createClient(client);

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
                ClientRegisterResponseDTO.builder().success(false).message("Erreur: " + e.getMessage()).build()
            );
        } catch (Exception e) {
            return ResponseEntity.internalServerError().body(
                ClientRegisterResponseDTO.builder().success(false).message("Erreur lors de l'inscription: " + e.getMessage()).build()
            );
        }
    }

    // ─────────────────────────────────────────────────────────────────────────
    // POST /api/client/check-email  (public)
    // ─────────────────────────────────────────────────────────────────────────
    @PostMapping("/check-email")
    public ResponseEntity<?> checkEmailAvailability(@RequestParam String email) {
        boolean exists = clientService.existsByEmail(email);
        return ResponseEntity.ok("{\"available\": " + !exists + "}");
    }

    // ─────────────────────────────────────────────────────────────────────────
    // GET /api/client/profile  (authenticated client)
    // ─────────────────────────────────────────────────────────────────────────
    @GetMapping("/profile")
    public ResponseEntity<?> getProfile(@AuthenticationPrincipal UserPrincipal principal) {
        if (principal == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("success", false, "message", "Non authentifié"));
        }

        return clientRepository.findById(principal.getId())
                .map(client -> ResponseEntity.ok(toProfileDTO(client)))
                .orElse(ResponseEntity.notFound().build());
    }

    // ─────────────────────────────────────────────────────────────────────────
    // PUT /api/client/profile  (authenticated client)
    // ─────────────────────────────────────────────────────────────────────────
    @PutMapping("/profile")
    public ResponseEntity<?> updateProfile(
            @AuthenticationPrincipal UserPrincipal principal,
            @RequestBody ClientProfileUpdateDTO dto) {

        if (principal == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("success", false, "message", "Non authentifié"));
        }

        // Validate CIN if provided
        if (dto.getCin() != null && !dto.getCin().isBlank()) {
            if (!dto.getCin().matches("\\d{8}")) {
                return ResponseEntity.badRequest()
                        .body(Map.of("success", false, "message", "Le CIN doit contenir exactement 8 chiffres."));
            }
            // Uniqueness check — exclude current client
            if (clientRepository.existsByCinAndIdClientNot(dto.getCin(), principal.getId())) {
                return ResponseEntity.status(HttpStatus.CONFLICT)
                        .body(Map.of("success", false, "message", "Ce CIN est déjà utilisé par un autre compte."));
            }
        }

        // Validate statutProfessionnel
        if (dto.getStatutProfessionnel() != null && !dto.getStatutProfessionnel().isBlank()) {
            if (!dto.getStatutProfessionnel().equals("GERANT") && !dto.getStatutProfessionnel().equals("NON_GERANT")) {
                return ResponseEntity.badRequest()
                        .body(Map.of("success", false, "message", "Statut professionnel invalide. Valeurs: GERANT, NON_GERANT"));
            }
        }

        // Validate secteurTravail
        if (dto.getSecteurTravail() != null && !dto.getSecteurTravail().isBlank()) {
            if (!dto.getSecteurTravail().equals("PRIVE") && !dto.getSecteurTravail().equals("PUBLIC")) {
                return ResponseEntity.badRequest()
                        .body(Map.of("success", false, "message", "Secteur de travail invalide. Valeurs: PRIVE, PUBLIC"));
            }
        }

        Client client = clientRepository.findById(principal.getId())
                .orElse(null);
        if (client == null) {
            return ResponseEntity.notFound().build();
        }

        // Apply updates — only non-null values
        if (dto.getTelephone()           != null) client.setTelephone(dto.getTelephone());
        if (dto.getAdresse()             != null) client.setAdresse(dto.getAdresse());
        if (dto.getDateNaissance()       != null) client.setDateNaissance(dto.getDateNaissance());
        if (dto.getCin()                 != null && !dto.getCin().isBlank()) client.setCin(dto.getCin());
        if (dto.getStatutProfessionnel() != null && !dto.getStatutProfessionnel().isBlank()) client.setStatutProfessionnel(dto.getStatutProfessionnel());
        if (dto.getSecteurTravail()      != null && !dto.getSecteurTravail().isBlank()) client.setSecteurTravail(dto.getSecteurTravail());

        Client saved = clientRepository.save(client);

        return ResponseEntity.ok(Map.of(
                "success", true,
                "message", "Profil mis à jour avec succès",
                "profile", toProfileDTO(saved)
        ));
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Helper
    // ─────────────────────────────────────────────────────────────────────────
    private ClientProfileDTO toProfileDTO(Client c) {
        return ClientProfileDTO.builder()
                .idClient(c.getIdClient())
                .nom(c.getNom())
                .prenom(c.getPrenom())
                .email(c.getEmail())
                .telephone(c.getTelephone())
                .adresse(c.getAdresse())
                .dateNaissance(c.getDateNaissance())
                .cin(c.getCin())
                .statutProfessionnel(c.getStatutProfessionnel())
                .secteurTravail(c.getSecteurTravail())
                .build();
    }
}
