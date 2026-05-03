package com.hiba.tamouili.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.*;

/**
 * DTO for employee decision on a demande
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DecisionDemandeDTO {
    
    @NotBlank(message = "La décision est obligatoire")
    private String decision; // "ACCEPTEE", "REFUSEE", or "EN_ATTENTE_DOCUMENTS"
    
    private String commentaire; // Optional for ACCEPT, required for REFUSE
}
