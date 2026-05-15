package com.hiba.tamouili.service.impl;

import com.hiba.tamouili.dto.DocumentUploadDTO;
import com.hiba.tamouili.entity.*;
import com.hiba.tamouili.repository.*;
import com.hiba.tamouili.service.DocumentService;
import com.hiba.tamouili.service.NotificationService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * Implémentation du service Document
 * Gère l'upload, la vérification de complétude et la validation/refus des documents
 */
@Service
public class DocumentServiceImpl implements DocumentService {

    @Autowired
    private DocumentRepository documentRepository;

    @Autowired
    private TypeDocumentRepository typeDocumentRepository;

    @Autowired
    private DemandeRepository demandeRepository;

    @Autowired
    private com.hiba.tamouili.repository.TraitementDemandeRepository traitementDemandeRepository;

    @Autowired
    private NotificationService notificationService;

    @Autowired
    private com.hiba.tamouili.service.ClientService clientService;

    @Override
    public Document uploadDocument(DocumentUploadDTO documentUploadDTO) {
        // Récupérer la demande
        Demande demande = demandeRepository.findById(documentUploadDTO.getDemandeId())
                .orElseThrow(() -> new IllegalArgumentException("Demande non trouvée avec l'ID: " + documentUploadDTO.getDemandeId()));

        // Récupérer le type de document
        TypeDocument typeDocument = typeDocumentRepository.findById(documentUploadDTO.getTypeDocumentId())
                .orElseThrow(() -> new IllegalArgumentException("Type de document non trouvé avec l'ID: " + documentUploadDTO.getTypeDocumentId()));

        // Check if document already exists for this type and demande
        Document existingDoc = documentRepository.findByDemande_IdDemandeAndTypeDocument_IdTypeDoc(
                demande.getIdDemande(), typeDocument.getIdTypeDoc()).orElse(null);

        if (existingDoc != null) {
            // Capture previous status before overwriting
            StatutDocument previousStatut = existingDoc.getStatut();

            // Update existing document
            existingDoc.setCheminFichier(documentUploadDTO.getFileName());
            existingDoc.setStatut(StatutDocument.UPLOADE);
            Document saved = documentRepository.save(existingDoc);

            // Notify responsible employee if this is a re-upload of a REFUSED or MANQUANT document
            // while the demande is still EN_ANALYSE
            if ((previousStatut == StatutDocument.REFUSE || previousStatut == StatutDocument.MANQUANT)
                    && demande.getStatut() == StatutDemande.EN_ANALYSE) {

                traitementDemandeRepository.findByDemande_IdDemande(demande.getIdDemande())
                        .ifPresent(t -> {
                            if (t.getEmploye() != null) {
                                notificationService.notifyEmployeOfDocumentUpload(
                                        t.getEmploye().getId(),
                                        demande.getIdDemande(),
                                        typeDocument.getNomDocument()
                                );
                            }
                        });
            }

            return saved;
        }

        // Create new document
        Document document = new Document();
        document.setDemande(demande);
        document.setClient(demande.getClient());  // Link document to client
        document.setTypeDocument(typeDocument);
        document.setCheminFichier(documentUploadDTO.getFileName());
        document.setStatut(StatutDocument.UPLOADE);  // NEW documents start as UPLOADE
        // La date d'upload est définie automatiquement via @PrePersist
        // Le chemin du fichier sera mis à jour plus tard après le stockage réel du fichier

        return documentRepository.save(document);
    }

    @Override
    public Document validerDocument(Long documentId, String commentaire) {
        Document document = documentRepository.findById(documentId)
                .orElseThrow(() -> new IllegalArgumentException("Document non trouvé avec l'ID: " + documentId));

        document.setStatut(StatutDocument.VALIDE);
        document.setCommentaire(commentaire);

        Document documentMisAJour = documentRepository.save(document);

        // Si tous les documents sont maintenant valides, on peut envoyer une notification
        if (verifierCompletudeDocuments(document.getDemande().getIdDemande())) {
            // Vérifier si tous les documents sont valides pour décider du prochain statut
            if (tousDocumentsValides(document.getDemande().getIdDemande())) {
                // Passer la demande en EN_ANALYSE
                // Cette logique serait dans DemandeService, mais on peut notifier
                notificationService.envoyerNotification(
                    document.getDemande().getClient().getIdClient(),
                    document.getDemande().getIdDemande(),
                    "Tous vos documents ont été validés. Votre demande est maintenant en cours d'analyse.",
                    "Documents validés"
                );
            }
        }

        return documentMisAJour;
    }

