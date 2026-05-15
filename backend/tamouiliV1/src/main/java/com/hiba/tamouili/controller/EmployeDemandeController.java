package com.hiba.tamouili.controller;

import com.hiba.tamouili.dto.ApiResponseDTO;
import com.hiba.tamouili.dto.DecisionDemandeDTO;
import com.hiba.tamouili.dto.AjustementFinancierDTO;
import com.hiba.tamouili.entity.Demande;
import com.hiba.tamouili.entity.Document;
import com.hiba.tamouili.entity.Employe;
import com.hiba.tamouili.entity.Simulation;
import com.hiba.tamouili.entity.StatutDemande;
import com.hiba.tamouili.entity.StatutDocument;
import com.hiba.tamouili.entity.TraitementDemande;
import com.hiba.tamouili.entity.TypeDocument;
import com.hiba.tamouili.repository.DemandeRepository;
import com.hiba.tamouili.repository.DocumentRepository;
import com.hiba.tamouili.repository.EmployeRepository;
import com.hiba.tamouili.repository.SimulationRepository;
import com.hiba.tamouili.repository.TraitementDemandeRepository;
import com.hiba.tamouili.repository.TypeDocumentRepository;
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
@PreAuthorize("hasAnyRole('EMPLOYEE', 'MANAGER', 'ADMIN')")
public class EmployeDemandeController {

    private final DemandeRepository demandeRepository;
    private final EmployeRepository employeRepository;
    private final SimulationRepository simulationRepository;
    private final DocumentRepository documentRepository;
    private final TypeDocumentRepository typeDocumentRepository;
    private final TraitementDemandeRepository traitementDemandeRepository;
    
    @Autowired
    private com.hiba.tamouili.service.NotificationService notificationService;

