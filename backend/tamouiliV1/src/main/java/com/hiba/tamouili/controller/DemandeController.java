package com.hiba.tamouili.controller;

import com.hiba.tamouili.dto.CreateDemandeRequestDTO;
import com.hiba.tamouili.dto.DemandeResponseDTO;
import com.hiba.tamouili.dto.DocumentUploadDTO;
import com.hiba.tamouili.dto.SimulationRequestDTO;
import com.hiba.tamouili.dto.SimulationResponseDTO;
import com.hiba.tamouili.entity.Demande;
import com.hiba.tamouili.entity.StatutDemande;
import com.hiba.tamouili.entity.TraitementDemande;
import com.hiba.tamouili.entity.TypeFinancement;
import com.hiba.tamouili.repository.TraitementDemandeRepository;
import com.hiba.tamouili.security.UserPrincipal;
import com.hiba.tamouili.service.DemandeService;
import com.hiba.tamouili.service.DocumentService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Controller pour la gestion des demandes de financement
 */
@RestController
@RequestMapping("/api/demandes")
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
public class DemandeController {

    private final DemandeService demandeService;
    private final DocumentService documentService;
    private final TraitementDemandeRepository traitementDemandeRepository;

    /**
     * POST /api/demandes/submit
     * ─────────────────────────────────────────────────────────────────────────
     * Point d'entrée UNIQUE pour la création définitive d'une demande.
     * Reçoit un JSON avec les données de la demande + les noms de fichiers.
     * Les fichiers réels sont stockés localement côté frontend (pas de binaire ici).
     * Crée la demande ET les métadonnées documents dans une seule transaction.
     * Statut résultant : BROUILLON
     */
    @PostMapping("/submit")
    @Transactional
    public ResponseEntity<?> submitDemande(@RequestBody SubmitDemandeRequestDTO request) {
        try {
            // ── 1. Créer la demande (statut = BROUILLON) ───────────────────
            CreateDemandeRequestDTO dto = CreateDemandeRequestDTO.builder()
                    .clientId(request.getClientId())
                    .typeFinancement(TypeFinancement.valueOf(request.getTypeFinancement()))
                    .prixVehicule(request.getPrixVehicule())
                    .apport(request.getApport())
                    .revenuBrut(request.getRevenuBrut())
                    .dureeRemboursement(request.getDureeRemboursement())
                    .montantFinance(request.getMontantFinance())
                    .mensualiteEstimee(request.getMensualiteEstimee())
                    .tauxEndettement(request.getTauxEndettement())
                    .scoring(request.getScoring())
                    .coutTotalIndicatif(request.getCoutTotalIndicatif())
                    .puissanceFiscale(request.getPuissanceFiscale())
                    .typeVehicule(request.getTypeVehicule())
                    .statutProfessionnel(request.getStatutProfessionnel())
                    .secteurTravail(request.getSecteurTravail())
                    .totalPrixAcquisition(request.getTotalPrixAcquisition())
                    .apportPropre(request.getApportPropre())
                    .revenuMensuel(request.getRevenuMensuel())
                    .mensualiteAutres(request.getMensualiteAutres())
                    .dureeAnnees(request.getDureeAnnees())
                    .mensualite(request.getMensualite())
                    .fraisDossier(request.getFraisDossier())
                    .build();

            Demande demande = demandeService.createDemande(dto);
            Long demandeId = demande.getIdDemande();

            // ── 2. Enregistrer les métadonnées des documents ───────────────
            if (request.getDocuments() != null) {
                for (SubmitDemandeRequestDTO.DocumentInfo docInfo : request.getDocuments()) {
                    DocumentUploadDTO uploadDTO = DocumentUploadDTO.builder()
                            .demandeId(demandeId)
                            .typeDocumentId(docInfo.getTypeDocumentId())
                            .fileName(docInfo.getFileName())
                            .build();
                    documentService.uploadDocument(uploadDTO);
                }
            }

            return ResponseEntity.ok(Map.of(
                    "success", true,
                    "idDemande", demandeId,
                    "statut", demande.getStatut().name(),
                    "message", "Demande soumise avec succès"
            ));

        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of(
                    "success", false,
                    "message", "Erreur lors de la soumission: " + e.getMessage()
            ));
        }
    }

    /**
     * DTO interne pour la soumission finale
     */
    @lombok.Data
    public static class SubmitDemandeRequestDTO {
        private Long clientId;
        private String typeFinancement;
        private BigDecimal prixVehicule;
        private BigDecimal apport;
        private BigDecimal revenuBrut;
        private Integer dureeRemboursement;
        private BigDecimal montantFinance;
        private BigDecimal mensualiteEstimee;
        private BigDecimal tauxEndettement;
        private String scoring;
        private BigDecimal coutTotalIndicatif;
        private Integer puissanceFiscale;
        private String typeVehicule;
        private String statutProfessionnel;
        private String secteurTravail;
        private BigDecimal totalPrixAcquisition;
        private BigDecimal apportPropre;
        private BigDecimal revenuMensuel;
        private BigDecimal mensualiteAutres;
        private Integer dureeAnnees;
        private BigDecimal mensualite;
        private BigDecimal fraisDossier;
        private java.util.List<DocumentInfo> documents;

        @lombok.Data
        public static class DocumentInfo {
            private Long typeDocumentId;
            private String fileName;
        }
    }

    /**
     * POST /api/demandes/simulate
     * Effectuer une simulation de financement
     */
    @PostMapping("/simulate")
    public ResponseEntity<SimulationResponseDTO> simulateFinancement(@RequestBody SimulationRequestDTO request) {
        try {
            SimulationResponseDTO result = demandeService.simulateFinancement(request);
            return ResponseEntity.ok(result);
        } catch (Exception e) {
            return ResponseEntity.status(500).body(
                SimulationResponseDTO.builder()
                    .messageExplicatif("Erreur: " + e.getMessage())
                    .build()
            );
        }
    }

    /**
     * POST /api/demandes
     * Créer une nouvelle demande de financement
     */
    @PostMapping
    public ResponseEntity<DemandeResponseDTO> createDemande(@RequestBody CreateDemandeRequestDTO request) {
        try {
            Demande demande = demandeService.createDemande(request);
            
            DemandeResponseDTO response = DemandeResponseDTO.builder()
                .idDemande(demande.getIdDemande())
                .statut(demande.getStatut())
                .scoring(demande.getScoring())
                .dateCreation(demande.getDateCreation())
                .build();
            
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            return ResponseEntity.status(500).build();
        }
    }

    /**
     * GET /api/demandes/my-demandes
     * Récupérer toutes les demandes du client connecté
     */
    @GetMapping("/my-demandes")
    public ResponseEntity<List<DemandeResponseDTO>> getMyDemandes(Authentication authentication) {
        UserPrincipal userPrincipal = (UserPrincipal) authentication.getPrincipal();
        
        List<Demande> demandes = demandeService.getDemandesByClientId(userPrincipal.getId());
        
        List<DemandeResponseDTO> response = demandes.stream()
            .map(demande -> DemandeResponseDTO.builder()
                .idDemande(demande.getIdDemande())
                .statut(demande.getStatut())
                .scoring(demande.getScoring())
                .dateCreation(demande.getDateCreation())
                .typeFinancement(demande.getTypeFinancement())
                .montantFinance(demande.getMontantFinance())
                .mensualiteEstimee(demande.getMensualiteEstimee())
                .prixVehicule(demande.getPrixVehicule())
                .build())
            .collect(Collectors.toList());
        
        return ResponseEntity.ok(response);
    }

    /**
     * GET /api/demandes/{id}
     * Récupérer une demande par son ID (avec données client et simulation)
     */
    @GetMapping("/{id}")
    public ResponseEntity<?> getDemandeById(@PathVariable Long id) {
        try {
            Demande demande = demandeService.getDemandeById(id)
                .orElseThrow(() -> new RuntimeException("Demande non trouvée"));
            
            // Build response with client and simulation data
            java.util.Map<String, Object> response = new java.util.HashMap<>();
            response.put("idDemande", demande.getIdDemande());
            response.put("statut", demande.getStatut());
            response.put("scoring", demande.getScoring());
            response.put("dateCreation", demande.getDateCreation());
            response.put("typeFinancement", demande.getTypeFinancement());
            response.put("montantFinance", demande.getMontantFinance());
            response.put("mensualiteEstimee", demande.getMensualiteEstimee());
            response.put("prixVehicule", demande.getPrixVehicule());
            // Simulation finale et décision client — lus depuis TraitementDemande
            TraitementDemande traitement = traitementDemandeRepository
                    .findByDemande_IdDemande(id).orElse(null);
            response.put("finalSimulationUploaded",
                    traitement != null && Boolean.TRUE.equals(traitement.getFinalSimulationUploaded()));
            Boolean cd = traitement != null ? traitement.getClientDecision() : null;
            response.put("clientDecision", cd == null ? "EN_ATTENTE" : (cd ? "CONFIRMEE" : "ANNULEE"));
            
            // Client info
            if (demande.getClient() != null) {
                java.util.Map<String, Object> clientData = new java.util.HashMap<>();
                clientData.put("nom", demande.getClient().getNom());
                clientData.put("prenom", demande.getClient().getPrenom());
                clientData.put("email", demande.getClient().getEmail());
                clientData.put("telephone", demande.getClient().getTelephone());
                // Client n'a pas de champ CIN dans l'entité
                clientData.put("cin", "N/A");
                response.put("client", clientData);
            }
            
            // Simulation data
            if (demande.getSimulation() != null) {
                java.util.Map<String, Object> simData = new java.util.HashMap<>();
                simData.put("totalPrixAcquisition", demande.getSimulation().getTotalPrixAcquisition());
                simData.put("apportPropre", demande.getSimulation().getApportPropre());
                simData.put("revenuMensuel", demande.getSimulation().getRevenuMensuel());
                simData.put("mensualite", demande.getSimulation().getMensualite());
                simData.put("mensualiteAutres", demande.getSimulation().getMensualiteAutres());
                simData.put("dureeAnnees", demande.getSimulation().getDureeAnnees());
                simData.put("tauxEndettement", demande.getSimulation().getTauxEndettement());
                response.put("simulation", simData);
            }
            
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            return ResponseEntity.notFound().build();
        }
    }

    /**
     * PUT /api/demandes/{id}/confirm
     * Confirmer une demande (passer de BROUILLON à EN_ATTENTE_DOCUMENTS)
     */
    @PutMapping("/{id}/confirm")
    public ResponseEntity<?> confirmDemande(@PathVariable Long id) {
        try {
            Demande demande = demandeService.confirmerDemande(id);
            return ResponseEntity.ok(Map.of(
                "success", true,
                "message", "Demande confirmée",
                "statut", demande.getStatut().name()
            ));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of(
                "success", false,
                "message", e.getMessage()
            ));
        }
    }

    /**
     * PUT /api/demandes/{id}/analyse
     * Passer une demande en analyse financière
     */
    @PutMapping("/{id}/analyse")
    public ResponseEntity<?> passerEnAnalyse(@PathVariable Long id) {
        try {
            Demande demande = demandeService.passerEnAnalyse(id);
            return ResponseEntity.ok(Map.of(
                "success", true,
                "message", "Demande passée en analyse",
                "statut", demande.getStatut().name()
            ));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of(
                "success", false,
                "message", e.getMessage()
            ));
        }
    }

    /**
     * PUT /api/demandes/{id}/decision
     * Prendre une décision finale sur une demande
     */
    @PutMapping("/{id}/decision")
    public ResponseEntity<?> prendreDecision(@PathVariable Long id, @RequestParam String decision) {
        try {
            StatutDemande statutDecision = StatutDemande.valueOf(decision.toUpperCase());
            Demande demande = demandeService.prendreDecisionFinale(id, statutDecision);
            
            return ResponseEntity.ok(Map.of(
                "success", true,
                "message", "Décision prise avec succès",
                "statut", demande.getStatut().name()
            ));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of(
                "success", false,
                "message", e.getMessage()
            ));
        }
    }

    /**
     * PUT /api/demandes/{id}/cancel
     * Annuler une demande
     */
    @PutMapping("/{id}/cancel")
    public ResponseEntity<?> cancelDemande(@PathVariable Long id) {
        try {
            Demande demande = demandeService.annulerDemande(id);
            return ResponseEntity.ok(Map.of(
                "success", true,
                "message", "Demande annulée",
                "statut", demande.getStatut().name()
            ));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of(
                "success", false,
                "message", e.getMessage()
            ));
        }
    }
    
    /**
     * DELETE /api/demandes/{id}
     * Supprimer une demande (seulement si BROUILLON ou EN_ATTENTE_DOCUMENTS)
     */
    @DeleteMapping("/{id}")
    public ResponseEntity<?> deleteDemande(@PathVariable Long id) {
        try {
            demandeService.deleteDemande(id);
            return ResponseEntity.ok(Map.of(
                "success", true,
                "message", "Demande supprimée avec succès"
            ));
        } catch (IllegalStateException e) {
            return ResponseEntity.badRequest().body(Map.of(
                "success", false,
                "message", e.getMessage()
            ));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of(
                "success", false,
                "message", "Erreur lors de la suppression: " + e.getMessage()
            ));
        }
    }
}
