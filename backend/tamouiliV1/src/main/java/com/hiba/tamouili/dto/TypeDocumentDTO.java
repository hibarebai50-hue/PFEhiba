package com.hiba.tamouili.dto;

import com.hiba.tamouili.entity.CategorieDocument;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * DTO for TypeDocument entity.
 * Retourné par /api/documents/type-documents/required avec le profil filtré.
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

    /**
     * Indique la condition métier qui rend ce document requis.
     * Exemples : "GERANT", "PRIVE", "ENDETTE", "VOITURE_OCCASION", null (toujours requis).
     * Permet au frontend d'afficher une annotation contextuelle sans logique métier.
     */
    private String profilRequis;
}
