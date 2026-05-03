package com.hiba.tamouili.service;

import com.hiba.tamouili.dto.CreateDemandeRequestDTO;
import com.hiba.tamouili.dto.SimulationRequestDTO;
import com.hiba.tamouili.dto.SimulationResponseDTO;
import com.hiba.tamouili.entity.Demande;
import com.hiba.tamouili.entity.StatutDemande;
import java.util.List;
import java.util.Optional;

/**
 * Service pour la gestion des demandes de financement
 * Gère le workflow de statut, le calcul du financement, le scoring, le dépôt et la validation
 */
public interface DemandeService {
    
    /**
     * Créer une nouvelle demande de financement (simulation initiale)
     * @param request les paramètres de la demande
     * @return la demande créée avec statut BROUILLON
     */
    Demande createDemande(CreateDemandeRequestDTO request);
    
    /**
     * Effectuer une simulation de financement
     * @param simulationRequest les paramètres de la simulation
     * @return les résultats de la simulation
     */
    SimulationResponseDTO simulateFinancement(SimulationRequestDTO simulationRequest);
    
    /**
     * Confirmer une demande et la rendre officielle
     * Passe le statut de BROUILLON à EN_ATTENTE_DOCUMENTS
     * @param demandeId l'ID de la demande à confirmer
     * @return la demande mise à jour
     */
    Demande confirmerDemande(Long demandeId);
    
    /**
     * Récupérer une demande par son ID
     * @param id l'ID de la demande
     * @return la demande trouvée ou vide si non trouvée
     */
    Optional<Demande> getDemandeById(Long id);
    
    /**
     * Mettre à jour le statut d'une demande selon le workflow
     * @param demandeId l'ID de la demande
     * @param nouveauStatut le nouveau statut à appliquer
     * @return la demande mise à jour
     */
    Demande updateStatutDemande(Long demandeId, StatutDemande nouveauStatut);
    
    /**
     * Passer une demande en analyse financière
     * @param demandeId l'ID de la demande
     * @return la demande mise à jour avec statut EN_ANALYSE
     */
    Demande passerEnAnalyse(Long demandeId);
    
    /**
     * Prendre une décision finale sur une demande
     * @param demandeId l'ID de la demande
     * @param decision le statut final (ACCEPTEE ou REFUSEE)
     * @return la demande mise à jour
     */
    Demande prendreDecisionFinale(Long demandeId, StatutDemande decision);
    
    /**
     * Annuler une demande
     * @param demandeId l'ID de la demande à annuler
     * @return la demande mise à jour avec statut REFUSEE
     */
    Demande annulerDemande(Long demandeId);
    
    /**
     * Récupérer toutes les demandes d'un client
     * @param clientId l'ID du client
     * @return la liste des demandes du client
     */
    List<Demande> getDemandesByClientId(Long clientId);
    
    /**
     * Récupérer les demandes par statut
     * @param statut le statut des demandes à récupérer
     * @return la liste des demandes avec le statut spécifié
     */
    List<Demande> getDemandesByStatut(StatutDemande statut);
    
    /**
     * Calculer le montant finançable selon les règles métier
     * 60% normal, 80% si 4CV, 30% si ≥9CV
     * @param prixVehicule le prix du véhicule
     * @param typeVehicule le type de véhicule (nombre de chevaux)
     * @return le montant finançable
     */
    Double calculerMontantFinancable(Double prixVehicule, Integer typeVehicule);
    
    /**
     * Calculer le taux d'endettement
     * @param revenuBrut le revenu brut du client
     * @param mensualitesExistantes les mensualités existantes
     * @return le taux d'endettement
     */
    Double calculerTauxEndettement(Double revenuBrut, Double mensualitesExistantes);
    
    /**
     * Calculer le scoring préliminaire
     * @param demande la demande pour laquelle calculer le scoring
     * @return le scoring calculé
     */
    com.hiba.tamouili.entity.Scoring calculerScoring(Demande demande);
    
    /**
     * Récupérer toutes les demandes
     * @return la liste de toutes les demandes
     */
    List<Demande> getAllDemandes();
    
    /**
     * Compter le nombre total de demandes
     * @return le nombre total de demandes
     */
    long countAll();
    
    /**
     * Compter le nombre de demandes par statut
     * @param statut le statut à compter
     * @return le nombre de demandes avec ce statut
     */
    long countByStatut(StatutDemande statut);
    
    /**
     * Supprimer une demande (seulement si BROUILLON ou EN_ATTENTE_DOCUMENTS)
     * @param demandeId l'ID de la demande à supprimer
     * @throws IllegalStateException si le statut ne permet pas la suppression
     */
    void deleteDemande(Long demandeId);
}