    @Override
    public Document refuserDocument(Long documentId, String commentaire) {
        Document document = documentRepository.findById(documentId)
                .orElseThrow(() -> new IllegalArgumentException("Document non trouvé avec l'ID: " + documentId));

        document.setStatut(StatutDocument.REFUSE);
        document.setCommentaire(commentaire);

        Document documentMisAJour = documentRepository.save(document);

        // Envoyer une notification au client pour qu'il soumette à nouveau le document
        notificationService.envoyerNotification(
            document.getDemande().getClient().getIdClient(),
            document.getDemande().getIdDemande(),
            "Le document '" + document.getCheminFichier() + "' a été refusé. Motif: " + commentaire + ". Veuillez soumettre un document conforme.",
            "Document refusé"
        );

        // Mettre à jour le statut de la demande pour indiquer qu'un complément est requis
        // Cette logique serait dans DemandeService, mais on peut envoyer une notification
        notificationService.envoyerNotification(
            document.getDemande().getClient().getIdClient(),
            document.getDemande().getIdDemande(),
            "Votre demande nécessite un complément suite au refus d'un document. Veuillez soumettre les documents manquants ou corrigés.",
            "Complément de demande requis"
        );

        return documentMisAJour;
    }

    @Override
    public Document marquerDocumentCommeExpire(Long documentId, String commentaire) {
        Document document = documentRepository.findById(documentId)
                .orElseThrow(() -> new IllegalArgumentException("Document non trouvé avec l'ID: " + documentId));

        document.setStatut(StatutDocument.EXPIRE);
        document.setCommentaire(commentaire);

        Document documentMisAJour = documentRepository.save(document);

        // Envoyer une notification au client
        notificationService.envoyerNotification(
            document.getDemande().getClient().getIdClient(),
            document.getDemande().getIdDemande(),
            "Le document '" + document.getCheminFichier() + "' a expiré. Veuillez soumettre une version récente.",
            "Document expiré"
        );

        return documentMisAJour;
    }

    @Override
    public Optional<Document> getDocumentById(Long id) {
        return documentRepository.findById(id);
    }

    @Override
    public List<Document> getDocumentsByDemandeId(Long demandeId) {
        return documentRepository.findByDemande_IdDemande(demandeId);
    }

    @Override
    public List<Document> getDocumentsByStatut(StatutDocument statut) {
        return documentRepository.findByStatut(statut);
    }

    @Override
    public boolean verifierCompletudeDocuments(Long demandeId) {
        // Récupérer la demande pour connaître le profil du client
        com.hiba.tamouili.entity.Demande demande = demandeRepository.findById(demandeId)
                .orElseThrow(() -> new IllegalArgumentException("Demande non trouvée avec l'ID: " + demandeId));

        // Déterminer les documents requis selon le profil de la demande
        List<TypeDocument> typesDocumentsRequis = getRequiredDocumentsForDemande(demande);

        System.out.println("[verifierCompletudeDocuments] Demande #" + demandeId
                + " — documents requis selon profil: " + typesDocumentsRequis.size());

        // Récupérer les documents uploadés pour cette demande
        List<Document> documentsUploades = documentRepository.findByDemande_IdDemande(demandeId);

        // Vérifier que chaque document requis est présent avec un statut valide
        for (TypeDocument typeDocRequis : typesDocumentsRequis) {
            boolean documentTrouve = documentsUploades.stream()
                    .anyMatch(doc -> doc.getTypeDocument().getIdTypeDoc().equals(typeDocRequis.getIdTypeDoc()) &&
                            (doc.getStatut() == StatutDocument.VALIDE
                                    || doc.getStatut() == StatutDocument.UPLOADE
                                    || doc.getStatut() == StatutDocument.EN_VERIFICATION));
                    // MANQUANT, REFUSE, EXPIRE ne comptent PAS comme présents

            if (!documentTrouve) {
                System.out.println("[verifierCompletudeDocuments] Document manquant: "
                        + typeDocRequis.getNomDocument() + " (ID: " + typeDocRequis.getIdTypeDoc() + ")");
                return false;
            }
        }

        System.out.println("[verifierCompletudeDocuments] Tous les documents requis sont présents pour demande #" + demandeId);
        return true;
    }

