package com.hiba.tamouili.dto;

import lombok.*;
import java.math.BigDecimal;
import java.time.LocalDate;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class EcheancierClientDTO {
    private Long idEcheance;
    private Integer numeroTranche;
    private LocalDate dateEcheance;
    private BigDecimal montantEcheance;
    private String etatPaiement;
    private Boolean hasRecu;
    private BigDecimal commissionRetard;
}
