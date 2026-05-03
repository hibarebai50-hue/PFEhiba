package com.hiba.tamouili.dto;

import lombok.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PaiementDTO {
    private Long idPaiement;
    private LocalDateTime datePaiement;
    private BigDecimal montantPaye;
    private String statutPaiement;
    private Boolean hasRecu;
}
