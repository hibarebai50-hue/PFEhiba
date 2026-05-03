package com.hiba.tamouili.entity;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;

/**
 * Simulation entity - stores client input and simulation results
 * Linked OneToOne with Demande
 */
@Entity
@Table(name = "simulation")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Simulation {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_simulation")
    private Long id;

    // ========== CLIENT INPUT DATA ==========
    
    @Column(name = "puissance_fiscale")
    private Integer puissanceFiscale;
    
    @Column(name = "type_vehicule")
    private String typeVehicule;
    
    @Column(name = "statut_professionnel")
    private String statutProfessionnel;
    
    @Column(name = "secteur_travail")
    private String secteurTravail;
    
    @Column(name = "total_prix_acquisition", precision = 15, scale = 2)
    private BigDecimal totalPrixAcquisition; // TPA
    
    @Column(name = "apport_propre", precision = 15, scale = 2)
    private BigDecimal apportPropre;
    
    @Column(name = "revenu_mensuel", precision = 15, scale = 2)
    private BigDecimal revenuMensuel;
    
    @Column(name = "mensualite_autres", precision = 15, scale = 2)
    private BigDecimal mensualiteAutres;
    
    @Column(name = "duree_annees")
    private Integer dureeAnnees;

    // ========== SIMULATION RESULTS ==========
    
    @Column(name = "mensualite", precision = 15, scale = 2)
    private BigDecimal mensualite;
    
    @Column(name = "montant_finance", precision = 15, scale = 2)
    private BigDecimal montantFinance;
    
    @Column(name = "frais_dossier", precision = 15, scale = 2)
    private BigDecimal fraisDossier;
    
    @Column(name = "taux_endettement", precision = 5, scale = 2)
    private BigDecimal tauxEndettement;

    // ========== RELATIONS ==========
    
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_client", nullable = false)
    private Client client;
    
    @OneToOne(mappedBy = "simulation", fetch = FetchType.LAZY)
    private Demande demande;
}
