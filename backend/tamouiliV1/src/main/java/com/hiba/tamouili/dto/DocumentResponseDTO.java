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
}