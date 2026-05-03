package com.hiba.tamouili.service.impl;

import com.hiba.tamouili.entity.Notification;
import com.hiba.tamouili.entity.StatutDemande;
import com.hiba.tamouili.repository.EmployeRepository;
import com.hiba.tamouili.repository.NotificationRepository;
import com.hiba.tamouili.service.NotificationService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import java.util.List;

/**
 * Implémentation du service Notification
 * Gère la création et l'envoi automatique des notifications
 */
@Service
public class NotificationServiceImpl implements NotificationService {

    @Autowired
    private NotificationRepository notificationRepository;
    
    @Autowired
    private com.hiba.tamouili.service.ClientService clientService;
    
    @Autowired
    private com.hiba.tamouili.service.DemandeService demandeService;

    @Autowired
    private EmployeRepository employeRepository;

    @Override
    public Notification envoyerNotification(Long clientId, Long demandeId, String contenu, String sujet) {
        Notification notification = new Notification();
        
        // Associer le client
        if (clientId != null) {
            com.hiba.tamouili.entity.Client client = clientService.getClientById(clientId)
                .orElseThrow(() -> new IllegalArgumentException("Client non trouvé avec l'ID: " + clientId));
            notification.setClient(client);
        }
        
        // Associer la demande
        if (demandeId != null) {
            com.hiba.tamouili.entity.Demande demande = demandeService.getDemandeById(demandeId)
                .orElseThrow(() -> new IllegalArgumentException("Demande non trouvée avec l'ID: " + demandeId));
            notification.setDemande(demande);
        }
        
        // Dans l'entité Notification, il n'y a qu'un champ 'message', donc on combine le sujet et le contenu
        notification.setMessage(sujet + ": " + contenu);
        notification.setLu(false);
        // dateEnvoi est défini automatiquement via @PrePersist
        
        return notificationRepository.save(notification);
    }

    @Override
    public Notification envoyerNotificationChangementStatut(Long clientId, Long demandeId, String ancienStatut, String nouveauStatut) {
        String contenu = "Le statut de votre demande a été modifié de " + ancienStatut + " à " + nouveauStatut + ".";
        String sujet = "Changement de statut de votre demande";
        
        return envoyerNotification(clientId, demandeId, contenu, sujet);
    }

    @Override
    public Notification envoyerNotificationRappelDocuments(Long clientId, Long demandeId) {
        String contenu = "Nous vous rappelons de soumettre les documents manquants pour votre demande.";
        String sujet = "Rappel: Documents manquants";
        
        return envoyerNotification(clientId, demandeId, contenu, sujet);
    }

    @Override
    public Notification marquerCommeLue(Long notificationId) {
        Notification notification = notificationRepository.findById(notificationId)
                .orElseThrow(() -> new IllegalArgumentException("Notification non trouvée avec l'ID: " + notificationId));

        notification.setLu(true);
        // L'entité Notification n'a pas de champ dateLecture, donc on ne peut pas le définir
        // On pourrait ajouter ce champ à l'entité si nécessaire

        return notificationRepository.save(notification);
    }

    @Override
    public List<Notification> getNotificationsByClientId(Long clientId) {
        return notificationRepository.findByClient_idClientOrderByDateEnvoiDesc(clientId);
    }

    @Override
    public List<Notification> getNotificationsNonLuesByClientId(Long clientId) {
        return notificationRepository.findByClient_idClientAndLuFalse(clientId);
    }

    @Override
    public Notification envoyerNotificationConfirmationDepot(Long clientId, Long demandeId) {
        String contenu = String.format("Votre demande N°%d est bien reçue et est en cours d'étude", demandeId);
        String sujet = "Confirmation de dépôt de demande";
        
        return envoyerNotification(clientId, demandeId, contenu, sujet);
    }

    @Override
    public Notification envoyerNotificationEnAnalyse(Long clientId, Long demandeId) {
        String contenu = "Votre demande de financement est maintenant en cours d'analyse par notre équipe.";
        String sujet = "Demande en analyse";
        
        return envoyerNotification(clientId, demandeId, contenu, sujet);
    }

    @Override
    public Notification envoyerNotificationDecisionFinale(Long clientId, Long demandeId, String decision) {
        String contenu;
        if (StatutDemande.ACCEPTEE.toString().equals(decision)) {
            contenu = "Félicitations! Votre demande de financement a été acceptée. Notre équipe vous contactera bientôt pour la suite.";
        } else if (StatutDemande.REFUSEE.toString().equals(decision)) {
            contenu = "Malheureusement, votre demande de financement a été refusée. Contactez-nous pour plus d'informations.";
        } else {
            contenu = "Une décision a été prise concernant votre demande de financement: " + decision + ".";
        }
        
        String sujet = "Décision finale sur votre demande";
        
        return envoyerNotification(clientId, demandeId, contenu, sujet);
    }
    
    @Override
    public void markAllAsRead(Long clientId) {
        List<Notification> notifications = notificationRepository.findByClient_idClientOrderByDateEnvoiDesc(clientId);
        for (Notification notification : notifications) {
            notification.setLu(true);
        }
        notificationRepository.saveAll(notifications);
    }
    
    @Override
    public Long countUnreadNotifications(Long clientId) {
        return notificationRepository.countByClient_idClientAndLuFalse(clientId);
    }
    
    @Override
    public List<Notification> getUnreadNotifications(Long clientId) {
        return notificationRepository.findByClient_idClientAndLuFalse(clientId);
    }
    
