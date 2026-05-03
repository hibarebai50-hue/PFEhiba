package com.hiba.tamouili.repository;

import com.hiba.tamouili.entity.Financement;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Optional;

@Repository
public interface FinancementRepository extends JpaRepository<Financement, Long> {
    
    Optional<Financement> findByDemande_IdDemande(Long demandeId);
    
    Optional<Financement> findByDemande_Client_IdClient(Long clientId);
    
    @Query("SELECT COUNT(f) FROM Financement f WHERE f.dateDebut BETWEEN :start AND :end")
    Long countByDateDebutBetween(@Param("start") LocalDateTime start, @Param("end") LocalDateTime end);
    
    @Query("SELECT SUM(f.montant) FROM Financement f WHERE f.dateDebut BETWEEN :start AND :end")
    BigDecimal sumMontantByDateDebutBetween(@Param("start") LocalDateTime start, @Param("end") LocalDateTime end);
    
    @Query("SELECT f FROM Financement f JOIN FETCH f.echeanciers WHERE f.demande.idDemande = :demandeId")
    Optional<Financement> findByDemandeIdWithEcheanciers(@Param("demandeId") Long demandeId);
}
