package com.hiba.tamouili.repository;

import com.hiba.tamouili.entity.Frais;
import com.hiba.tamouili.entity.TypeFrais;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.List;

@Repository
public interface FraisRepository extends JpaRepository<Frais, Long> {
    
    List<Frais> findByDemande_IdDemande(Long demandeId);
    
    List<Frais> findByTypeFrais(TypeFrais typeFrais);
    
    List<Frais> findByDemande_IdDemandeAndTypeFrais(Long demandeId, TypeFrais typeFrais);
    
    @Query("SELECT f FROM Frais f WHERE f.demande.idDemande = :demandeId ORDER BY f.dateApplication DESC")
    List<Frais> findByDemandeIdOrderByDateApplicationDesc(@Param("demandeId") Long demandeId);
    
    @Query("SELECT SUM(f.montant) FROM Frais f WHERE f.demande.idDemande = :demandeId")
    BigDecimal sumByDemandeId(@Param("demandeId") Long demandeId);
    
    @Query("SELECT COUNT(f) FROM Frais f WHERE f.demande.idDemande = :demandeId")
    long countByDemandeId(@Param("demandeId") Long demandeId);
    
    List<Frais> findByDateApplicationBetween(java.time.LocalDateTime startDate, java.time.LocalDateTime endDate);
}