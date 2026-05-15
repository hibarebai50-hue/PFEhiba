package com.hiba.tamouili.dto;

import com.hiba.tamouili.entity.TypeFinancement;
import lombok.*;

import java.math.BigDecimal;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CreateDemandeRequestDTO {
    
    private Long clientId;
    
    private TypeFinancement typeFinancement;

    /** CIN du client — obligatoire à la soumission de la demande */
    private String cin;
    
    private BigDecimal prixVehicule;
    
    private BigDecimal apport;
    
    private BigDecimal revenuBrut;
    
    private Integer dureeRemboursement;
    
    // Simulation results (MUST be provided)
    private BigDecimal montantFinance;
    
    private BigDecimal mensualiteEstimee;
    
    private BigDecimal tauxEndettement;
    
    private String scoring;  // Will be converted to Scoring enum
    
    private BigDecimal coutTotalIndicatif;
    
    // ========== Simulation Input Data ==========
    private Integer puissanceFiscale;
    private String typeVehicule;
    private String statutProfessionnel;
    private String secteurTravail;
    private BigDecimal totalPrixAcquisition;
    private BigDecimal apportPropre;
    private BigDecimal revenuMensuel;
    private BigDecimal mensualiteAutres;
    private Integer dureeAnnees;
    
    // Simulation Results
    private BigDecimal mensualite;
    private BigDecimal fraisDossier;
}