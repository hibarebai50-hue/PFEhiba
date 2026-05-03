package com.hiba.tamouili.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;

/**
 * DTO pour la décision finale sur une demande
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class DecisionFinaleDTO {
    private Long demandeId;
    private String decision; // ACCEPTEE ou REFUSEE
    private String motif;
    private BigDecimal montantFinal;
    private Integer dureeFinale;
    private BigDecimal tauxMargeBenefice;
}
