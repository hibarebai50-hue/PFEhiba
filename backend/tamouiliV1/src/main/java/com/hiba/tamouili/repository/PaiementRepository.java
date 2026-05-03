package com.hiba.tamouili.repository;

import com.hiba.tamouili.entity.EtatPaiement;
import com.hiba.tamouili.entity.Paiement;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface PaiementRepository extends JpaRepository<Paiement, Long> {
    
    List<Paiement> findByEcheancier_IdEcheance(Long echeancierId);
    
    List<Paiement> findByStatutPaiement(EtatPaiement statutPaiement);
    
    long countByStatutPaiement(EtatPaiement statutPaiement);
}
