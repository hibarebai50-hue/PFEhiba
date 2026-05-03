package com.hiba.tamouili.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AdminEmployeUpdateDTO {
    private String nom;
    private String prenom;
    private String adresse;
    private String telMobile;
    private String telFixe;
    private String role;
}
