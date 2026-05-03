package com.hiba.tamouili.service.impl;

import com.hiba.tamouili.service.EmailService;
import org.springframework.stereotype.Service;

/**
 * Mock email service implementation that logs to console.
 * This can be easily replaced with a real SMTP implementation later.
 */
@Service
public class EmailServiceImpl implements EmailService {

    @Override
    public void sendDecisionAcceptedEmail(String clientEmail, String clientNom, Long demandeId) {
        StringBuilder emailContent = new StringBuilder();
        emailContent.append("========================================\n");
        emailContent.append("EMAIL NOTIFICATION - DEMANDE ACCEPTEE\n");
        emailContent.append("========================================\n");
        emailContent.append("To: ").append(clientEmail).append("\n");
        emailContent.append("Subject: Votre demande de financement #").append(demandeId).append(" a ete acceptee\n");
        emailContent.append("----------------------------------------\n");
        emailContent.append("Cher(e) ").append(clientNom).append(",\n\n");
        emailContent.append("Nous avons le plaisir de vous informer que votre demande de financement #")
            .append(demandeId).append(" a ete acceptee.\n\n");
        emailContent.append("Vous pouvez desormais consulter les details de votre financement\n");
        emailContent.append("en vous connectant a votre espace client.\n\n");
        emailContent.append("Cordialement,\n");
        emailContent.append("Banque Zitouna - Service Financement\n");
        emailContent.append("========================================\n");

        System.out.println(emailContent.toString());
        System.out.println("[EMAIL SENT] Decision accepted email sent to: " + clientEmail);
    }

    @Override
    public void sendDecisionRefusedEmail(String clientEmail, String clientNom, Long demandeId, String motif) {
        StringBuilder emailContent = new StringBuilder();
        emailContent.append("========================================\n");
        emailContent.append("EMAIL NOTIFICATION - DEMANDE REFUSEE\n");
        emailContent.append("========================================\n");
        emailContent.append("To: ").append(clientEmail).append("\n");
        emailContent.append("Subject: Votre demande de financement #").append(demandeId).append("\n");
        emailContent.append("----------------------------------------\n");
        emailContent.append("Cher(e) ").append(clientNom).append(",\n\n");
        emailContent.append("Nous regrettons de vous informer que votre demande de financement #")
            .append(demandeId).append(" n'a pas ete acceptee.\n\n");
        
        if (motif != null && !motif.isEmpty()) {
            emailContent.append("Motif: ").append(motif).append("\n\n");
        }
        
        emailContent.append("Pour plus d'informations, n'hesitez pas a contacter\n");
        emailContent.append("notre service client.\n\n");
        emailContent.append("Cordialement,\n");
        emailContent.append("Banque Zitouna - Service Financement\n");
        emailContent.append("========================================\n");

        System.out.println(emailContent.toString());
        System.out.println("[EMAIL SENT] Decision refused email sent to: " + clientEmail);
    }

    @Override
    public void sendNewDemandeEmail(String employeEmail, Long demandeId) {
        StringBuilder emailContent = new StringBuilder();
        emailContent.append("========================================\n");
        emailContent.append("EMAIL NOTIFICATION - NOUVELLE DEMANDE\n");
        emailContent.append("========================================\n");
        emailContent.append("To: ").append(employeEmail).append("\n");
        emailContent.append("Subject: Nouvelle demande de financement #").append(demandeId).append("\n");
        emailContent.append("----------------------------------------\n");
        emailContent.append("Bonjour,\n\n");
        emailContent.append("Une nouvelle demande de financement #").append(demandeId)
            .append(" a ete soumise et attend votre traitement.\n\n");
        emailContent.append("Veuillez vous connecter a votre espace employe\n");
        emailContent.append("pour consulter et traiter cette demande.\n\n");
        emailContent.append("Cordialement,\n");
        emailContent.append("Systeme Tamouili\n");
        emailContent.append("========================================\n");

        System.out.println(emailContent.toString());
        System.out.println("[EMAIL SENT] New demande notification sent to: " + employeEmail);
    }
}
