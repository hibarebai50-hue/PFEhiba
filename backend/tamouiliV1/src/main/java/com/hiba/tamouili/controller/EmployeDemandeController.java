package com.hiba.tamouili.controller;

import com.hiba.tamouili.dto.ApiResponseDTO;
import com.hiba.tamouili.dto.DecisionDemandeDTO;
import com.hiba.tamouili.dto.AjustementFinancierDTO;
import com.hiba.tamouili.entity.Demande;
import com.hiba.tamouili.entity.Employe;
import com.hiba.tamouili.entity.Simulation;
import com.hiba.tamouili.entity.StatutDemande;
import com.hiba.tamouili.repository.DemandeRepository;
import com.hiba.tamouili.repository.EmployeRepository;
import com.hiba.tamouili.repository.SimulationRepository;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * NEW Employee Demande Controller - FROM SCRATCH
 * Clean implementation with strict security and workflow
 */
@RestController
@RequestMapping("/api/employe/demandes")
@RequiredArgsConstructor
@Slf4j
@PreAuthorize("hasAnyRole('EMPLOYEE', 'MANAGER')")
public class EmployeDemandeController {

    private final DemandeRepository demandeRepository;
    private final EmployeRepository employeRepository;
    private final SimulationRepository simulationRepository;
    
    @Autowired
    private com.hiba.tamouili.service.NotificationService notificationService;

    /**
     * GET /api/employe/demandes - Get all demandes with filters
     * Query params: statut, dateFrom, dateTo, montantMin, montantMax, telephone
     */
    @GetMapping
    public ResponseEntity<List<Map<String, Object>>> getAllDemandes(
            @RequestParam(required = false) String statut,
            @RequestParam(required = false) String dateFrom,
            @RequestParam(required = false) String dateTo,
            @RequestParam(required = false) BigDecimal montantMin,
            @RequestParam(required = false) BigDecimal montantMax,
            @RequestParam(required = false) String telephone) {

        log.info("📋 Employee requesting demandes with filters");

        List<Demande> demandes = demandeRepository.findAll();

        // Apply filters
        List<Demande> filtered = demandes.stream()
                .filter(d -> statut == null || d.getStatut().name().equals(statut))
                .filter(d -> {
                    if (dateFrom == null || d.getDateCreation() == null)
                        return true;
                    return !d.getDateCreation().isBefore(java.time.LocalDateTime.parse(dateFrom + "T00:00:00"));
                })
                .filter(d -> {
                    if (dateTo == null || d.getDateCreation() == null)
                        return true;
                    return !d.getDateCreation().isAfter(java.time.LocalDateTime.parse(dateTo + "T23:59:59"));
                })
                .filter(d -> {
                    BigDecimal montant = d.getMontantFinance() != null ? d.getMontantFinance() : d.getPrixVehicule();
                    if (montant == null || (montantMin == null && montantMax == null))
                        return true;
                    if (montantMin != null && montant.compareTo(montantMin) < 0)
                        return false;
                    if (montantMax != null && montant.compareTo(montantMax) > 0)
                        return false;
                    return true;
                })
                .filter(d -> {
                    if (telephone == null || telephone.isEmpty() || d.getClient() == null)
                        return true;
                    String clientTel = d.getClient().getTelephone() != null ? d.getClient().getTelephone() : "";
                    return clientTel.contains(telephone);
                })
                .collect(Collectors.toList());

        List<Map<String, Object>> response = filtered.stream()
                .map(this::convertToResponseMap)
                .collect(Collectors.toList());

        return ResponseEntity.ok(response);
    }

    /**
     * GET /api/employe/demandes/{id} - Get single demande details
     */
    @GetMapping("/{id}")
    public ResponseEntity<Map<String, Object>> getDemandeById(@PathVariable Long id) {
        log.info("📄 Employee requesting demande #{}", id);

        Demande demande = demandeRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Demande non trouvée"));

        return ResponseEntity.ok(convertToResponseMap(demande));
    }

