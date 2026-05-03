package com.hiba.tamouili.dto;

import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class DocumentUploadDTO {
    
    private Long demandeId;
    
    private Long typeDocumentId;
    
    private String fileName;
}