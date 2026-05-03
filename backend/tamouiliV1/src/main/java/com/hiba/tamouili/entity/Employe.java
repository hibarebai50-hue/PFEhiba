package com.hiba.tamouili.entity;

import jakarta.persistence.*;
import lombok.*;
import com.fasterxml.jackson.annotation.JsonIgnore;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "employe")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Employe {
    
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    private Long id;
    
    @Column(name = "nom", nullable = false, length = 100)
    private String nom;
    
    @Column(name = "prenom", nullable = false, length = 100)
    private String prenom;
    
    @Column(name = "email", nullable = false, unique = true, length = 150)
    private String email;
    
    @Column(name = "password", nullable = false)
    @JsonIgnore
    private String password;
    
    @Column(name = "created_at", nullable = false)
    @Builder.Default
    private LocalDateTime createdAt = LocalDateTime.now();
    
    @Column(name = "role", length = 50)
    @Builder.Default
    private String role = "EMPLOYEE"; // EMPLOYEE, ADMIN
    
    @Column(name = "active")
    @Builder.Default
    private Boolean active = true;
    
    // New fields for admin management
    @Column(name = "adresse", length = 255)
    private String adresse;
    
    @Column(name = "telephone_fixe", length = 20)
    private String telephoneFixe;
    
    @Column(name = "telephone_mobile", length = 20)
    private String telephoneMobile;
    
    @Column(name = "date_naissance")
    private LocalDate dateNaissance;
    
    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
        if (role == null) {
            role = "EMPLOYEE";
        }
        if (active == null) {
            active = true;
        }
    }
}
