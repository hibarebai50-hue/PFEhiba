package com.hiba.tamouili.service;

public interface EmailService {
    
    /**
     * Send email when demande is accepted
     */
    void sendDecisionAcceptedEmail(String clientEmail, String clientNom, Long demandeId);
    
    /**
     * Send email when demande is refused
     */
    void sendDecisionRefusedEmail(String clientEmail, String clientNom, Long demandeId, String motif);
    
    /**
     * Send email to employee when new demande is created
     */
    void sendNewDemandeEmail(String employeEmail, Long demandeId);
}
