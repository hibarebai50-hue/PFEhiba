package com.hiba.tamouili.dto;

import lombok.*;

import java.time.LocalDate;

/**
 * DTO for PUT /api/client/profile — fields the client is allowed to update.
 * Email and motDePasse are intentionally excluded (separate flows).
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ClientProfileUpdateDTO {
    private String telephone;
    private String adresse;
    private LocalDate dateNaissance;
    private String cin;               // 8 numeric digits, unique
    private String statutProfessionnel; // GERANT | NON_GERANT
    private String secteurTravail;      // PRIVE | PUBLIC
}