    @Override
    public List<String> getDocumentsManquants(Long demandeId) {
        // Récupérer la demande pour connaître le profil du client
        com.hiba.tamouili.entity.Demande demande = demandeRepository.findById(demandeId)
                .orElseThrow(() -> new IllegalArgumentException("Demande non trouvée avec l'ID: " + demandeId));

        // Déterminer les documents requis selon le profil de la demande
        List<TypeDocument> typesDocumentsRequis = getRequiredDocumentsForDemande(demande);

        // Récupérer les documents uploadés pour cette demande
        List<Document> documentsUploades = documentRepository.findByDemande_IdDemande(demandeId);

        // Trouver les documents manquants (MANQUANT, REFUSE, EXPIRE ou absent)
        return typesDocumentsRequis.stream()
                .filter(typeDoc -> !documentsUploades.stream()
                        .anyMatch(doc -> doc.getTypeDocument().getIdTypeDoc().equals(typeDoc.getIdTypeDoc()) &&
                                (doc.getStatut() == StatutDocument.VALIDE
                                        || doc.getStatut() == StatutDocument.UPLOADE
                                        || doc.getStatut() == StatutDocument.EN_VERIFICATION)))
                .map(TypeDocument::getNomDocument)
                .collect(Collectors.toList());
    }

    /**
     * Détermine les documents requis selon le profil de la demande
     * (gérant, secteur, type véhicule, endettement)
     */
    private List<TypeDocument> getRequiredDocumentsForDemande(com.hiba.tamouili.entity.Demande demande) {
        // Extraire le profil depuis la simulation liée à la demande
        boolean isGerant = false;
        String secteur = "PRIVE";
        boolean isEndette = false;

        if (demande.getSimulation() != null) {
            com.hiba.tamouili.entity.Simulation sim = demande.getSimulation();
            // statutProfessionnel et secteurTravail sont des String dans Simulation
            isGerant = "GERANT".equalsIgnoreCase(sim.getStatutProfessionnel());
            secteur = sim.getSecteurTravail() != null ? sim.getSecteurTravail() : "PRIVE";
            isEndette = sim.getMensualiteAutres() != null
                    && sim.getMensualiteAutres().compareTo(java.math.BigDecimal.ZERO) > 0;
        }

        String typeVehicule = demande.getTypeFinancement() != null
                ? demande.getTypeFinancement().name()
                : "VOITURE_NEUVE";

        System.out.println("[getRequiredDocumentsForDemande] Profil — isGerant=" + isGerant
                + ", secteur=" + secteur + ", typeVehicule=" + typeVehicule + ", isEndette=" + isEndette);

        return getRequiredDocuments(isGerant, secteur, typeVehicule, isEndette);
    }

    @Override
    public List<String> genererChecklistDocuments(Long clientId, Integer typeVehicule) {
        // Récupérer les types de documents obligatoires
        List<TypeDocument> typesDocuments = typeDocumentRepository.findByObligatoireTrue();

        // Retourner les noms des types de documents
        return typesDocuments.stream()
                .map(TypeDocument::getNomDocument)
                .collect(Collectors.toList());
    }

    @Override
    public Document updateCheminFichier(Long documentId, String cheminFichier) {
        Document document = documentRepository.findById(documentId)
                .orElseThrow(() -> new IllegalArgumentException("Document non trouvé avec l'ID: " + documentId));

        document.setCheminFichier(cheminFichier);
        // L'entité Document n'a pas de champ dateModification
        
        return documentRepository.save(document);
    }

    /**
     * Méthode utilitaire pour vérifier si tous les documents d'une demande sont valides
     */
    private boolean tousDocumentsValides(Long demandeId) {
        List<Document> documents = getDocumentsByDemandeId(demandeId);
        return documents.stream()
                .allMatch(doc -> doc.getStatut() == StatutDocument.VALIDE);
    }
    
