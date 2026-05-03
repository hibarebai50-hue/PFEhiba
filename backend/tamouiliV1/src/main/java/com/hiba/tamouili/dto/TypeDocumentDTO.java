package com.hiba.tamouili.dto;

import com.hiba.tamouili.entity.CategorieDocument;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * DTO for TypeDocument entity
 * Used to send document type information to the frontend
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class TypeDocumentDTO {
    
    private Long idTypeDoc;
    
    private CategorieDocument categorie;
    
    private String nomDocument;
    
    private String codeDocument;
    
    private Integer validiteMois;
    
    private Boolean obligatoire;
    
    private String remarque;
}
