package com.hiba.tamouili.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AdminEmployeCreateDTO {
    private String nom;
    private String prenom;
    private String email;
    private String password;
    private String role; // ROLE_EMPLOYEE or ROLE_ADMIN
    private LocalDate dateNaissance;
    private String adresse;
    private String telMobile;
    private String telFixe;
}
