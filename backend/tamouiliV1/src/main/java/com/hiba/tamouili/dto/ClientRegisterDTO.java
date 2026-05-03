package com.hiba.tamouili.dto;

import lombok.*;

/**
 * DTO pour l'inscription d'un nouveau client (SANS vérification OTP)
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ClientRegisterDTO {
    
    @NonNull
    private String nom;
    
    @NonNull
    private String prenom;
    
    @NonNull
    private String email;
    
    @NonNull
    private String telephone;
    
    @NonNull
    private String motDePasse;
    
    @NonNull
    private String dateNaissance;
    
    @NonNull
    private String adresse;
    
    // Removed idTypeClient - no longer used
    // Removed otpCode - registration does not require OTP verification
}
