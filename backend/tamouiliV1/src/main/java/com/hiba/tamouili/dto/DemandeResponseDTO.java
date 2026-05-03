package com.hiba.tamouili.dto;

import com.hiba.tamouili.entity.Scoring;
import com.hiba.tamouili.entity.StatutDemande;
import com.hiba.tamouili.entity.TypeFinancement;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class DemandeResponseDTO {
    
    private Long idDemande;
    
    private StatutDemande statut;
    
    private Scoring scoring;
    
    private LocalDateTime dateCreation;
    
    private TypeFinancement typeFinancement;
    
    private BigDecimal montantFinance;
    
    private BigDecimal mensualiteEstimee;
    
    private BigDecimal prixVehicule;
}