    @Override
    public List<Document> findByStatut(StatutDocument statut) {
        return documentRepository.findByStatut(statut);
    }
    
    @Override
    public List<Document> findByDemandeId(Long demandeId) {
        return documentRepository.findByDemande_IdDemande(demandeId);
    }
    
    @Override
    public long countByStatut(StatutDocument statut) {
        return documentRepository.countByStatut(statut);
    }

    @Override
    public void supprimerDocument(Long documentId) {
        Document document = documentRepository.findById(documentId)
                .orElseThrow(() -> new IllegalArgumentException("Document non trouvé avec l'ID: " + documentId));
        
        // TODO: Delete the actual file from disk/cloud storage
        
        documentRepository.delete(document);
    }

    @Override
    public List<TypeDocument> getRequiredDocuments(boolean isGerant, String secteur, String typeVehicule, boolean isEndette) {
        List<TypeDocument> requiredDocs = new java.util.ArrayList<>();
        
        System.out.println("\n========================================");
        System.out.println("=== BUILDING REQUIRED DOCUMENTS LIST ===");
        System.out.println("========================================");
        System.out.println("Parameters:");
        System.out.println("  - isGerant: " + isGerant);
        System.out.println("  - secteur: " + secteur);
        System.out.println("  - typeVehicule: " + typeVehicule);
        System.out.println("  - isEndette: " + isEndette);
        System.out.println("========================================\n");
        
        // Get ALL documents from database first
        List<TypeDocument> allDocuments = typeDocumentRepository.findAll();
        System.out.println("Total documents in database: " + allDocuments.size());
        
        // Helper method to find document by code OR name
        java.util.function.Function<String, java.util.Optional<TypeDocument>> findByCodeOrName = (code) -> {
            // Try to find by code_document first
            try {
                java.util.Optional<TypeDocument> byCode = typeDocumentRepository.findByCodeDocument(code);
                if (byCode.isPresent()) {
                    return byCode;
                }
            } catch (Exception e) {
                System.err.println("findByCodeDocument not available for: " + code + " (" + e.getMessage() + ")");
            }
            
            // Fallback: find by nomDocument
            String nameMapping = getCodeToNameMapping(code);
            if (nameMapping != null) {
                return allDocuments.stream()
                    .filter(doc -> doc.getNomDocument().equalsIgnoreCase(nameMapping))
                    .findFirst();
            }
            
            return java.util.Optional.empty();
        };
        
        // DOCUMENTS DE BASE (TOUJOURS)
        System.out.println("\nAdding BASE documents (always required):");
        addDocumentIfFound(findByCodeOrName.apply("CIN"), "CIN", requiredDocs);
        addDocumentIfFound(findByCodeOrName.apply("DEMANDE_FINANCEMENT"), "DEMANDE_FINANCEMENT", requiredDocs);
        addDocumentIfFound(findByCodeOrName.apply("ATTESTATION_TRAVAIL"), "ATTESTATION_TRAVAIL", requiredDocs);
        
        // DOSSIER FINANCIER (TOUJOURS)
        addDocumentIfFound(findByCodeOrName.apply("ATTESTATION_SALAIRE"), "ATTESTATION_SALAIRE", requiredDocs);
        addDocumentIfFound(findByCodeOrName.apply("FICHE_PAIE"), "FICHE_PAIE", requiredDocs);
        addDocumentIfFound(findByCodeOrName.apply("RELEVE_COMPTE"), "RELEVE_COMPTE", requiredDocs);
        
        // SI CLIENT = GÉRANT
        if (isGerant) {
            System.out.println("\nAdding GÉRANT documents:");
            addDocumentIfFound(findByCodeOrName.apply("PV_NOMINATION"), "PV_NOMINATION", requiredDocs);
            addDocumentIfFound(findByCodeOrName.apply("REGISTRE_COMMERCE"), "REGISTRE_COMMERCE", requiredDocs);
        }
        
        // SI SECTEUR = PRIVÉ (null-safe comparison)
        if ("PRIVE".equalsIgnoreCase(secteur)) {
            System.out.println("\nAdding PRIVÉ secteur documents:");
            addDocumentIfFound(findByCodeOrName.apply("HISTORIQUE_CNSS"), "HISTORIQUE_CNSS", requiredDocs);
            addDocumentIfFound(findByCodeOrName.apply("INFOS_EMPLOYEUR"), "INFOS_EMPLOYEUR", requiredDocs);
        }
        
        // SI ENDETTÉ (autres financements)
        if (isEndette) {
            System.out.println("\nAdding ENDETTÉ documents:");
            addDocumentIfFound(findByCodeOrName.apply("TABLEAU_AMORTISSEMENT"), "TABLEAU_AMORTISSEMENT", requiredDocs);
            addDocumentIfFound(findByCodeOrName.apply("EXTRAIT_COMPTE_BANQUE"), "EXTRAIT_COMPTE_BANQUE", requiredDocs);
        }
        
        // VÉHICULE NEUF (null-safe comparison)
        if ("VOITURE_NEUVE".equalsIgnoreCase(typeVehicule)) {
            System.out.println("\nAdding VOITURE NEUVE documents:");
            addDocumentIfFound(findByCodeOrName.apply("FACTURE_PROFORMA"), "FACTURE_PROFORMA", requiredDocs);
        }
        
        // VÉHICULE 2ÈME MAIN (null-safe comparison)
        if ("VOITURE_OCCASION".equalsIgnoreCase(typeVehicule)) {
            System.out.println("\nAdding VOITURE OCCASION documents:");
            addDocumentIfFound(findByCodeOrName.apply("OFFRE_PRIX"), "OFFRE_PRIX", requiredDocs);
            addDocumentIfFound(findByCodeOrName.apply("CARTE_GRISE"), "CARTE_GRISE", requiredDocs);
            addDocumentIfFound(findByCodeOrName.apply("EXPERTISE"), "EXPERTISE", requiredDocs);
        }
        
        System.out.println("\n========================================");
        System.out.println("Total required documents: " + requiredDocs.size());
        System.out.println("========================================\n");
        
        return requiredDocs;
    }
    
