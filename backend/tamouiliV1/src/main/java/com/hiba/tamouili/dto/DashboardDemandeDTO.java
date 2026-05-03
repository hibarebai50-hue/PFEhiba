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
public class DashboardDemandeDTO {
    
    private Long idDemande;
    
    private String clientNom;
    
    private String clientPrenom;
    
    private TypeFinancement typeFinancement;
    
    private BigDecimal montantFinance;
    
    private StatutDemande statut;
    
    private Scoring scoring;
    
    private LocalDateTime dateCreation;
}