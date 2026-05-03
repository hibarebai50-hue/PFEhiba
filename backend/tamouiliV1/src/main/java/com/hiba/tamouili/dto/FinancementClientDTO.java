package com.hiba.tamouili.dto;

import lombok.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class FinancementClientDTO {
    private Long idFinancement;
    private Long demandeId;
    private BigDecimal montant;
    private BigDecimal apport;
    private Integer duree;
    private BigDecimal mensualite;
    private BigDecimal montantRestant;
    private LocalDateTime dateDebut;
    private List<EcheancierClientDTO> echeanciers;
    private List<PaiementDTO> paiements;
}
