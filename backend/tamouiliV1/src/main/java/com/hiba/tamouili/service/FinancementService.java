package com.hiba.tamouili.service;

import com.hiba.tamouili.dto.FinancementClientDTO;
import com.hiba.tamouili.dto.FinancementDTO;
import com.hiba.tamouili.entity.Echeancier;
import com.hiba.tamouili.entity.Financement;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

public interface FinancementService {
    
    Financement creerFinancement(Long demandeId, Integer duree, BigDecimal taux);
    
    Optional<Financement> getFinancementByDemandeId(Long demandeId);
    
    FinancementDTO getFinancementWithEcheanciers(Long demandeId);
    
    void genererEcheancier(Financement financement);

    // --- Nouveau module financement ---

    FinancementClientDTO getFinancementByClient(Long clientId);

    void declarerPaiement(Long echeanceId, Long clientId);

    void demanderRecu(Long echeanceId, Long clientId);

    void verifierEtMarquerRetards();

    BigDecimal calculerCommissionRetard(Echeancier echeancier, BigDecimal tauxRetard);

    BigDecimal calculerMontantRestant(List<Echeancier> echeanciers);

    String calculerStatutGlobal(List<Echeancier> echeanciers);
}
