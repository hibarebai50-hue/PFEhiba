package com.hiba.tamouili.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AdminEmployeResponseDTO {
    private Long id;
    private String nom;
    private String prenom;
    private String email;
    private String role;
    private LocalDate dateNaissance;
    private String adresse;
    private String telMobile;
    private String telFixe;
    private LocalDateTime createdAt;
    private Boolean active;
}