    /**
     * GET /api/employe/demandes - Get all demandes with filters
     * Query params: statut, dateFrom, dateTo, montantMin, montantMax, telephone, cin
     */
    @GetMapping
    public ResponseEntity<List<Map<String, Object>>> getAllDemandes(
            @RequestParam(required = false) String statut,
            @RequestParam(required = false) String dateFrom,
            @RequestParam(required = false) String dateTo,
            @RequestParam(required = false) BigDecimal montantMin,
            @RequestParam(required = false) BigDecimal montantMax,
            @RequestParam(required = false) String telephone,
            @RequestParam(required = false) String cin) {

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
                // Filtre par CIN
                .filter(d -> {
                    if (cin == null || cin.trim().isEmpty()) return true;
                    String demandeCin = d.getCin() != null ? d.getCin() : "";
                    return demandeCin.contains(cin.trim());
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
    @PreAuthorize("hasAnyRole('EMPLOYEE', 'MANAGER', 'ADMIN')")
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

            // VALIDATION 1: Check statut allows starting analysis
            // Accepte BROUILLON (demande soumise par client, pas encore traitée)
            // et EN_ATTENTE_DOCUMENTS (demande déjà prise en charge, documents complétés)
            log.info("🔍 Demande #{} current statut: {}", id, demande.getStatut());

            if (demande.getStatut() != StatutDemande.BROUILLON
                    && demande.getStatut() != StatutDemande.EN_ATTENTE_DOCUMENTS) {
                log.error("❌ Invalid statut: {}. Expected: BROUILLON or EN_ATTENTE_DOCUMENTS", demande.getStatut());
                return ResponseEntity.badRequest()
                        .body(ApiResponseDTO.builder()
                                .success(false)
                                .message("Seules les demandes en statut BROUILLON ou EN_ATTENTE_DOCUMENTS peuvent être mises en analyse. Statut actuel: " + demande.getStatut())
                                .build());
            }

            // ASSIGN OWNERSHIP — créer ou mettre à jour le TraitementDemande
            Employe employe = employeRepository.findById(employeeId)
                    .orElseThrow(() -> new RuntimeException("Employé non trouvé"));

            demande.setStatut(StatutDemande.EN_ANALYSE);
            demande.setDateModification(LocalDateTime.now());
            demandeRepository.save(demande);

            // Créer le TraitementDemande si inexistant
            TraitementDemande traitement = traitementDemandeRepository
                    .findByDemande_IdDemande(id)
                    .orElse(TraitementDemande.builder()
                            .demande(demande)
                            .build());
            traitement.setEmploye(employe);
            traitement.setDateTraitement(LocalDateTime.now());
            traitementDemandeRepository.save(traitement);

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

            // VALIDATION 1: Check current statut allows a decision
            // EN_ANALYSE : prise en charge normale
            // CLIENT_CONFIRME : client a confirmé la simulation finale → décision finale possible
            if (demande.getStatut() != StatutDemande.EN_ANALYSE
                    && demande.getStatut() != StatutDemande.CLIENT_CONFIRME) {
                return ResponseEntity.badRequest()
                        .body(ApiResponseDTO.builder()
                                .success(false)
                                .message("Seules les demandes en EN_ANALYSE ou CLIENT_CONFIRME peuvent faire l'objet d'une décision")
                                .build());
            }

            // VALIDATION 2: OWNERSHIP CHECK via TraitementDemande
            TraitementDemande traitement = traitementDemandeRepository
                    .findByDemande_IdDemande(id)
                    .orElse(null);

            if (traitement == null || traitement.getEmploye() == null) {
                return ResponseEntity.status(403)
                        .body(ApiResponseDTO.builder()
                                .success(false)
                                .message("Cette demande n'a pas encore été prise en charge")
                                .build());
            }

            if (!traitement.getEmploye().getId().equals(employeeId)) {
                Employe owner = traitement.getEmploye();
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
            if (newStatut != StatutDemande.ACCEPTEE &&
                    newStatut != StatutDemande.REFUSEE &&
                    newStatut != StatutDemande.EN_ATTENTE_DOCUMENTS) {
                return ResponseEntity.badRequest()
                        .body(ApiResponseDTO.builder()
                                .success(false)
                                .message("Transition non autorisée depuis EN_ANALYSE / CLIENT_CONFIRME")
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

            // APPLY DECISION — statut sur Demande
            demande.setStatut(newStatut);
            demande.setDateModification(LocalDateTime.now());

            // If accepted, calculate montantFinance if not set
            if (newStatut == StatutDemande.ACCEPTEE) {
                if (demande.getMontantFinance() == null && demande.getPrixVehicule() != null) {
                    BigDecimal apport = demande.getApport() != null ? demande.getApport() : BigDecimal.ZERO;
                    demande.setMontantFinance(demande.getPrixVehicule().subtract(apport));
                }
            }
            demandeRepository.save(demande);

            // Enregistrer la décision dans TraitementDemande
            traitement.setDecisionBanque(newStatut);
            traitement.setDecisionBanqueDate(LocalDateTime.now());
            if (dto.getCommentaire() != null && !dto.getCommentaire().trim().isEmpty()) {
                traitement.setCommentaireInterne(dto.getCommentaire().trim());
            }
            traitementDemandeRepository.save(traitement);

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

            // VALIDATION 1: Check statut allows acceptance
            // EN_ANALYSE      : prise en charge normale
            // CLIENT_CONFIRME : client a confirmé la simulation finale → acceptation finale possible
            if (demande.getStatut() != StatutDemande.EN_ANALYSE
                    && demande.getStatut() != StatutDemande.CLIENT_CONFIRME) {
                return ResponseEntity.badRequest()
                        .body(ApiResponseDTO.builder()
                                .success(false)
                                .message("Seules les demandes en EN_ANALYSE ou CLIENT_CONFIRME peuvent être acceptées. Statut actuel: " + demande.getStatut())
                                .build());
            }

            // VALIDATION 2: OWNERSHIP CHECK via TraitementDemande
            TraitementDemande traitementAjust = traitementDemandeRepository
                    .findByDemande_IdDemande(id)
                    .orElse(null);

            if (traitementAjust == null || traitementAjust.getEmploye() == null) {
                return ResponseEntity.status(403)
                        .body(ApiResponseDTO.builder()
                                .success(false)
                                .message("Cette demande n'a pas encore été prise en charge")
                                .build());
            }

            if (!traitementAjust.getEmploye().getId().equals(employeeId)) {
                Employe owner = traitementAjust.getEmploye();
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
            demande.setDateModification(LocalDateTime.now());
            demandeRepository.save(demande);

            // Enregistrer la décision dans TraitementDemande
            traitementAjust.setDecisionBanque(StatutDemande.ACCEPTEE);
            traitementAjust.setDecisionBanqueDate(LocalDateTime.now());
            if (ajustement.getCommentaire() != null && !ajustement.getCommentaire().trim().isEmpty()) {
                traitementAjust.setCommentaireInterne(ajustement.getCommentaire().trim());
            }
            traitementDemandeRepository.save(traitementAjust);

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

            // Stocker le commentaire dans TraitementDemande
            TraitementDemande traitementComm = traitementDemandeRepository
                    .findByDemande_IdDemande(id)
                    .orElseThrow(() -> new RuntimeException(
                            "Aucun traitement trouvé pour cette demande. Veuillez d'abord la prendre en charge."));
            traitementComm.setCommentaireInterne(commentaire);
            traitementDemandeRepository.save(traitementComm);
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
     * Helper method to convert Demande entity to response map.
     * Les données de traitement (employé, décision, simulation finale, commentaire)
     * sont lues depuis TraitementDemande.
     */
    private Map<String, Object> convertToResponseMap(Demande demande) {
        Map<String, Object> map = new HashMap<>();
        map.put("idDemande", demande.getIdDemande());
        map.put("statut", demande.getStatut().name());
        map.put("typeFinancement", demande.getTypeFinancement() != null ? demande.getTypeFinancement().name() : null);
        map.put("montantFinance", demande.getMontantFinance());
        map.put("prixVehicule", demande.getPrixVehicule());
        map.put("apport", demande.getApport());
        map.put("cin", demande.getCin());
        map.put("dateCreation", demande.getDateCreation());

        // Client info
        if (demande.getClient() != null) {
            map.put("clientNom", demande.getClient().getNom());
            map.put("clientPrenom", demande.getClient().getPrenom());
            map.put("clientEmail", demande.getClient().getEmail());
            map.put("clientTelephone", demande.getClient().getTelephone());
        }

        // Données de traitement — lues depuis TraitementDemande
        traitementDemandeRepository.findByDemande_IdDemande(demande.getIdDemande())
                .ifPresentOrElse(t -> {
                    // Employé responsable
                    if (t.getEmploye() != null) {
                        map.put("employeId", t.getEmploye().getId());
                        map.put("employeNom", t.getEmploye().getNom());
                        map.put("employePrenom", t.getEmploye().getPrenom());
                    }
                    // Décision bancaire
                    map.put("decisionBanque", t.getDecisionBanque() != null ? t.getDecisionBanque().name() : null);
                    map.put("dateTraitement", t.getDateTraitement());
                    map.put("commentaireInterne", t.getCommentaireInterne());
                    // Simulation finale
                    map.put("finalSimulationUploaded", Boolean.TRUE.equals(t.getFinalSimulationUploaded()));
                    // Décision client : null=en attente, true=confirmée, false=annulée
                    Boolean cd = t.getClientDecision();
                    map.put("clientDecision", cd == null ? "EN_ATTENTE" : (cd ? "CONFIRMEE" : "ANNULEE"));
                }, () -> {
                    // Pas encore de traitement
                    map.put("finalSimulationUploaded", false);
                    map.put("clientDecision", "EN_ATTENTE");
                    map.put("dateTraitement", null);
                    map.put("commentaireInterne", null);
                });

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
     * Signale un document comme manquant :
     * - Met à jour le statut du document existant en MANQUANT (ou crée un enregistrement virtuel)
     * - Notifie le client pour qu'il uploade le document
     */
    @PostMapping("/{demandeId}/signal-document-manquant")
    public ResponseEntity<ApiResponseDTO> signalerDocumentManquant(
            @PathVariable Long demandeId,
            @RequestBody Map<String, Object> body) {

        String nomDocument = (String) body.getOrDefault("nomDocument", "Document");
        Object typeDocIdObj = body.get("typeDocumentId");

        try {
            Demande demande = demandeRepository.findById(demandeId)
                    .orElseThrow(() -> new RuntimeException("Demande non trouvée"));

            // Mettre le document en MANQUANT si typeDocumentId fourni
            if (typeDocIdObj != null) {
                Long typeDocumentId = Long.valueOf(typeDocIdObj.toString());

                java.util.Optional<Document> existingDoc =
                        documentRepository.findByDemande_IdDemandeAndTypeDocument_IdTypeDoc(demandeId, typeDocumentId);

                if (existingDoc.isPresent()) {
                    // Document existe — le passer en MANQUANT
                    Document doc = existingDoc.get();
                    doc.setStatut(StatutDocument.MANQUANT);
                    doc.setCommentaire("Signalé manquant par l'employé");
                    documentRepository.save(doc);
                    log.info("📋 Document #{} mis en MANQUANT pour demande #{}", doc.getIdDocument(), demandeId);
                } else {
                    // Document n'existe pas encore — créer un enregistrement MANQUANT
                    TypeDocument typeDoc = typeDocumentRepository.findById(typeDocumentId).orElse(null);
                    if (typeDoc != null) {
                        Document newDoc = new Document();
                        newDoc.setDemande(demande);
                        newDoc.setClient(demande.getClient());
                        newDoc.setTypeDocument(typeDoc);
                        newDoc.setCheminFichier("MANQUANT");
                        newDoc.setStatut(StatutDocument.MANQUANT);
                        newDoc.setCommentaire("Signalé manquant par l'employé");
                        documentRepository.save(newDoc);
                        log.info("📋 Document MANQUANT créé pour type #{} demande #{}", typeDocumentId, demandeId);
                    }
                }
            }

            // Notifier le client
            Long clientId = demande.getClient().getIdClient();
            String sujet = "Document manquant : " + nomDocument;
            String contenu = "Le document « " + nomDocument + " » est manquant dans votre demande n°"
                    + demandeId + ". Veuillez le téléverser afin de poursuivre le traitement de votre demande.";
            notificationService.envoyerNotification(clientId, demandeId, contenu, sujet);

            log.info("📢 Document signalé manquant — demande #{}, document: {}", demandeId, nomDocument);

            return ResponseEntity.ok(ApiResponseDTO.builder()
                    .success(true)
                    .message("Document signalé comme manquant. Le client a été notifié.")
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
