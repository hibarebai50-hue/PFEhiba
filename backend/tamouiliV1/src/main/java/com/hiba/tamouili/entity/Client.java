package com.hiba.tamouili.entity;

import jakarta.persistence.*;
import lombok.*;
import com.fasterxml.jackson.annotation.JsonIgnore;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;


@Entity
@Table(name = "client")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Client {
    
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_client")
    private Long idClient;
    
    @Column(name = "nom", nullable = false, length = 100)
    private String nom;
    
    @Column(name = "prenom", nullable = false, length = 100)
    private String prenom;
    
    @Column(name = "email", nullable = false, unique = true, length = 150)
    private String email;
    
    @Column(name = "telephone", length = 20)
    private String telephone;
    
    @Column(name = "mot_de_passe", nullable = false)
    private String motDePasse;
    
    @Column(name = "date_naissance")
    private LocalDate dateNaissance;
    
    @Column(name = "adresse", columnDefinition = "TEXT")
    private String adresse;

    // ── New profile fields (nullable for backward compat with existing rows) ──
    @Column(name = "cin", length = 8, unique = true)
    private String cin;

    @Column(name = "statut_professionnel", length = 20)
    private String statutProfessionnel; // GERANT | NON_GERANT

    @Column(name = "secteur_travail", length = 10)
    private String secteurTravail; // PRIVE | PUBLIC

    @Column(name = "date_creation", nullable = false)
    private LocalDateTime dateCreation;
    
    // Relationships
    @OneToMany(mappedBy = "client", fetch = FetchType.LAZY, cascade = CascadeType.ALL)
    @Builder.Default
    @JsonIgnore
    private List<Demande> demandes = new java.util.ArrayList<>();
    
    @OneToMany(mappedBy = "client", fetch = FetchType.LAZY, cascade = CascadeType.ALL)
    @Builder.Default
    @JsonIgnore
    private List<Notification> notifications = new java.util.ArrayList<>();
    
    // Constructors for convenience
    @PrePersist
    protected void onCreate() {
        dateCreation = LocalDateTime.now();
    }
}