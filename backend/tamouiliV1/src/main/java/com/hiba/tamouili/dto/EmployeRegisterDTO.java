package com.hiba.tamouili.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class EmployeRegisterDTO {
    private String nom;
    private String prenom;
    private String email;
    private String password;
}
