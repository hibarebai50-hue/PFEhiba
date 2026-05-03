package com.hiba.tamouili.dto;

import lombok.*;
import java.math.BigDecimal;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MensuelleStatsDTO {
    private String mois; // "2024-01"
    private Long nombreDemandes;
    private BigDecimal montantFinance;
    private Double tauxAcceptation;
}
