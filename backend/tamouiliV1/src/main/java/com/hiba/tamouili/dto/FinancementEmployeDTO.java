package com.hiba.tamouili.dto;

import lombok.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Data
@EqualsAndHashCode(callSuper = false)
@NoArgsConstructor
@AllArgsConstructor
public class FinancementEmployeDTO extends FinancementDTO {
    private String statutGlobal;
    private String clientEmail;

    @Builder(builderMethodName = "employeBuilder")
    public FinancementEmployeDTO(Long idFinancement, Long demandeId, String clientNom, String clientPrenom,
                                  String clientCin,
                                  BigDecimal montant, Integer duree, BigDecimal taux,
                                  LocalDateTime dateDebut, LocalDateTime dateFin, BigDecimal mensualite,
                                  List<EcheancierDTO> echeanciers,
                                  String statutGlobal, String clientEmail) {
        super(idFinancement, demandeId, clientNom, clientPrenom, clientCin, montant, duree, taux,
              dateDebut, dateFin, mensualite, echeanciers);
        this.statutGlobal = statutGlobal;
        this.clientEmail = clientEmail;
    }
}