    /**
     * Helper method to add document if found
     */
    private void addDocumentIfFound(java.util.Optional<TypeDocument> docOpt, String code, List<TypeDocument> requiredDocs) {
        if (docOpt.isPresent()) {
            requiredDocs.add(docOpt.get());
            System.out.println("  ✓ Added: " + code + " -> " + docOpt.get().getNomDocument());
        } else {
            System.err.println("  ✗ NOT FOUND: " + code);
        }
    }
    
    /**
     * Maps document codes to their names (fallback if code_document column doesn't exist)
     */
    private String getCodeToNameMapping(String code) {
        switch (code) {
            case "CIN": return "Copie CIN";
            case "DEMANDE_FINANCEMENT": return "Demande de financement signée";
            case "ATTESTATION_TRAVAIL": return "Attestation de travail (3 mois)";
            case "ATTESTATION_SALAIRE": return "Attestation salaire";
            case "FICHE_PAIE": return "3 fiches de paie";
            case "RELEVE_COMPTE": return "Relevé compte (3 mois)";
            case "PV_NOMINATION": return "PV nomination (si gérant)";
            case "REGISTRE_COMMERCE": return "Registre de commerce";
            case "HISTORIQUE_CNSS": return "Historique CNSS";
            case "INFOS_EMPLOYEUR": return "Infos employeur";
            case "TABLEAU_AMORTISSEMENT": return "Tableau amortissement (si endetté)";
            case "EXTRAIT_COMPTE_BANQUE": return "Extrait compte banque";
            case "FACTURE_PROFORMA": return "Facture pro-forma";
            case "OFFRE_PRIX": return "Offre de prix";
            case "CARTE_GRISE": return "Carte grise";
            case "EXPERTISE": return "Expertise";
            default: return null;
        }
    }
    
    @Override
    public Document updateStatutDocument(Long documentId, StatutDocument statut) {
        Document document = documentRepository.findById(documentId)
            .orElseThrow(() -> new RuntimeException("Document non trouve avec l'ID: " + documentId));
        
        document.setStatut(statut);
        return documentRepository.save(document);
    }
}
