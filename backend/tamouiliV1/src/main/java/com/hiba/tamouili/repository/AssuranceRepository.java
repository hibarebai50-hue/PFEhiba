package com.hiba.tamouili.repository;

import com.hiba.tamouili.entity.Assurance;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.List;

@Repository
public interface AssuranceRepository extends JpaRepository<Assurance, Long> {
    
    List<Assurance> findByDemande_IdDemande(Long demandeId);
    
    List<Assurance> findByDemande_IdDemandeAndFinanceParBanque(Long demandeId, Boolean financeParBanque);
    
    List<Assurance> findByTypeAssuranceContainingIgnoreCase(String typeAssurance);
    
    @Query("SELECT a FROM Assurance a WHERE a.demande.idDemande = :demandeId ORDER BY a.dateSouscription DESC")
    List<Assurance> findByDemandeIdOrderByDateSouscriptionDesc(@Param("demandeId") Long demandeId);
    
    @Query("SELECT SUM(a.montantPrime) FROM Assurance a WHERE a.demande.idDemande = :demandeId")
    BigDecimal sumByDemandeId(@Param("demandeId") Long demandeId);
    
    @Query("SELECT COUNT(a) FROM Assurance a WHERE a.demande.idDemande = :demandeId")
    long countByDemandeId(@Param("demandeId") Long demandeId);
    
    List<Assurance> findByFinanceParBanqueTrue();
}

