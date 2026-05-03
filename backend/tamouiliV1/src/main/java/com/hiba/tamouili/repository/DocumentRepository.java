package com.hiba.tamouili.repository;

import com.hiba.tamouili.entity.Document;
import com.hiba.tamouili.entity.StatutDocument;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface DocumentRepository extends JpaRepository<Document, Long> {
    
    List<Document> findByDemande_IdDemande(Long demandeId);
    
    List<Document> findByStatut(StatutDocument statut);
    
    List<Document> findByDemande_IdDemandeAndStatut(Long demandeId, StatutDocument statut);
    
    List<Document> findByTypeDocument_idTypeDoc(Long typeDocumentId);
    
    List<Document> findByDemande_IdDemandeOrderByDateUploadDesc(Long demandeId);
    
    long countByDemande_IdDemande(Long demandeId);
    
    long countByStatut(StatutDocument statut);
    
    List<Document> findByCheminFichierContaining(String fileNamePattern);
    
    // Find document by demande and type
    Optional<Document> findByDemande_IdDemandeAndTypeDocument_IdTypeDoc(Long demandeId, Long typeDocumentId);
}