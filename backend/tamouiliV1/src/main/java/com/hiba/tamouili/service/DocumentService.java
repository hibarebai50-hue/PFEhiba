package com.hiba.tamouili.service;

import com.hiba.tamouili.dto.DocumentUploadDTO;
import com.hiba.tamouili.entity.Document;
import com.hiba.tamouili.entity.StatutDocument;
import com.hiba.tamouili.entity.TypeDocument;
import java.util.List;
import java.util.Optional;

/**
 * Service pour la gestion des documents
 * Gère l'upload, la vérification de complétude et la validation/refus des documents
 */
public interface DocumentService {
    
    /**
     * Télécharger un document pour une demande
     * @param documentUploadDTO les informations du document à télécharger
     * @return le document créé avec statut UPLOADE
     */
    Document uploadDocument(DocumentUploadDTO documentUploadDTO);
    
    /**
     * Valider un document
     * @param documentId l'ID du document à valider
     * @param commentaire commentaire optionnel sur la validation
     * @return le document mis à jour avec statut VALIDE
     */
    Document validerDocument(Long documentId, String commentaire);
    
    /**
     * Refuser un document
     * @param documentId l'ID du document à refuser
     * @param commentaire motif du refus
     * @return le document mis à jour avec statut REFUSE
     */
    Document refuserDocument(Long documentId, String commentaire);
    
    /**
     * Marquer un document comme expiré
     * @param documentId l'ID du document à marquer comme expiré
     * @param commentaire commentaire optionnel
     * @return le document mis à jour avec statut EXPIRE
     */
    Document marquerDocumentCommeExpire(Long documentId, String commentaire);
    
    /**
     * Supprimer un document
     * @param documentId l'ID du document à supprimer
     */
    void supprimerDocument(Long documentId);
    
    /**
     * Récupérer un document par son ID
     * @param id l'ID du document
     * @return le document trouvé ou vide si non trouvé
     */
    Optional<Document> getDocumentById(Long id);
    
    /**
     * Récupérer tous les documents d'une demande
     * @param demandeId l'ID de la demande
     * @return la liste des documents de la demande
     */
    List<Document> getDocumentsByDemandeId(Long demandeId);
    
    /**
     * Récupérer les documents par statut
     * @param statut le statut des documents à récupérer
     * @return la liste des documents avec le statut spécifié
     */
    List<Document> getDocumentsByStatut(StatutDocument statut);
    
    /**
     * Vérifier la complétude des documents pour une demande
     * Compare les documents obligatoires (TypeDocument) avec les documents uploadés (Document)
     * @param demandeId l'ID de la demande à vérifier
     * @return true si tous les documents obligatoires sont présents et valides, false sinon
     */
    boolean verifierCompletudeDocuments(Long demandeId);
    
    /**
     * Obtenir la liste des documents manquants pour une demande
     * @param demandeId l'ID de la demande
     * @return la liste des types de documents obligatoires manquants
     */
    List<String> getDocumentsManquants(Long demandeId);
    
    /**
     * Générer la checklist dynamique des documents requis
     * Selon le type de client, le type de véhicule et la situation du client
     * @param clientId l'ID du client
     * @param typeVehicule le type de véhicule
     * @return la liste des types de documents requis
     */
    List<String> genererChecklistDocuments(Long clientId, Integer typeVehicule);
    
    /**
     * Mettre à jour le chemin du fichier pour un document
     * @param documentId l'ID du document
     * @param cheminFichier le nouveau chemin du fichier
     * @return le document mis à jour
     */
    Document updateCheminFichier(Long documentId, String cheminFichier);
    
    /**
     * Mettre à jour le statut d'un document
     * @param documentId l'ID du document
     * @param statut le nouveau statut
     * @return le document mis à jour
     */
    Document updateStatutDocument(Long documentId, StatutDocument statut);
    
    /**
     * Récupérer les documents par statut
     * @param statut le statut des documents à récupérer
     * @return la liste des documents avec le statut spécifié
     */
    List<Document> findByStatut(StatutDocument statut);
    
    /**
     * Récupérer tous les documents d'une demande
     * @param demandeId l'ID de la demande
     * @return la liste des documents de la demande
     */
    List<Document> findByDemandeId(Long demandeId);
    
    /**
     * Compter le nombre de documents par statut
     * @param statut le statut à compter
     * @return le nombre de documents avec ce statut
     */
    long countByStatut(StatutDocument statut);
    
    /**
     * Obtenir la liste des documents requis selon le profil du client
     * @param isGerant true si le client est gérant
     * @param secteur le secteur de travail (PRIVE ou PUBLIC)
     * @param typeVehicule le type de véhicule (VOITURE_NEUVE ou VOITURE_OCCASION)
     * @param isEndette true si le client a d'autres financements
     * @return la liste des types de documents requis
     */
    List<TypeDocument> getRequiredDocuments(boolean isGerant, String secteur, String typeVehicule, boolean isEndette);
}