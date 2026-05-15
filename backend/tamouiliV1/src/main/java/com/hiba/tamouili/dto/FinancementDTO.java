package com.hiba.tamouili.dto;

import lombok.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class FinancementDTO {
    private Long idFinancement;
    private Long demandeId;
    private String clientNom;
    private String clientPrenom;
    private String clientCin;
    private BigDecimal montant;
    private Integer duree;
    private BigDecimal taux;
    private LocalDateTime dateDebut;
    private LocalDateTime dateFin;
    private BigDecimal mensualite;
    private List<EcheancierDTO> echeanciers;
    
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class EcheancierDTO {
        private Long idEcheance;
        private LocalDateTime dateEcheance;
        private BigDecimal montantEcheance;
        private String etatPaiement;
        private Boolean estPaye;
    }
}
