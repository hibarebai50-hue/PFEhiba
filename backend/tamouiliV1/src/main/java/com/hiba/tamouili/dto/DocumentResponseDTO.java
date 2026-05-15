package com.hiba.tamouili.dto;

import com.hiba.tamouili.entity.StatutDocument;
import lombok.*;

import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class DocumentResponseDTO {

    private Long idDocument;

    private String nomDocument;

    private StatutDocument statut;

    private LocalDateTime dateUpload;

    /** ID du TypeDocument associé — utile pour le re-upload côté client */
    private Long typeDocumentId;

    /** Nom du TypeDocument — pour affichage */
    private String typeDocumentNom;

    /** Commentaire de refus ou de signalement */
    private String commentaire;
}
