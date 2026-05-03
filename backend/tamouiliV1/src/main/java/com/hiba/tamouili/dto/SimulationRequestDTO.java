package com.hiba.tamouili.dto;

import com.hiba.tamouili.entity.TypeFinancement;
import lombok.*;

import java.math.BigDecimal;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SimulationRequestDTO {
    
    private TypeFinancement typeFinancement;
    
    private BigDecimal prixVehicule;
    
    private BigDecimal apport;
    
    private BigDecimal revenuBrut;
    
    private Integer dureeRemboursement;

    private Integer puissanceFiscale;

    private BigDecimal mensualiteAutresFinancements;
    
    // For capacity-based simulation (Mode 2)
    private BigDecimal mensualiteSouhaitee; // What the user can afford per month
}