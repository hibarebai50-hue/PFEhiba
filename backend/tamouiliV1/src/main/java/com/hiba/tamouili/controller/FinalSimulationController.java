package com.hiba.tamouili.controller;

import com.hiba.tamouili.entity.Demande;
import com.hiba.tamouili.entity.StatutDemande;
import com.hiba.tamouili.entity.TraitementDemande;
import com.hiba.tamouili.repository.DemandeRepository;
import com.hiba.tamouili.repository.TraitementDemandeRepository;
import com.hiba.tamouili.service.NotificationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.time.LocalDateTime;
import java.util.Map;
import java.util.UUID;

@RestController
@RequiredArgsConstructor
@Slf4j
@CrossOrigin(origins = "*")
public class FinalSimulationController {

    private final DemandeRepository demandeRepository;
    private final TraitementDemandeRepository traitementDemandeRepository;
    private final NotificationService notificationService;

    private static final String UPLOAD_DIR = "uploads/simulations/";

    // ── EMPLOYE : Upload simulation finale ──────────────────────────────────
    @PostMapping("/api/employe/demandes/{id}/final-simulation")
    public ResponseEntity<Map<String, Object>> uploadFinalSimulation(
            @PathVariable Long id,
            @RequestParam("file") MultipartFile file) {

        log.info("Uploading final simulation for demande #{}", id);
        try {
            Demande demande = demandeRepository.findById(id)
                    .orElseThrow(() -> new RuntimeException("Demande non trouvee: " + id));

            if (file.isEmpty()) {
                return ResponseEntity.badRequest()
                        .body(Map.of("success", false, "message", "Fichier vide"));
            }

            if (demande.getStatut() != StatutDemande.EN_ANALYSE) {
                return ResponseEntity.badRequest()
                        .body(Map.of(
                            "success", false,
                            "message", "Action impossible : la simulation finale ne peut être envoyée "
                                     + "que lorsque la demande est en cours d'analyse (EN_ANALYSE). "
                                     + "Statut actuel : " + demande.getStatut().name()
                        ));
            }

            // Récupérer le TraitementDemande existant (obligatoire à ce stade)
            TraitementDemande traitement = traitementDemandeRepository
                    .findByDemande_IdDemande(id)
                    .orElseThrow(() -> new RuntimeException(
                            "Aucun traitement trouvé pour cette demande. Veuillez d'abord la prendre en charge."));

            String ct = file.getContentType();
            if (ct == null || (!ct.equals("application/pdf") && !ct.equals("image/jpeg") && !ct.equals("image/png"))) {
                return ResponseEntity.badRequest()
                        .body(Map.of("success", false, "message", "Format non supporte. PDF, JPG ou PNG uniquement."));
            }

            Path uploadPath = Paths.get(UPLOAD_DIR);
            Files.createDirectories(uploadPath);
            String fileName = "sim_finale_" + id + "_" + UUID.randomUUID() + "_" + file.getOriginalFilename();
            Files.copy(file.getInputStream(), uploadPath.resolve(fileName), StandardCopyOption.REPLACE_EXISTING);

            // Stocker dans TraitementDemande
            traitement.setFinalSimulationPath(UPLOAD_DIR + fileName);
            traitement.setFinalSimulationUploaded(true);
            traitementDemandeRepository.save(traitement);

            demande.setDateModification(LocalDateTime.now());
            demandeRepository.save(demande);

            if (demande.getClient() != null) {
                notificationService.envoyerNotification(
                        demande.getClient().getIdClient(),
                        demande.getIdDemande(),
                        "La simulation finale de votre demande n° " + id
                                + " est disponible. Veuillez la consulter et confirmer ou annuler.",
                        "Simulation finale disponible");
            }

            return ResponseEntity.ok(Map.of(
                    "success", true,
                    "message", "Simulation finale uploadee. Le client a ete notifie."));

        } catch (IOException e) {
            return ResponseEntity.internalServerError()
                    .body(Map.of("success", false, "message", "Erreur fichier: " + e.getMessage()));
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest()
                    .body(Map.of("success", false, "message", e.getMessage()));
        }
    }

    // ── CLIENT : Telecharger simulation finale ───────────────────────────────
    @GetMapping("/api/client/demandes/{id}/final-simulation")
    public ResponseEntity<Resource> downloadFinalSimulation(@PathVariable Long id) {
        try {
            TraitementDemande traitement = traitementDemandeRepository
                    .findByDemande_IdDemande(id)
                    .orElse(null);

            if (traitement == null
                    || !Boolean.TRUE.equals(traitement.getFinalSimulationUploaded())
                    || traitement.getFinalSimulationPath() == null) {
                return ResponseEntity.notFound().build();
            }

            Path filePath = Paths.get(traitement.getFinalSimulationPath());
            Resource resource = new UrlResource(filePath.toUri());
            if (!resource.exists() || !resource.isReadable()) {
                return ResponseEntity.notFound().build();
            }

            String contentType = Files.probeContentType(filePath);
            if (contentType == null) contentType = "application/octet-stream";

            return ResponseEntity.ok()
                    .contentType(MediaType.parseMediaType(contentType))
                    .header(HttpHeaders.CONTENT_DISPOSITION,
                            "inline; filename=\"simulation_finale_" + id + "\"")
                    .body(resource);

        } catch (Exception e) {
            return ResponseEntity.internalServerError().build();
        }
    }

