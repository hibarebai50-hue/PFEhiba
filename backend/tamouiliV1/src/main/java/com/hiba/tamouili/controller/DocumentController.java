package com.hiba.tamouili.controller;

import com.hiba.tamouili.dto.DocumentResponseDTO;
import com.hiba.tamouili.dto.DocumentUploadDTO;
import com.hiba.tamouili.dto.TypeDocumentDTO;
import com.hiba.tamouili.entity.Document;
import com.hiba.tamouili.entity.TraitementDemande;
import com.hiba.tamouili.entity.TypeDocument;
import com.hiba.tamouili.repository.DocumentRepository;
import com.hiba.tamouili.repository.TraitementDemandeRepository;
import com.hiba.tamouili.repository.TypeDocumentRepository;
import com.hiba.tamouili.service.DocumentService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Controller pour la gestion des documents
 */
@RestController
@RequestMapping("/api/documents")
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
public class DocumentController {

    private final DocumentService documentService;
    private final TypeDocumentRepository typeDocumentRepository;
    private final DocumentRepository documentRepository;
    private final TraitementDemandeRepository traitementDemandeRepository;

    /**
     * GET /api/documents/type-documents
     * Récupérer tous les types de documents disponibles
     */
    @GetMapping("/type-documents")
    public ResponseEntity<List<TypeDocumentDTO>> getAllTypeDocuments() {
        try {
            System.out.println("=== Fetching Type Documents ===");
            List<TypeDocument> typeDocuments = typeDocumentRepository.findAll();
            System.out.println("Found " + typeDocuments.size() + " type documents");
            
            List<TypeDocumentDTO> response = typeDocuments.stream()
                    .map(td -> {
                        try {
                            TypeDocumentDTO dto = TypeDocumentDTO.builder()
                                    .idTypeDoc(td.getIdTypeDoc())
                                    .categorie(td.getCategorie())
                                    .nomDocument(td.getNomDocument())
                                    .codeDocument(td.getCodeDocument())
                                    .validiteMois(td.getValiditeMois())
                                    .obligatoire(td.getObligatoire())
                                    .remarque(td.getRemarque())
                                    .build();
                            return dto;
                        } catch (Exception e) {
                            System.err.println("Error mapping TypeDocument ID " + td.getIdTypeDoc() + ": " + e.getMessage());
                            return null;
                        }
                    })
                    .filter(dto -> dto != null)  // Remove failed mappings
                    .collect(Collectors.toList());
            
            System.out.println("Returning " + response.size() + " type document DTOs");
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            System.err.println("ERROR in getAllTypeDocuments: " + e.getMessage());
            e.printStackTrace();
            return ResponseEntity.badRequest().body(List.of());
        }
    }

