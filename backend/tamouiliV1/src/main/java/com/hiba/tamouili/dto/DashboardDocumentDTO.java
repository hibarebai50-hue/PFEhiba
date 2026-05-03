package com.hiba.tamouili.dto;

import com.hiba.tamouili.entity.StatutDocument;
import lombok.*;

import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class DashboardDocumentDTO {
    
    private Long idDocument;
    
    private String typeDocument;
    
    private String clientNom;
    
    private String clientPrenom;
    
    private StatutDocument statut;
    
    private String commentaire;
    
    private LocalDateTime dateUpload;
}