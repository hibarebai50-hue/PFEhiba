package com.hiba.tamouili.service;

import com.hiba.tamouili.entity.Notification;
import java.util.List;

/**
 * Service pour la gestion des notifications
 * Gère la création et l'envoi automatique des notifications
 */
public interface NotificationService {
    
    /**
     * Envoyer une notification à un client pour une demande spécifique
     * @param clientId l'ID du client destinataire
     * @param demandeId l'ID de la demande concernée
     * @param contenu le contenu de la notification
     * @param sujet le sujet de la notification
     * @return la notification créée
     */
    Notification envoyerNotification(Long clientId, Long demandeId, String contenu, String sujet);
    
    /**
     * Envoyer une notification automatique de changement de statut
     * @param clientId l'ID du client destinataire
     * @param demandeId l'ID de la demande concernée
     * @param ancienStatut l'ancien statut de la demande
     * @param nouveauStatut le nouveau statut de la demande
     * @return la notification créée
     */
    Notification envoyerNotificationChangementStatut(Long clientId, Long demandeId, String ancienStatut, String nouveauStatut);
    
    /**
     * Envoyer une notification de rappel pour documents manquants
     * @param clientId l'ID du client destinataire
     * @param demandeId l'ID de la demande concernée
     * @return la notification créée
     */
    Notification envoyerNotificationRappelDocuments(Long clientId, Long demandeId);
    
    /**
     * Marquer une notification comme lue
     * @param notificationId l'ID de la notification à marquer comme lue
     * @return la notification mise à jour
     */
    Notification marquerCommeLue(Long notificationId);
    
    /**
     * Récupérer toutes les notifications d'un client
     * @param clientId l'ID du client
     * @return la liste des notifications du client
     */
    List<Notification> getNotificationsByClientId(Long clientId);
    
    /**
     * Récupérer les notifications non lues d'un client
     * @param clientId l'ID du client
     * @return la liste des notifications non lues du client
     */
    List<Notification> getNotificationsNonLuesByClientId(Long clientId);
    
    /**
     * Envoyer une notification de confirmation de dépôt de demande
     * @param clientId l'ID du client
     * @param demandeId l'ID de la demande
     * @return la notification créée
     */
    Notification envoyerNotificationConfirmationDepot(Long clientId, Long demandeId);
    
    /**
     * Envoyer une notification de demande en analyse
     * @param clientId l'ID du client
     * @param demandeId l'ID de la demande
     * @return la notification créée
     */
    Notification envoyerNotificationEnAnalyse(Long clientId, Long demandeId);
    
    /**
     * Envoyer une notification de décision finale
     * @param clientId l'ID du client
     * @param demandeId l'ID de la demande
     * @param decision la décision prise (acceptée ou refusée)
     * @return la notification créée
     */
    Notification envoyerNotificationDecisionFinale(Long clientId, Long demandeId, String decision);
    
    /**
     * Marquer toutes les notifications d'un client comme lues
     * @param clientId l'ID du client
     */
    void markAllAsRead(Long clientId);
    
    /**
     * Compter le nombre de notifications non lues pour un client
     * @param clientId l'ID du client
     * @return le nombre de notifications non lues
     */
    Long countUnreadNotifications(Long clientId);
    
    /**
     * Récupérer les notifications non lues d'un client
     * @param clientId l'ID du client
     * @return la liste des notifications non lues
     */
    List<Notification> getUnreadNotifications(Long clientId);
    
    /**
     * Notifier l'employé responsable qu'un client a uploadé/re-uploadé un document
     */
    Notification notifyEmployeOfDocumentUpload(Long employeId, Long demandeId, String documentName);

    // Employee notification methods
    
    /**
     * Envoyer une notification à un employé pour une nouvelle demande
     * @param employeId l'ID de l'employé
     * @param demandeId l'ID de la demande
     * @return la notification créée
     */
    Notification notifyEmployeOfNewDemande(Long employeId, Long demandeId);
    
    /**
     * Envoyer une notification à un employé pour une décision
     * @param employeId l'ID de l'employé
     * @param demandeId l'ID de la demande
     * @param decision la décision prise
     * @return la notification créée
     */
    Notification notifyEmployeOfDecision(Long employeId, Long demandeId, String decision);
    
    /**
     * Récupérer toutes les notifications d'un employé
     * @param employeId l'ID de l'employé
     * @return la liste des notifications
     */
    List<Notification> getNotificationsByEmployeId(Long employeId);
    
    /**
     * Récupérer les notifications non lues d'un employé
     * @param employeId l'ID de l'employé
     * @return la liste des notifications non lues
     */
    List<Notification> getUnreadNotificationsByEmployeId(Long employeId);
    
    /**
     * Marquer toutes les notifications d'un employé comme lues
     * @param employeId l'ID de l'employé
     */
    void markAllAsReadForEmploye(Long employeId);
    
    /**
     * Compter les notifications non lues pour un employé
     * @param employeId l'ID de l'employé
     * @return le nombre de notifications non lues
     */
    Long countUnreadNotificationsForEmploye(Long employeId);
    
    /**
     * Marquer une notification comme lue par ID
     * @param notificationId l'ID de la notification
     */
    void markAsRead(Long notificationId);
    
    /**
     * Compter les notifications non lues pour un employé (alias)
     * @param employeId l'ID de l'employé
     * @return le nombre de notifications non lues
     */
    Long countUnreadNotificationsByEmployeId(Long employeId);

    // --- Notifications financement ---

    Notification notifyEmployeOfPaiementDeclare(Long employeId, Long financementId, Integer numeroTranche);

    Notification notifyEmployeOfRecuDemande(Long employeId, Long financementId, Integer numeroTranche);

    Notification notifyClientOfPaiementConfirme(Long clientId, Long financementId, Integer numeroTranche);

    Notification notifyClientOfRecuDisponible(Long clientId, Long financementId, Integer numeroTranche);

    Notification notifyClientOfRetard(Long clientId, Long financementId, Integer numeroTranche);
}