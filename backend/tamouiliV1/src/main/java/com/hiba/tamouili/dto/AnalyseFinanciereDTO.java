package com.hiba.tamouili.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import java.math.BigDecimal;

/**
 * DTO pour l'analyse financière d'une demande
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AnalyseFinanciereDTO {
    private Long demandeId;
    private String clientNomComplet;
    private String email;
    private String telephone;
    private BigDecimal prixVehicule;
    private BigDecimal apport;
    private BigDecimal montantFinance;
    private Integer dureeRemboursement;
    private BigDecimal mensualiteEstimee;
    private BigDecimal revenuBrut;
    private BigDecimal tauxEndettement;
    private String scoring;
    private String statut;
    private Boolean documentsComplets;
    private Long nombreDocuments;
    private Long nombreDocumentsValides;
    private Long nombreDocumentsEnAttente;
}
