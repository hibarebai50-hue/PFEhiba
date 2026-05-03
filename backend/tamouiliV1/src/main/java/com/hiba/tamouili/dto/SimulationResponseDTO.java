package com.hiba.tamouili.dto;

import com.hiba.tamouili.entity.Scoring;
import lombok.*;

import java.math.BigDecimal;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SimulationResponseDTO {
    
    private BigDecimal montantFinance;
    
    private BigDecimal mensualiteEstimee;
    
    private BigDecimal coutTotalIndicatif;
    
    private BigDecimal tauxEndettement;
    
    private Scoring scoring;
    
    private String messageExplicatif;
    
    private Boolean eligible;
    
    private BigDecimal apportMinimumExige;
    
    private BigDecimal fraisEtudeDossier;
    
    private BigDecimal totalPrixAcquisition;
}