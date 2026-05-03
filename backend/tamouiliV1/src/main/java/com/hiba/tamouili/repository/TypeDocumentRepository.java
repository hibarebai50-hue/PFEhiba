package com.hiba.tamouili.repository;

import com.hiba.tamouili.entity.CategorieDocument;
import com.hiba.tamouili.entity.TypeDocument;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface TypeDocumentRepository extends JpaRepository<TypeDocument, Long> {
    
    // Get all type documents (no filtering by type_client)
    List<TypeDocument> findByObligatoireTrue();
    
    List<TypeDocument> findByCategorie(CategorieDocument categorie);
    
    List<TypeDocument> findByNomDocumentContainingIgnoreCase(String nomDocument);
    
    boolean existsByNomDocument(String nomDocument);
    
    java.util.Optional<TypeDocument> findByCodeDocument(String codeDocument);
}