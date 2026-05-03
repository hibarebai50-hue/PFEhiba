package com.hiba.tamouili.controller;

import com.hiba.tamouili.dto.AnalyseFinanciereDTO;
import com.hiba.tamouili.dto.DashboardDemandeDTO;
import com.hiba.tamouili.dto.DashboardDocumentDTO;
import com.hiba.tamouili.dto.DashboardStatsDTO;
import com.hiba.tamouili.entity.Demande;
import com.hiba.tamouili.entity.Document;
import com.hiba.tamouili.entity.StatutDemande;
import com.hiba.tamouili.service.DemandeService;
import com.hiba.tamouili.service.DocumentService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Controller pour le tableau de bord administratif
 */
@RestController
@RequestMapping("/api/dashboard")
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
public class DashboardController {

    private final DemandeService demandeService;
    private final DocumentService documentService;

    /**
     * GET /api/dashboard/stats
     * Récupérer les statistiques générales du tableau de bord
     */
    @GetMapping("/stats")
    public ResponseEntity<DashboardStatsDTO> getDashboardStats() {
        // Calcul des statistiques
        long totalDemandes = demandeService.countAll();
        long demandesEnAttente = demandeService.countByStatut(StatutDemande.EN_ATTENTE_DOCUMENTS);
        long demandesEnAnalyse = demandeService.countByStatut(StatutDemande.EN_ANALYSE);
        long demandesAcceptees = demandeService.countByStatut(StatutDemande.ACCEPTEE);
        long demandesRefusees = demandeService.countByStatut(StatutDemande.REFUSEE);
        
        long documentsEnAttente = documentService.countByStatut(com.hiba.tamouili.entity.StatutDocument.EN_VERIFICATION);
        
        // TODO: Calculer le montant total financé et les nouveaux clients
        
        DashboardStatsDTO stats = DashboardStatsDTO.builder()
            .totalDemandes(totalDemandes)
            .demandesEnAttente(demandesEnAttente)
            .demandesEnAnalyse(demandesEnAnalyse)
            .demandesAcceptees(demandesAcceptees)
            .demandesRefusees(demandesRefusees)
            .documentsEnAttente(documentsEnAttente)
            .build();
        
        return ResponseEntity.ok(stats);
    }

    /**
     * GET /api/dashboard/demandes
     * Récupérer toutes les demandes pour le tableau de bord
     */
    @GetMapping("/demandes")
    public ResponseEntity<List<DashboardDemandeDTO>> getAllDemandes() {
        // TODO: Implémenter un service pour récupérer toutes les demandes avec infos clients
        
        List<Demande> demandes = demandeService.getAllDemandes();
        
        List<DashboardDemandeDTO> response = demandes.stream()
            .map(demande -> DashboardDemandeDTO.builder()
                .idDemande(demande.getIdDemande())
                .clientNom(demande.getClient().getNom())
                .clientPrenom(demande.getClient().getPrenom())
                .typeFinancement(demande.getTypeFinancement())
                .montantFinance(demande.getMontantFinance())
                .statut(demande.getStatut())
                .scoring(demande.getScoring())
                .dateCreation(demande.getDateCreation())
                .build())
            .collect(Collectors.toList());
        
        return ResponseEntity.ok(response);
    }

    /**
     * GET /api/dashboard/documents
     * Récupérer tous les documents en attente de validation
     */
    @GetMapping("/documents")
    public ResponseEntity<List<DashboardDocumentDTO>> getDocumentsToValidate() {
        List<Document> documents = documentService.findByStatut(com.hiba.tamouili.entity.StatutDocument.EN_VERIFICATION);
        
        List<DashboardDocumentDTO> response = documents.stream()
            .map(doc -> DashboardDocumentDTO.builder()
                .idDocument(doc.getIdDocument())
                .typeDocument(doc.getTypeDocument().getNomDocument())
                .clientNom(doc.getDemande().getClient().getNom())
                .clientPrenom(doc.getDemande().getClient().getPrenom())
                .statut(doc.getStatut())
                .commentaire(doc.getCommentaire())
                .dateUpload(doc.getDateUpload())
                .build())
            .collect(Collectors.toList());
        
        return ResponseEntity.ok(response);
    }

    /**
     * GET /api/dashboard/analyse/{demandeId}
     * Récupérer l'analyse financière détaillée d'une demande
     */
    @GetMapping("/analyse/{demandeId}")
    public ResponseEntity<AnalyseFinanciereDTO> getAnalyseFinanciere(@PathVariable Long demandeId) {
        try {
            Demande demande = demandeService.getDemandeById(demandeId)
                .orElseThrow(() -> new RuntimeException("Demande non trouvée"));
            
            // Vérifier si les documents sont complets
            boolean documentsComplets = documentService.verifierCompletudeDocuments(demandeId);
            List<Document> documents = documentService.findByDemandeId(demandeId);
            
            AnalyseFinanciereDTO analyse = AnalyseFinanciereDTO.builder()
                .demandeId(demande.getIdDemande())
                .clientNomComplet(demande.getClient().getNom() + " " + demande.getClient().getPrenom())
                .email(demande.getClient().getEmail())
                .telephone(demande.getClient().getTelephone())
                .prixVehicule(demande.getPrixVehicule())
                .apport(demande.getApport())
                .montantFinance(demande.getMontantFinance())
                .dureeRemboursement(demande.getDureeRemboursement())
                .mensualiteEstimee(demande.getMensualiteEstimee())
                .revenuBrut(demande.getRevenuBrut())
                .tauxEndettement(demande.getTauxEndettement())
                .scoring(demande.getScoring() != null ? demande.getScoring().name() : "NON_CALCULE")
                .statut(demande.getStatut().name())
                .documentsComplets(documentsComplets)
                .nombreDocuments((long) documents.size())
                .nombreDocumentsValides(documents.stream().filter(d -> d.getStatut() == com.hiba.tamouili.entity.StatutDocument.VALIDE).count())
                .nombreDocumentsEnAttente(documents.stream().filter(d -> d.getStatut() == com.hiba.tamouili.entity.StatutDocument.EN_VERIFICATION).count())
                .build();
            
            return ResponseEntity.ok(analyse);
        } catch (Exception e) {
            return ResponseEntity.badRequest().build();
        }
    }

    /**
     * GET /api/dashboard/demandes/by-statut/{statut}
     * Récupérer les demandes par statut
     */
    @GetMapping("/demandes/by-statut/{statut}")
    public ResponseEntity<List<DashboardDemandeDTO>> getDemandesByStatut(@PathVariable String statut) {
        StatutDemande statutEnum = StatutDemande.valueOf(statut.toUpperCase());
        
        List<Demande> demandes = demandeService.getDemandesByStatut(statutEnum);
        
        List<DashboardDemandeDTO> response = demandes.stream()
            .map(demande -> DashboardDemandeDTO.builder()
                .idDemande(demande.getIdDemande())
                .clientNom(demande.getClient().getNom())
                .clientPrenom(demande.getClient().getPrenom())
                .typeFinancement(demande.getTypeFinancement())
                .montantFinance(demande.getMontantFinance())
                .statut(demande.getStatut())
                .scoring(demande.getScoring())
                .dateCreation(demande.getDateCreation())
                .build())
            .collect(Collectors.toList());
        
        return ResponseEntity.ok(response);
    }
}
