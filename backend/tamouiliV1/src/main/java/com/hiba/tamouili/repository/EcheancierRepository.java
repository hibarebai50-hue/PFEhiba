package com.hiba.tamouili.repository;

import com.hiba.tamouili.entity.Echeancier;
import com.hiba.tamouili.entity.EtatPaiement;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;

@Repository
public interface EcheancierRepository extends JpaRepository<Echeancier, Long> {
    
    List<Echeancier> findByDemande_IdDemande(Long demandeId);
    
    List<Echeancier> findByFinancement_IdFinancement(Long financementId);
    
    List<Echeancier> findByEtatPaiement(EtatPaiement etatPaiement);
    
    long countByEtatPaiement(EtatPaiement etatPaiement);
    
    @Query("SELECT e FROM Echeancier e WHERE e.dateEcheance < :today AND e.etatPaiement != :etat")
    List<Echeancier> findOverdueEcheanciers(@Param("today") LocalDate today, @Param("etat") EtatPaiement etat);
}
