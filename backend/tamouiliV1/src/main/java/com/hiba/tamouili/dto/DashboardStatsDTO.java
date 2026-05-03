package com.hiba.tamouili.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import java.math.BigDecimal;

/**
 * DTO pour les statistiques du tableau de bord
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class DashboardStatsDTO {
    private Long totalDemandes;
    private Long demandesEnAttente;
    private Long demandesEnAnalyse;
    private Long demandesAcceptees;
    private Long demandesRefusees;
    private Long documentsEnAttente;
    private BigDecimal montantTotalFinance;
    private Long nouveauxClients;
}