    /**
     * PUT /api/employe/demandes/{id}/start-analysis
     * Start analysis of a BROUILLON demande
     * Sets ownership to current employee
     */
    @PutMapping("/{id}/start-analysis")
    @PreAuthorize("hasRole('EMPLOYEE')")
    public ResponseEntity<ApiResponseDTO> startAnalysis(
            @PathVariable Long id,
            @RequestBody Map<String, Long> request) {

        log.info("🚀 Employee {} starting analysis of demande #{}", request.get("employeeId"), id);

        try {
            Demande demande = demandeRepository.findById(id)
                    .orElseThrow(() -> new RuntimeException("Demande non trouvée"));

            Long employeeId = request.get("employeeId");
            log.info("🔍 Received employeeId: {}", employeeId);

            if (employeeId == null) {
                log.error("❌ employeeId is null in request body");
                return ResponseEntity.badRequest()
                        .body(ApiResponseDTO.builder()
                                .success(false)
                                .message("employeeId est obligatoire")
                                .build());
            }

            // VALIDATION 1: Check statut is BROUILLON
            log.info("🔍 Demande #{} current statut: {}", id, demande.getStatut());

            if (demande.getStatut() != StatutDemande.BROUILLON) {
                log.error("❌ Invalid statut: {}. Expected: BROUILLON", demande.getStatut());
                return ResponseEntity.badRequest()
                        .body(ApiResponseDTO.builder()
                                .success(false)
                                .message("Seules les demandes en statut BROUILLON peuvent être mises en analyse")
                                .build());
            }

            // ASSIGN OWNERSHIP
            Employe employe = employeRepository.findById(employeeId)
                    .orElseThrow(() -> new RuntimeException("Employé non trouvé"));

            demande.setEmploye(employe);
            demande.setStatut(StatutDemande.EN_ANALYSE);
            demande.setDateModification(LocalDateTime.now());

            demandeRepository.save(demande);

            log.info("✅ Demande #{} assigned to employee {} and set to EN_ANALYSE", id, employeeId);

            return ResponseEntity.ok(ApiResponseDTO.builder()
                    .success(true)
                    .message("Demande mise en analyse avec succès")
                    .data(Map.of(
                            "statut", StatutDemande.EN_ANALYSE.name(),
                            "employeeId", employeeId))
                    .build());

        } catch (RuntimeException e) {
            log.error("❌ Error starting analysis: {}", e.getMessage());
            return ResponseEntity.badRequest()
                    .body(ApiResponseDTO.builder()
                            .success(false)
                            .message(e.getMessage())
                            .build());
        }
    }

    /**
     * PUT /api/employe/demandes/{id}/decision
     * Make decision on a demande (ACCEPTEE, REFUSEE, or EN_ATTENTE_DOCUMENTS)
     */
    @PutMapping("/{id}/decision")
    public ResponseEntity<ApiResponseDTO> makeDecision(
            @PathVariable Long id,
            @Valid @RequestBody DecisionDemandeDTO dto,
            @RequestParam Long employeeId) {

        log.info("⚖️ Employee {} making decision on demande #{}: {}", employeeId, id, dto.getDecision());

        try {
            Demande demande = demandeRepository.findById(id)
                    .orElseThrow(() -> new RuntimeException("Demande non trouvée"));

            // VALIDATION 1: Check current statut is EN_ANALYSE
            if (demande.getStatut() != StatutDemande.EN_ANALYSE) {
                return ResponseEntity.badRequest()
                        .body(ApiResponseDTO.builder()
                                .success(false)
                                .message("Seules les demandes en EN_ANALYSE peuvent faire l'objet d'une décision")
                                .build());
            }

            // VALIDATION 2: OWNERSHIP CHECK (CRITICAL SECURITY)
            if (demande.getEmploye() == null) {
                return ResponseEntity.status(403)
                        .body(ApiResponseDTO.builder()
                                .success(false)
                                .message("Cette demande n'a pas encore été prise en charge")
                                .build());
            }

            if (!demande.getEmploye().getId().equals(employeeId)) {
                Employe owner = demande.getEmploye();
                String message = String.format(
                        "Cette demande est déjà prise en charge par %s %s",
                        owner.getPrenom(),
                        owner.getNom());
                return ResponseEntity.status(403)
                        .body(ApiResponseDTO.builder()
                                .success(false)
                                .message(message)
                                .build());
            }

            // VALIDATION 3: Check decision is valid
            StatutDemande newStatut;
            try {
                newStatut = StatutDemande.valueOf(dto.getDecision());
            } catch (IllegalArgumentException e) {
                return ResponseEntity.badRequest()
                        .body(ApiResponseDTO.builder()
                                .success(false)
                                .message("Décision invalide. Utilisez: ACCEPTEE, REFUSEE, ou EN_ATTENTE_DOCUMENTS")
                                .build());
            }

            // VALIDATION 4: Check transition is allowed
            // From EN_ANALYSE, only these transitions are allowed:
            if (newStatut != StatutDemande.ACCEPTEE &&
                    newStatut != StatutDemande.REFUSEE &&
                    newStatut != StatutDemande.EN_ATTENTE_DOCUMENTS) {
                return ResponseEntity.badRequest()
                        .body(ApiResponseDTO.builder()
                                .success(false)
                                .message("Transition non autorisée depuis EN_ANALYSE")
                                .build());
            }

            // VALIDATION 5: Commentaire obligatoire pour REFUSEE
            if (newStatut == StatutDemande.REFUSEE) {
                if (dto.getCommentaire() == null || dto.getCommentaire().trim().isEmpty()) {
                    return ResponseEntity.badRequest()
                            .body(ApiResponseDTO.builder()
                                    .success(false)
                                    .message("Le commentaire est obligatoire pour un refus")
                                    .build());
                }
            }

            // APPLY DECISION
            demande.setStatut(newStatut);
            demande.setDateTraitement(LocalDateTime.now());
            demande.setDateModification(LocalDateTime.now());

            // Save commentaire if provided
            if (dto.getCommentaire() != null && !dto.getCommentaire().trim().isEmpty()) {
                demande.setCommentaireInterne(dto.getCommentaire());
            }

            // If accepted, calculate montantFinance if not set
            if (newStatut == StatutDemande.ACCEPTEE) {
                if (demande.getMontantFinance() == null && demande.getPrixVehicule() != null) {
                    BigDecimal apport = demande.getApport() != null ? demande.getApport() : BigDecimal.ZERO;
                    BigDecimal montantFinance = demande.getPrixVehicule().subtract(apport);
                    demande.setMontantFinance(montantFinance);
                }
            }

            demandeRepository.save(demande);

            log.info("✅ Decision applied: Demande #{} → {}", id, newStatut);

            return ResponseEntity.ok(ApiResponseDTO.builder()
                    .success(true)
                    .message("Décision enregistrée avec succès")
                    .data(Map.of("statut", newStatut.name()))
                    .build());

        } catch (RuntimeException e) {
            log.error("❌ Error making decision: {}", e.getMessage());
            return ResponseEntity.badRequest()
                    .body(ApiResponseDTO.builder()
                            .success(false)
                            .message(e.getMessage())
                            .build());
        }
    }

