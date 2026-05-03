package com.hiba.tamouili.controller;

import com.hiba.tamouili.dto.CreateDemandeRequestDTO;
import com.hiba.tamouili.dto.DemandeResponseDTO;
import com.hiba.tamouili.dto.SimulationRequestDTO;
import com.hiba.tamouili.dto.SimulationResponseDTO;
import com.hiba.tamouili.entity.Demande;
import com.hiba.tamouili.entity.StatutDemande;
import com.hiba.tamouili.security.UserPrincipal;
import com.hiba.tamouili.service.DemandeService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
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
            // Simulation finale
            response.put("finalSimulationUploaded", Boolean.TRUE.equals(demande.getFinalSimulationUploaded()));
            response.put("clientDecision", demande.getClientDecision() != null
                    ? demande.getClientDecision().name() : "EN_ATTENTE");
            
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