    /**
     * GET /api/documents/type-documents/required
     * Récupérer les documents requis selon le profil du client
     */
    @GetMapping("/type-documents/required")
    public ResponseEntity<?> getRequiredDocuments(
            @RequestParam(defaultValue = "false") boolean isGerant,
            @RequestParam(defaultValue = "PRIVE") String secteur,
            @RequestParam(defaultValue = "VOITURE_NEUVE") String typeVehicule,
            @RequestParam(defaultValue = "0") double mensualiteAutresFinancements) {
        try {
            System.out.println("\n========================================");
            System.out.println("=== FETCHING REQUIRED DOCUMENTS ===");
            System.out.println("========================================");
            System.out.println("Parameters received:");
            System.out.println("  - isGerant: " + isGerant);
            System.out.println("  - secteur: " + secteur);
            System.out.println("  - typeVehicule: " + typeVehicule);
            System.out.println("  - mensualiteAutresFinancements: " + mensualiteAutresFinancements);
            System.out.println("========================================\n");
            
            // Validate parameters — utiliser des variables final pour la capture lambda
            final String secteurFinal = (secteur == null || secteur.trim().isEmpty()) ? "PRIVE" : secteur;
            final String typeVehiculeFinal = (typeVehicule == null || typeVehicule.trim().isEmpty()) ? "VOITURE_NEUVE" : typeVehicule;

            if (!secteurFinal.equals(secteur)) {
                System.out.println("WARNING: secteur is null/empty, defaulting to PRIVE");
            }
            if (!typeVehiculeFinal.equals(typeVehicule)) {
                System.out.println("WARNING: typeVehicule is null/empty, defaulting to VOITURE_NEUVE");
            }

            final boolean isEndette = mensualiteAutresFinancements > 0;
            System.out.println("Calculated isEndette: " + isEndette);

            List<TypeDocument> requiredDocs = documentService.getRequiredDocuments(
                isGerant, secteurFinal, typeVehiculeFinal, isEndette);

            System.out.println("\nFound " + requiredDocs.size() + " required documents from service");

            List<TypeDocumentDTO> response = requiredDocs.stream()
                    .map(td -> {
                        try {
                            // Déduire profilRequis depuis le code du document
                            // pour informer le frontend du contexte d'obligation
                            String profilRequis = resolveProfilRequis(
                                    td.getCodeDocument(), isGerant, secteurFinal, isEndette, typeVehiculeFinal);

                            TypeDocumentDTO dto = TypeDocumentDTO.builder()
                                    .idTypeDoc(td.getIdTypeDoc())
                                    .categorie(td.getCategorie())
                                    .nomDocument(td.getNomDocument())
                                    .codeDocument(td.getCodeDocument())
                                    .validiteMois(td.getValiditeMois())
                                    .obligatoire(td.getObligatoire())
                                    .remarque(td.getRemarque())
                                    .profilRequis(profilRequis)
                                    .build();
                            return dto;
                        } catch (Exception e) {
                            System.err.println("Error mapping TypeDocument ID " + td.getIdTypeDoc() + ": " + e.getMessage());
                            e.printStackTrace();
                            return null;
                        }
                    })
                    .filter(dto -> dto != null)
                    .collect(Collectors.toList());
            
            System.out.println("Successfully mapped " + response.size() + " documents to DTOs");
            System.out.println("========================================\n");
            
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            System.err.println("\n========================================");
            System.err.println("CRITICAL ERROR in getRequiredDocuments:");
            System.err.println("Error message: " + e.getMessage());
            System.err.println("Error type: " + e.getClass().getName());
            System.err.println("Stack trace:");
            e.printStackTrace();
            System.err.println("========================================\n");
            
            // Return detailed error for debugging
            Map<String, String> errorResponse = new HashMap<>();
            errorResponse.put("error", "Internal Server Error");
            errorResponse.put("message", e.getMessage());
            errorResponse.put("type", e.getClass().getSimpleName());
            return ResponseEntity.status(500).body(errorResponse);
        }
    }