    /**
     * PUT /api/employe/demandes/{id}/ajustement-et-acceptation
     * Adjust financial data AND accept the demande in one step
     * This endpoint:
     * 1. Updates DEMANDE financial fields
     * 2. Updates SIMULATION financial fields
     * 3. Changes statut to ACCEPTEE
     */
    @PutMapping("/{id}/ajustement-et-acceptation")
    public ResponseEntity<ApiResponseDTO> ajusterEtAccepter(
            @PathVariable Long id,
            @Valid @RequestBody AjustementFinancierDTO ajustement,
            @RequestParam Long employeeId) {

        log.info("💰 Employee {} adjusting and accepting demande #{}", employeeId, id);

        try {
            // Find demande
            Demande demande = demandeRepository.findById(id)
                    .orElseThrow(() -> new RuntimeException("Demande non trouvée"));

            // VALIDATION 1: Check statut is CLIENT_CONFIRME
            if (demande.getStatut() != StatutDemande.CLIENT_CONFIRME) {
                return ResponseEntity.badRequest()
                        .body(ApiResponseDTO.builder()
                                .success(false)
                                .message("Seules les demandes CONFIRMEE_PAR_CLIENT peuvent être acceptées")
                                .build());
            }

            // VALIDATION 2: OWNERSHIP CHECK
            if (demande.getEmploye() == null) {
                return ResponseEntity.status(403)
                        .body(ApiResponseDTO.builder()
                                .success(false)
                                .message("Cette demande n'a pas encore été prise en charge")
                                .build());
            }

            if (!demande.getEmploye().getId().equals(employeeId)) {
                Employe owner = demande.getEmploye();
                String message = String.format(
                        "Cette demande est déjà prise en charge par %s %s",
                        owner.getPrenom(),
                        owner.getNom());
                return ResponseEntity.status(403)
                        .body(ApiResponseDTO.builder()
                                .success(false)
                                .message(message)
                                .build());
            }

            // UPDATE PARTIE A - DEMANDE FIELDS
            if (ajustement.getPrixVehicule() != null) {
                demande.setPrixVehicule(ajustement.getPrixVehicule());
            }
            if (ajustement.getCoutTotalIndicatif() != null) {
                demande.setCoutTotalIndicatif(ajustement.getCoutTotalIndicatif());
            }
            if (ajustement.getMontantFinance() != null) {
                demande.setMontantFinance(ajustement.getMontantFinance());
            }
            if (ajustement.getMensualiteEstimee() != null) {
                demande.setMensualiteEstimee(ajustement.getMensualiteEstimee());
            }
            if (ajustement.getTauxEndettement() != null) {
                demande.setTauxEndettement(ajustement.getTauxEndettement());
            }

            // UPDATE PARTIE B - SIMULATION FIELDS
            if (demande.getSimulation() != null) {
                Simulation simulation = demande.getSimulation();
                
                if (ajustement.getApportPropre() != null) {
                    simulation.setApportPropre(ajustement.getApportPropre());
                }
                if (ajustement.getFraisDossier() != null) {
                    simulation.setFraisDossier(ajustement.getFraisDossier());
                }
                if (ajustement.getTotalPrixAcquisition() != null) {
                    simulation.setTotalPrixAcquisition(ajustement.getTotalPrixAcquisition());
                }
                if (ajustement.getMontantFinanceSimulation() != null) {
                    simulation.setMontantFinance(ajustement.getMontantFinanceSimulation());
                }
                if (ajustement.getMensualite() != null) {
                    simulation.setMensualite(ajustement.getMensualite());
                }
                if (ajustement.getMensualiteAutres() != null) {
                    simulation.setMensualiteAutres(ajustement.getMensualiteAutres());
                }
                if (ajustement.getRevenuMensuel() != null) {
                    simulation.setRevenuMensuel(ajustement.getRevenuMensuel());
                }
                if (ajustement.getTauxEndettementSimulation() != null) {
                    simulation.setTauxEndettement(ajustement.getTauxEndettementSimulation());
                }
                
                simulationRepository.save(simulation);
            }

            // UPDATE DECISION & STATUS
            demande.setStatut(StatutDemande.ACCEPTEE);
            demande.setDateTraitement(LocalDateTime.now());
            demande.setDateModification(LocalDateTime.now());
            
            if (ajustement.getCommentaire() != null && !ajustement.getCommentaire().trim().isEmpty()) {
                demande.setCommentaireInterne(ajustement.getCommentaire());
            }

            demandeRepository.save(demande);

            log.info("✅ Demande #{} ajusted and accepted successfully", id);

            // Notify client
            if (demande.getClient() != null) {
                notificationService.envoyerNotificationDecisionFinale(
                        demande.getClient().getIdClient(),
                        id,
                        "ACCEPTEE");
            }

            return ResponseEntity.ok(ApiResponseDTO.builder()
                    .success(true)
                    .message("Données financières ajustées et demande acceptée avec succès")
                    .data(Map.of(
                            "statut", StatutDemande.ACCEPTEE.name(),
                            "idDemande", id))
                    .build());

        } catch (RuntimeException e) {
            log.error("❌ Error adjusting and accepting demande: {}", e.getMessage());
            return ResponseEntity.badRequest()
                    .body(ApiResponseDTO.builder()
                            .success(false)
                            .message(e.getMessage())
                            .build());
        }
    }

