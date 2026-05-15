package com.hiba.tamouili.entity;

import jakarta.persistence.*;
import lombok.*;
import com.fasterxml.jackson.annotation.JsonIgnore;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Entity
@Table(name = "demande")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Demande {
    
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_demande")
    private Long idDemande;
    
    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "id_client", nullable = false)
    @JsonIgnore
    private Client client;
    
    @Enumerated(EnumType.STRING)
    @Column(name = "type_financement", nullable = false)
    private TypeFinancement typeFinancement;
    
    @Column(name = "prix_vehicule", precision = 15, scale = 2)
    private BigDecimal prixVehicule;
    
    @Column(name = "apport", precision = 15, scale = 2)
    private BigDecimal apport;
    
    @Column(name = "revenu_brut", precision = 15, scale = 2)
    private BigDecimal revenuBrut;
    
    @Column(name = "duree_remboursement")
    private Integer dureeRemboursement;

    /** CIN du client au moment de la demande — saisi lors de l'ajout de demande */
    @Column(name = "cin", length = 20)
    private String cin;
    
    @Column(name = "montant_finance", precision = 15, scale = 2)
    private BigDecimal montantFinance;
    
    @Column(name = "mensualite_estimee", precision = 15, scale = 2)
    private BigDecimal mensualiteEstimee;
    
    @Column(name = "cout_total_indicatif", precision = 15, scale = 2)
    private BigDecimal coutTotalIndicatif;
    
    @Column(name = "taux_endettement", precision = 5, scale = 2)
    private BigDecimal tauxEndettement;
    
    @Enumerated(EnumType.STRING)
    @Column(name = "scoring")
    private Scoring scoring;
    
    @Enumerated(EnumType.STRING)
    @Column(name = "statut", nullable = false)
    private StatutDemande statut;
    
    @Enumerated(EnumType.STRING)
    @Column(name = "statut_financement")
    private StatutFinancement statutFinancement;
    
    @Column(name = "date_creation", nullable = false)
    private LocalDateTime dateCreation;
    
    @Column(name = "date_modification")
    private LocalDateTime dateModification;
    
    // OneToOne relationship with Simulation
    @OneToOne(fetch = FetchType.EAGER, cascade = CascadeType.ALL)
    @JoinColumn(name = "simulation_id")
    private Simulation simulation;
    
    // Relationships
    @OneToMany(mappedBy = "demande", fetch = FetchType.LAZY, cascade = CascadeType.ALL)
    @Builder.Default
    @JsonIgnore
    private List<Document> documents = new java.util.ArrayList<>();
    

    @OneToMany(mappedBy = "demande", fetch = FetchType.LAZY, cascade = CascadeType.ALL)
    @Builder.Default
    @JsonIgnore
    private List<Notification> notifications = new java.util.ArrayList<>();
    
    @OneToMany(mappedBy = "demande", fetch = FetchType.LAZY, cascade = CascadeType.ALL)
    @Builder.Default
    @JsonIgnore
    private List<Echeancier> echeanciers = new java.util.ArrayList<>();
    
    @OneToMany(mappedBy = "demande", fetch = FetchType.LAZY, cascade = CascadeType.ALL)
    @Builder.Default
    @JsonIgnore
    private List<HistoriqueDemande> historiqueDemandes = new java.util.ArrayList<>();
    
    // Lifecycle callbacks
    @PrePersist
    protected void onCreate() {
        dateCreation = LocalDateTime.now();
        if (statut == null) {
            statut = StatutDemande.BROUILLON;
        }
    }
    
    @PreUpdate
    protected void onUpdate() {
        dateModification = LocalDateTime.now();
    }
}