    // ── CLIENT : Confirmer la demande ────────────────────────────────────────
    @PostMapping("/api/client/demandes/{id}/confirmer")
    public ResponseEntity<Map<String, Object>> confirmerDemande(@PathVariable Long id) {
        log.info("Client confirming demande #{}", id);
        try {
            Demande demande = demandeRepository.findById(id)
                    .orElseThrow(() -> new RuntimeException("Demande non trouvee: " + id));

            TraitementDemande traitement = traitementDemandeRepository
                    .findByDemande_IdDemande(id)
                    .orElseThrow(() -> new RuntimeException("Aucun traitement trouvé pour cette demande."));

            if (!Boolean.TRUE.equals(traitement.getFinalSimulationUploaded())) {
                return ResponseEntity.badRequest()
                        .body(Map.of("success", false, "message", "La simulation finale n'est pas encore disponible."));
            }
            if (demande.getStatut() != StatutDemande.EN_ANALYSE) {
                return ResponseEntity.badRequest()
                        .body(Map.of("success", false, "message", "Action non autorisee pour ce statut."));
            }
            // null = EN_ATTENTE (aucune décision prise)
            if (traitement.getClientDecision() != null) {
                return ResponseEntity.badRequest()
                        .body(Map.of("success", false, "message", "Vous avez deja pris une decision."));
            }

            // client_decision = true → confirmée
            traitement.setClientDecision(true);
            traitement.setClientDecisionDate(LocalDateTime.now());
            traitementDemandeRepository.save(traitement);

            demande.setStatut(StatutDemande.CLIENT_CONFIRME);
            demande.setDateModification(LocalDateTime.now());
            demandeRepository.save(demande);

            // Notifier l'employé responsable
            if (traitement.getEmploye() != null) {
                notificationService.notifyEmployeOfDecision(
                        traitement.getEmploye().getId(),
                        demande.getIdDemande(),
                        "Le client a confirme la simulation finale pour la demande n° " + id);
            }

            return ResponseEntity.ok(Map.of(
                    "success", true,
                    "message", "Demande confirmee avec succes. L'employe a ete notifie."));

        } catch (RuntimeException e) {
            return ResponseEntity.badRequest()
                    .body(Map.of("success", false, "message", e.getMessage()));
        }
    }

    // ── CLIENT : Annuler la demande ──────────────────────────────────────────
    @PostMapping("/api/client/demandes/{id}/annuler")
    public ResponseEntity<Map<String, Object>> annulerDemande(@PathVariable Long id) {
        log.info("Client cancelling demande #{}", id);
        try {
            Demande demande = demandeRepository.findById(id)
                    .orElseThrow(() -> new RuntimeException("Demande non trouvee: " + id));

            TraitementDemande traitement = traitementDemandeRepository
                    .findByDemande_IdDemande(id)
                    .orElseThrow(() -> new RuntimeException("Aucun traitement trouvé pour cette demande."));

            if (!Boolean.TRUE.equals(traitement.getFinalSimulationUploaded())) {
                return ResponseEntity.badRequest()
                        .body(Map.of("success", false, "message", "La simulation finale n'est pas encore disponible."));
            }
            if (demande.getStatut() != StatutDemande.EN_ANALYSE) {
                return ResponseEntity.badRequest()
                        .body(Map.of("success", false, "message", "Action non autorisee pour ce statut."));
            }
            if (traitement.getClientDecision() != null) {
                return ResponseEntity.badRequest()
                        .body(Map.of("success", false, "message", "Vous avez deja pris une decision."));
            }

            // client_decision = false → annulée
            traitement.setClientDecision(false);
            traitement.setClientDecisionDate(LocalDateTime.now());
            traitementDemandeRepository.save(traitement);

            demande.setStatut(StatutDemande.ANNULEE_PAR_CLIENT);
            demande.setDateModification(LocalDateTime.now());
            demandeRepository.save(demande);

            // Notifier l'employé responsable
            if (traitement.getEmploye() != null) {
                notificationService.notifyEmployeOfDecision(
                        traitement.getEmploye().getId(),
                        demande.getIdDemande(),
                        "Le client a annule la demande n° " + id);
            }

            return ResponseEntity.ok(Map.of(
                    "success", true,
                    "message", "Demande annulee. L'employe a ete notifie."));

        } catch (RuntimeException e) {
            return ResponseEntity.badRequest()
                    .body(Map.of("success", false, "message", e.getMessage()));
        }
    }
}
