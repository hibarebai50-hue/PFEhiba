package com.hiba.tamouili.repository;

import com.hiba.tamouili.entity.Demande;
import com.hiba.tamouili.entity.Scoring;
import com.hiba.tamouili.entity.StatutDemande;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.List;

@Repository
public interface DemandeRepository extends JpaRepository<Demande, Long> {
    
    List<Demande> findByClient_IdClient(Long clientId);
    
    List<Demande> findByStatut(StatutDemande statut);
    
    List<Demande> findByScoring(Scoring scoring);
    
    List<Demande> findByClient_IdClientAndStatut(Long clientId, StatutDemande statut);
    
    List<Demande> findByTypeFinancement(com.hiba.tamouili.entity.TypeFinancement typeFinancement);
    
    List<Demande> findByClient_IdClientOrderByDateCreationDesc(Long clientId);
    
    long countByStatut(StatutDemande statut);
    
    List<Demande> findByDateCreationBetween(java.time.LocalDateTime startDate, java.time.LocalDateTime endDate);
    
    long countByStatutAndDateCreationBetween(StatutDemande statut, java.time.LocalDateTime start, java.time.LocalDateTime end);
    
    long countByDateCreationBetween(java.time.LocalDateTime start, java.time.LocalDateTime end);
    
    /**
     * Sum montantFinance for demandes with a specific statut
     * Used for calculating total financed amount for accepted demandes
     */
    @Query("SELECT SUM(d.montantFinance) FROM Demande d WHERE d.statut = :statut AND d.montantFinance IS NOT NULL")
    BigDecimal sumMontantFinanceByStatut(@Param("statut") StatutDemande statut);

    @Query("SELECT SUM(d.montantFinance) FROM Demande d WHERE d.statut = :statut AND d.montantFinance IS NOT NULL AND d.dateCreation BETWEEN :start AND :end")
    BigDecimal sumMontantFinanceByStatutAndDateCreationBetween(@Param("statut") StatutDemande statut,
                                                               @Param("start") java.time.LocalDateTime start,
                                                               @Param("end") java.time.LocalDateTime end);

    List<Demande> findTop5ByOrderByDateCreationDesc();
}