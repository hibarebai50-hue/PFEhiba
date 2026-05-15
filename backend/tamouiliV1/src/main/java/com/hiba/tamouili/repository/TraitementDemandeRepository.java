package com.hiba.tamouili.repository;

import com.hiba.tamouili.entity.TraitementDemande;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface TraitementDemandeRepository extends JpaRepository<TraitementDemande, Long> {

    /** Trouve le traitement associé à une demande (0 ou 1 résultat). */
    Optional<TraitementDemande> findByDemande_IdDemande(Long idDemande);

    /** Vérifie si un traitement existe pour une demande donnée. */
    boolean existsByDemande_IdDemande(Long idDemande);
}
