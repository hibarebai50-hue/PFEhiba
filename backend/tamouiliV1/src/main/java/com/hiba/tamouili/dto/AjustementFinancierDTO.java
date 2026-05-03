package com.hiba.tamouili.dto;

import lombok.*;
import java.math.BigDecimal;

/**
 * DTO for employee financial adjustment before accepting a demande
 * Contains fields from both DEMANDE and SIMULATION tables
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AjustementFinancierDTO {
    
    // ========== PARTIE A - DEMANDE FIELDS ==========
    private BigDecimal prixVehicule;
    private BigDecimal coutTotalIndicatif;
    private BigDecimal montantFinance;
    private BigDecimal mensualiteEstimee;
    private BigDecimal tauxEndettement;
    
    // ========== PARTIE B - SIMULATION FIELDS ==========
    private BigDecimal apportPropre;
    private BigDecimal fraisDossier;
    private BigDecimal totalPrixAcquisition;
    private BigDecimal montantFinanceSimulation;
    private BigDecimal mensualite;
    private BigDecimal mensualiteAutres;
    private BigDecimal revenuMensuel;
    private BigDecimal tauxEndettementSimulation;
    
    // Decision comment (optional)
    private String commentaire;
}