    // Employee notification methods
    
    /**
     * Méthode privée centralisée pour créer une notification employé
     * id_client est volontairement NULL — notification destinée à l'employé uniquement
     */
    private Notification creerNotificationEmploye(Long employeId, Long demandeId, String message) {
        Notification notification = new Notification();

        // Charger l'employé depuis la base via le repository injecté
        com.hiba.tamouili.entity.Employe employe = employeRepository.findById(employeId)
            .orElseThrow(() -> new IllegalArgumentException("Employe non trouve: " + employeId));
        notification.setEmploye(employe);

        // client = NULL intentionnellement (notification employé)
        notification.setClient(null);

        if (demandeId != null) {
            com.hiba.tamouili.entity.Demande demande = demandeService.getDemandeById(demandeId)
                .orElse(null);
            if (demande != null) notification.setDemande(demande);
        }

        notification.setMessage(message);
        notification.setLu(false);
        return notificationRepository.save(notification);
    }

    @Override
    public Notification notifyEmployeOfDocumentUpload(Long employeId, Long demandeId, String documentName) {
        if (employeId == null) return null;
        String message = "Un nouveau document a ete ajoute pour la demande n° " + demandeId
                + " : " + documentName;
        return creerNotificationEmploye(employeId, demandeId, message);
    }

    @Override
    public Notification notifyEmployeOfNewDemande(Long employeId, Long demandeId) {
        if (employeId == null) return null;
        String message = "Nouvelle demande de financement #" + demandeId
                + " soumise et en attente de traitement.";
        return creerNotificationEmploye(employeId, demandeId, message);
    }
    
    @Override
    public Notification notifyEmployeOfDecision(Long employeId, Long demandeId, String decision) {
        if (employeId == null) return null;
        String message = "Decision prise pour la demande #" + demandeId + ": " + decision;
        return creerNotificationEmploye(employeId, demandeId, message);
    }
    
    @Override
    public List<Notification> getNotificationsByEmployeId(Long employeId) {
        return notificationRepository.findByEmploye_IdOrderByDateEnvoiDesc(employeId);
    }
    
    @Override
    public List<Notification> getUnreadNotificationsByEmployeId(Long employeId) {
        return notificationRepository.findByEmploye_IdAndLuFalse(employeId);
    }
    
    @Override
    public void markAllAsReadForEmploye(Long employeId) {
        List<Notification> notifications = notificationRepository.findByEmploye_IdOrderByDateEnvoiDesc(employeId);
        for (Notification notification : notifications) {
            notification.setLu(true);
        }
        notificationRepository.saveAll(notifications);
    }
    
    @Override
    public Long countUnreadNotificationsForEmploye(Long employeId) {
        return notificationRepository.countByEmploye_IdAndLuFalse(employeId);
    }
    
    @Override
    public void markAsRead(Long notificationId) {
        Notification notification = notificationRepository.findById(notificationId)
            .orElseThrow(() -> new IllegalArgumentException("Notification non trouvée avec l'ID: " + notificationId));
        
        notification.setLu(true);
        notificationRepository.save(notification);
    }
    
    @Override
    public Long countUnreadNotificationsByEmployeId(Long employeId) {
        // Alias for countUnreadNotificationsForEmploye
        return countUnreadNotificationsForEmploye(employeId);
    }

    // --- Notifications financement ---

    @Override
    public Notification notifyEmployeOfPaiementDeclare(Long employeId, Long financementId, Integer numeroTranche) {
        if (employeId == null) return null;
        String message = "Le client a déclaré le paiement de la tranche " + numeroTranche
                + " pour le financement #" + financementId + ". Veuillez confirmer.";
        return creerNotificationEmploye(employeId, null, message);
    }

    @Override
    public Notification notifyEmployeOfRecuDemande(Long employeId, Long financementId, Integer numeroTranche) {
        if (employeId == null) return null;
        String message = "Le client demande le reçu de la tranche " + numeroTranche
                + " pour le financement #" + financementId + ".";
        return creerNotificationEmploye(employeId, null, message);
    }

    @Override
    public Notification notifyClientOfPaiementConfirme(Long clientId, Long financementId, Integer numeroTranche) {
        if (clientId == null) return null;
        String message = "Votre paiement de la tranche " + numeroTranche
                + " pour le financement #" + financementId + " a été confirmé.";
        return creerNotificationClient(clientId, message);
    }

    @Override
    public Notification notifyClientOfRecuDisponible(Long clientId, Long financementId, Integer numeroTranche) {
        if (clientId == null) return null;
        String message = "Le reçu de la tranche " + numeroTranche
                + " est disponible pour le financement #" + financementId + ".";
        return creerNotificationClient(clientId, message);
    }

    @Override
    public Notification notifyClientOfRetard(Long clientId, Long financementId, Integer numeroTranche) {
        if (clientId == null) return null;
        String message = "La tranche " + numeroTranche + " du financement #" + financementId
                + " est en retard. Veuillez régulariser votre situation.";
        return creerNotificationClient(clientId, message);
    }

    private Notification creerNotificationClient(Long clientId, String message) {
        Notification notification = new Notification();
        com.hiba.tamouili.entity.Client client = clientService.getClientById(clientId)
            .orElseThrow(() -> new IllegalArgumentException("Client non trouvé: " + clientId));
        notification.setClient(client);
        notification.setEmploye(null);
        notification.setMessage(message);
        notification.setLu(false);
        return notificationRepository.save(notification);
    }
}
