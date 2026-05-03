package com.hiba.tamouili.dto;

import lombok.*;
import java.math.BigDecimal;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class EmployeStatsDTO {
    private Long totalDemandes;
    private Long acceptees;
    private Long refusees;
    private Long enAttente;
    private Long enAnalyse;
    private BigDecimal montantTotalFinance;
    private Double tauxAcceptation; // percentage
    private Double delaiMoyenTraitement; // in days
}