    /**
     * PUT /api/employe/demandes/{id}/commentaire
     * Save internal comment and notify client
     */
    @PutMapping("/{id}/commentaire")
    public ResponseEntity<ApiResponseDTO> saveCommentaire(
            @PathVariable Long id,
            @RequestBody Map<String, String> request) {

        log.info("Saving internal comment for demande #{}", id);

        try {
            Demande demande = demandeRepository.findById(id)
                    .orElseThrow(() -> new RuntimeException("Demande non trouvee"));

            String commentaire = request.getOrDefault("commentaire", "").trim();
            if (commentaire.isEmpty()) {
                return ResponseEntity.badRequest().body(ApiResponseDTO.builder()
                        .success(false)
                        .message("Le commentaire ne peut pas etre vide")
                        .build());
            }

            demande.setCommentaireInterne(commentaire);
            demande.setDateModification(LocalDateTime.now());
            demandeRepository.save(demande);

            // Notify client
            if (demande.getClient() != null) {
                notificationService.envoyerNotification(
                        demande.getClient().getIdClient(),
                        demande.getIdDemande(),
                        "Un commentaire a ete ajoute a votre demande par notre equipe.",
                        "Commentaire sur votre demande"
                );
            }

            log.info("Comment saved for demande #{}", id);
            return ResponseEntity.ok(ApiResponseDTO.builder()
                    .success(true)
                    .message("Commentaire enregistre avec succes")
                    .build());

        } catch (RuntimeException e) {
            log.error("Error saving comment: {}", e.getMessage());
            return ResponseEntity.badRequest().body(ApiResponseDTO.builder()
                    .success(false)
                    .message(e.getMessage())
                    .build());
        }
    }

