package com.hiba.tamouili.dto;

import lombok.*;

/**
 * DTO pour la réponse d'inscription client
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ClientRegisterResponseDTO {
    
    private boolean success;
    private String message;
    private Long clientId;
    private String email;
    private String nom;
    private String prenom;
}
