package com.hiba.tamouili.controller;

import com.hiba.tamouili.entity.Document;
import com.hiba.tamouili.entity.TraitementDemande;
import com.hiba.tamouili.repository.DocumentRepository;
import com.hiba.tamouili.repository.TraitementDemandeRepository;
import com.hiba.tamouili.service.DocumentService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.*;
import java.util.stream.Collectors;

/**
 * Controller employé pour la gestion des documents.
 *
 * Règle métier :
 *   - Lecture (GET) : toujours autorisée
 *   - Actions (validate / reject) : uniquement si clientDecision == true (confirmée)
 *     La décision client est lue depuis TraitementDemande.client_decision (BOOLEAN).
 */
@RestController
@RequestMapping("/api/employe/documents")
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
public class EmployeDocumentController {

    private final DocumentService documentService;
    private final DocumentRepository documentRepository;
    private final TraitementDemandeRepository traitementDemandeRepository;

    // ── Lecture ──────────────────────────────────────────────────────────────

    @GetMapping("/{demandeId}")
    public ResponseEntity<List<Map<String, Object>>> getDocumentsByDemande(
            @PathVariable Long demandeId) {

        List<Document> documents = documentService.getDocumentsByDemandeId(demandeId);
        List<Map<String, Object>> response = documents.stream().map(doc -> {
            Map<String, Object> map = new HashMap<>();
            map.put("idDocument",     doc.getIdDocument());
            map.put("typeDocument",   doc.getTypeDocument().getNomDocument());
            map.put("typeDocumentId", doc.getTypeDocument().getIdTypeDoc());
            map.put("statut",         doc.getStatut());
            map.put("commentaire",    doc.getCommentaire());
            map.put("dateUpload",     doc.getDateUpload());
            map.put("fichierUrl",     doc.getCheminFichier());
            return map;
        }).collect(Collectors.toList());

        return ResponseEntity.ok(response);
    }

    // ── Actions (bloquées avant confirmation client) ──────────────────────────

    /**
     * PUT /api/employe/documents/{documentId}/validate
     * Valider un document — uniquement si le client a confirmé (clientDecision == true).
     */
    @PutMapping("/{documentId}/validate")
    public ResponseEntity<Map<String, Object>> validateDocument(
            @PathVariable Long documentId) {

        try {
            Document doc = documentRepository.findById(documentId)
                    .orElseThrow(() -> new IllegalArgumentException(
                            "Document non trouvé avec l'ID: " + documentId));

            verifierConfirmationClient(doc);

            Document updated = documentService.validerDocument(documentId, null);
            return ResponseEntity.ok(Map.of(
                    "success", true,
                    "message", "Document validé",
                    "statut",  updated.getStatut()));

        } catch (IllegalStateException e) {
            return ResponseEntity.status(403).body(Map.of(
                    "success", false,
                    "message", e.getMessage()));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of(
                    "success", false,
                    "message", e.getMessage()));
        }
    }

    /**
     * PUT /api/employe/documents/{documentId}/reject
     * Refuser un document — uniquement si le client a confirmé (clientDecision == true).
     */
    @PutMapping("/{documentId}/reject")
    public ResponseEntity<Map<String, Object>> rejectDocument(
            @PathVariable Long documentId,
            @RequestBody Map<String, String> request) {

        try {
            Document doc = documentRepository.findById(documentId)
                    .orElseThrow(() -> new IllegalArgumentException(
                            "Document non trouvé avec l'ID: " + documentId));

            verifierConfirmationClient(doc);

            String commentaire = request.getOrDefault("commentaire", "");
            Document updated = documentService.refuserDocument(documentId, commentaire);
            return ResponseEntity.ok(Map.of(
                    "success", true,
                    "message", "Document refusé",
                    "statut",  updated.getStatut()));

        } catch (IllegalStateException e) {
            return ResponseEntity.status(403).body(Map.of(
                    "success", false,
                    "message", e.getMessage()));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of(
                    "success", false,
                    "message", e.getMessage()));
        }
    }

    // ── Méthode utilitaire ────────────────────────────────────────────────────

    /**
     * Vérifie que le client a confirmé la simulation finale (clientDecision == true)
     * avant toute action sur un document.
     * La décision est lue depuis TraitementDemande (BOOLEAN : null=EN_ATTENTE, true=CONFIRMEE, false=ANNULEE).
     *
     * @throws IllegalStateException si la confirmation client est absente ou négative
     */
    private void verifierConfirmationClient(Document doc) {
        Long demandeId = doc.getDemande().getIdDemande();
        TraitementDemande traitement = traitementDemandeRepository
                .findByDemande_IdDemande(demandeId)
                .orElse(null);

        Boolean clientDecision = traitement != null ? traitement.getClientDecision() : null;

        if (!Boolean.TRUE.equals(clientDecision)) {
            String etat = clientDecision == null ? "EN_ATTENTE" : "ANNULEE";
            throw new IllegalStateException(
                    "Action impossible : le client n'a pas encore confirmé la simulation finale. "
                    + "Les documents sont en lecture seule jusqu'à la confirmation du client. "
                    + "Décision actuelle : " + etat);
        }
    }
}