    /**
     * Helper method to convert Demande entity to response map
     */
    private Map<String, Object> convertToResponseMap(Demande demande) {
        Map<String, Object> map = new HashMap<>();
        map.put("idDemande", demande.getIdDemande());
        map.put("statut", demande.getStatut().name());
        map.put("typeFinancement", demande.getTypeFinancement() != null ? demande.getTypeFinancement().name() : null);
        map.put("montantFinance", demande.getMontantFinance());
        map.put("prixVehicule", demande.getPrixVehicule());
        map.put("apport", demande.getApport());
        map.put("dateCreation", demande.getDateCreation());
        map.put("dateTraitement", demande.getDateTraitement());
        map.put("commentaireInterne", demande.getCommentaireInterne());
        // Simulation finale
        map.put("finalSimulationUploaded", Boolean.TRUE.equals(demande.getFinalSimulationUploaded()));
        map.put("clientDecision", demande.getClientDecision() != null
                ? demande.getClientDecision().name() : "EN_ATTENTE");

        // Client info
        if (demande.getClient() != null) {
            map.put("clientNom", demande.getClient().getNom());
            map.put("clientPrenom", demande.getClient().getPrenom());
            map.put("clientEmail", demande.getClient().getEmail());
            map.put("clientTelephone", demande.getClient().getTelephone());
        }

        // Employee info (ownership)
        if (demande.getEmploye() != null) {
            map.put("employeId", demande.getEmploye().getId());
            map.put("employeNom", demande.getEmploye().getNom());
            map.put("employePrenom", demande.getEmploye().getPrenom());
        }

        // Simulation data
        if (demande.getSimulation() != null) {
            map.put("simulation", convertSimulationToMap(demande.getSimulation()));
        }

        return map;
    }

    /**
     * Convert Simulation entity to map
     */
    private Map<String, Object> convertSimulationToMap(Simulation sim) {
        Map<String, Object> map = new HashMap<>();

        // Client input
        map.put("puissanceFiscale", sim.getPuissanceFiscale());
        map.put("typeVehicule", sim.getTypeVehicule());
        map.put("statutProfessionnel", sim.getStatutProfessionnel());
        map.put("secteurTravail", sim.getSecteurTravail());
        map.put("totalPrixAcquisition", sim.getTotalPrixAcquisition());
        map.put("apportPropre", sim.getApportPropre());
        map.put("revenuMensuel", sim.getRevenuMensuel());
        map.put("mensualiteAutres", sim.getMensualiteAutres());
        map.put("dureeAnnees", sim.getDureeAnnees());

        // Results
        map.put("mensualite", sim.getMensualite());
        map.put("montantFinance", sim.getMontantFinance());
        map.put("fraisDossier", sim.getFraisDossier());
        map.put("tauxEndettement", sim.getTauxEndettement());

        return map;
    }

    /**
     * POST /api/employe/demandes/{demandeId}/signal-document-manquant
     * Signal a missing document and send an explicit notification to the client
     */
    @PostMapping("/{demandeId}/signal-document-manquant")
    public ResponseEntity<ApiResponseDTO> signalerDocumentManquant(
            @PathVariable Long demandeId,
            @RequestBody Map<String, String> body) {

        String nomDocument = body.getOrDefault("nomDocument", "Document");

        try {
            Demande demande = demandeRepository.findById(demandeId)
                    .orElseThrow(() -> new RuntimeException("Demande non trouvée"));

            Long clientId = demande.getClient().getIdClient();

            String sujet = "Document manquant : " + nomDocument;
            String contenu = "Le document « " + nomDocument + " » est manquant dans votre demande n°"
                    + demandeId + ". Veuillez le téléverser afin de poursuivre le traitement de votre demande.";

            notificationService.envoyerNotification(clientId, demandeId, contenu, sujet);

            log.info("📢 Notification document manquant envoyée — demande #{}, document: {}", demandeId, nomDocument);

            return ResponseEntity.ok(ApiResponseDTO.builder()
                    .success(true)
                    .message("Notification envoyée au client")
                    .build());

        } catch (Exception e) {
            log.error("❌ Erreur signal document manquant: {}", e.getMessage());
            return ResponseEntity.badRequest()
                    .body(ApiResponseDTO.builder()
                            .success(false)
                            .message(e.getMessage())
                            .build());
        }
    }
}
