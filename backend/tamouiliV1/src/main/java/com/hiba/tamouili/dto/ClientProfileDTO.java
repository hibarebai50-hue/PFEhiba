package com.hiba.tamouili.dto;

import lombok.*;

import java.time.LocalDate;

/**
 * DTO for GET /api/client/profile — returns client's own profile data.
 * Never exposes motDePasse.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ClientProfileDTO {
    private Long idClient;
    private String nom;
    private String prenom;
    private String email;
    private String telephone;
    private String adresse;
    private LocalDate dateNaissance;
    private String cin;
    private String statutProfessionnel;
    private String secteurTravail;
}