    /**
     * POST /api/documents/upload
     * Uploader un document pour une demande
     */
    @PostMapping("/upload")
    public ResponseEntity<?> uploadDocument(@RequestBody DocumentUploadDTO request) {
        try {
            Document document = documentService.uploadDocument(request);
            
            DocumentResponseDTO response = DocumentResponseDTO.builder()
                .idDocument(document.getIdDocument())
                .nomDocument(document.getCheminFichier())
                .statut(document.getStatut())
                .dateUpload(document.getDateUpload())
                .build();
            
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of(
                "success", false,
                "message", "Erreur lors de l'upload: " + e.getMessage()
            ));
        }
    }

    /**
     * POST /api/documents/upload-file
     * Uploader un document avec fichier (multipart/form-data)
     */
    @PostMapping(value = "/upload-file", consumes = {"multipart/form-data"})
    public ResponseEntity<?> uploadDocumentWithFile(
            @RequestParam("file") MultipartFile file,
            @RequestParam("demandeId") Long demandeId,
            @RequestParam("typeDocumentId") Long typeDocumentId,
            @RequestParam("fileName") String fileName) {
        try {
            // Validate file
            if (file.isEmpty()) {
                return ResponseEntity.badRequest().body(Map.of(
                    "success", false,
                    "message", "Le fichier est vide"
                ));
            }

            // Check file size (5MB max)
            if (file.getSize() > 5 * 1024 * 1024) {
                return ResponseEntity.badRequest().body(Map.of(
                    "success", false,
                    "message", "Le fichier ne doit pas dépasser 5MB"
                ));
            }

            // Check file type
            String contentType = file.getContentType();
            if (contentType == null || (!contentType.equals("application/pdf") && 
                !contentType.equals("image/jpeg") && 
                !contentType.equals("image/png"))) {
                return ResponseEntity.badRequest().body(Map.of(
                    "success", false,
                    "message", "Type de fichier non supporté. Formats acceptés: PDF, JPG, PNG"
                ));
            }

            // Create upload DTO
            DocumentUploadDTO request = DocumentUploadDTO.builder()
                .demandeId(demandeId)
                .typeDocumentId(typeDocumentId)
                .fileName(fileName)
                .build();

            Document document = documentService.uploadDocument(request);
            
            // TODO: Save the actual file to disk/cloud storage
            // For now, we just store the metadata
            
            DocumentResponseDTO response = DocumentResponseDTO.builder()
                .idDocument(document.getIdDocument())
                .nomDocument(document.getCheminFichier())
                .statut(document.getStatut())
                .dateUpload(document.getDateUpload())
                .build();
            
            return ResponseEntity.ok(Map.of(
                "success", true,
                "message", "Document uploadé avec succès",
                "document", response
            ));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of(
                "success", false,
                "message", "Erreur lors de l'upload: " + e.getMessage()
            ));
        }
    }

    /**
     * DELETE /api/documents/{id}
     * Supprimer un document
     */
    @DeleteMapping("/{id}")
    public ResponseEntity<?> deleteDocument(@PathVariable Long id) {
        try {
            documentService.supprimerDocument(id);
            
            return ResponseEntity.ok(Map.of(
                "success", true,
                "message", "Document supprimé avec succès"
            ));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of(
                "success", false,
                "message", "Erreur lors de la suppression: " + e.getMessage()
            ));
        }
    }

    /**
     * GET /api/documents/demande/{demandeId}
     * Récupérer tous les documents d'une demande
     */
    @GetMapping("/demande/{demandeId}")
    public ResponseEntity<List<DocumentResponseDTO>> getDocumentsByDemande(@PathVariable Long demandeId) {
        List<Document> documents = documentService.getDocumentsByDemandeId(demandeId);
        
        List<DocumentResponseDTO> response = documents.stream()
            .map(doc -> DocumentResponseDTO.builder()
                .idDocument(doc.getIdDocument())
                .nomDocument(doc.getCheminFichier())
                .statut(doc.getStatut())
                .dateUpload(doc.getDateUpload())
                .typeDocumentId(doc.getTypeDocument() != null ? doc.getTypeDocument().getIdTypeDoc() : null)
                .typeDocumentNom(doc.getTypeDocument() != null ? doc.getTypeDocument().getNomDocument() : null)
                .commentaire(doc.getCommentaire())
                .build())
            .collect(Collectors.toList());
        
        return ResponseEntity.ok(response);
    }

    /**
     * PUT /api/documents/{id}/validate
     * Valider un document (côté employé).
     * Refusé si le client n'a pas encore confirmé la simulation finale.
     */
    @PutMapping("/{id}/validate")
    public ResponseEntity<?> validateDocument(@PathVariable Long id,
                                             @RequestParam(required = false) String commentaire) {
        try {
            Document doc = documentRepository.findById(id)
                    .orElseThrow(() -> new IllegalArgumentException("Document non trouvé avec l'ID: " + id));

            // Garde métier : confirmation client requise (lue depuis TraitementDemande)
            Long demandeIdV = doc.getDemande().getIdDemande();
            TraitementDemande traitementV = traitementDemandeRepository
                    .findByDemande_IdDemande(demandeIdV).orElse(null);
            if (!Boolean.TRUE.equals(traitementV != null ? traitementV.getClientDecision() : null)) {
                return ResponseEntity.status(403).body(Map.of(
                    "success", false,
                    "message", "Action impossible : le client n'a pas encore confirmé la simulation finale. "
                             + "Les documents sont en lecture seule jusqu'à la confirmation du client."
                ));
            }

            Document document = documentService.validerDocument(id, commentaire);
            return ResponseEntity.ok(Map.of(
                "success", true,
                "message", "Document validé",
                "statut", document.getStatut().name()
            ));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of(
                "success", false,
                "message", e.getMessage()
            ));
        }
    }

    /**
     * PUT /api/documents/{id}/reject
     * Refuser un document (côté employé).
     * Refusé si le client n'a pas encore confirmé la simulation finale.
     */
    @PutMapping("/{id}/reject")
    public ResponseEntity<?> rejectDocument(@PathVariable Long id,
                                           @RequestParam String commentaire) {
        try {
            Document doc = documentRepository.findById(id)
                    .orElseThrow(() -> new IllegalArgumentException("Document non trouvé avec l'ID: " + id));

            // Garde métier : confirmation client requise (lue depuis TraitementDemande)
            Long demandeIdR = doc.getDemande().getIdDemande();
            TraitementDemande traitementR = traitementDemandeRepository
                    .findByDemande_IdDemande(demandeIdR).orElse(null);
            if (!Boolean.TRUE.equals(traitementR != null ? traitementR.getClientDecision() : null)) {
                return ResponseEntity.status(403).body(Map.of(
                    "success", false,
                    "message", "Action impossible : le client n'a pas encore confirmé la simulation finale. "
                             + "Les documents sont en lecture seule jusqu'à la confirmation du client."
                ));
            }

            Document document = documentService.refuserDocument(id, commentaire);
            return ResponseEntity.ok(Map.of(
                "success", true,
                "message", "Document refusé",
                "statut", document.getStatut().name(),
                "commentaire", document.getCommentaire()
            ));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of(
                "success", false,
                "message", e.getMessage()
            ));
        }
    }

    /**
     * PUT /api/documents/{id}/status
     * Update document status (client-side after upload)
     */
    @PutMapping("/{id}/status")
    public ResponseEntity<?> updateDocumentStatus(
            @PathVariable Long id,
            @RequestBody Map<String, String> request) {
        try {
            String statut = request.get("statut");
            com.hiba.tamouili.entity.StatutDocument newStatus = com.hiba.tamouili.entity.StatutDocument.valueOf(statut.toUpperCase());
            Document document = documentService.updateStatutDocument(id, newStatus);
            
            return ResponseEntity.ok(Map.of(
                "success", true,
                "message", "Statut document mis à jour",
                "statut", document.getStatut().name()
            ));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of(
                "success", false,
                "message", e.getMessage()
            ));
        }
    }

    /**
     * GET /api/documents/check-completeness/{demandeId}
     * Vérifier si tous les documents requis sont présents
     */
    @GetMapping("/check-completeness/{demandeId}")
    public ResponseEntity<?> checkDocumentCompleteness(@PathVariable Long demandeId) {
        try {
            boolean isComplete = documentService.verifierCompletudeDocuments(demandeId);
            List<String> missingDocs = documentService.getDocumentsManquants(demandeId);
            
            Map<String, Object> response = new HashMap<>();
            response.put("complete", isComplete);
            response.put("missingDocuments", missingDocs);
            
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of(
                "success", false,
                "message", e.getMessage()
            ));
        }
    }

    /**
     * Détermine la condition métier qui rend un document requis.
     * Retourne null si le document est toujours requis (base commune).
     * Utilisé pour renseigner TypeDocumentDTO.profilRequis.
     */
    private String resolveProfilRequis(String code, boolean isGerant,
            String secteur, boolean isEndette, String typeVehicule) {
        if (code == null) return null;
        switch (code) {
            case "PV_NOMINATION":
            case "REGISTRE_COMMERCE":
                return "GERANT";
            case "HISTORIQUE_CNSS":
            case "INFOS_EMPLOYEUR":
                return "PRIVE";
            case "TABLEAU_AMORTISSEMENT":
            case "EXTRAIT_COMPTE_BANQUE":
                return "ENDETTE";
            case "FACTURE_PROFORMA":
                return "VOITURE_NEUVE";
            case "OFFRE_PRIX":
            case "CARTE_GRISE":
            case "EXPERTISE":
                return "VOITURE_OCCASION";
            default:
                return null; // document toujours requis, pas de condition particulière
        }
    }
}
