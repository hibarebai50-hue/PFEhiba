package com.hiba.tamouili.entity;

import jakarta.persistence.*;
import lombok.*;
import com.fasterxml.jackson.annotation.JsonIgnore;

import java.time.LocalDateTime;

/**
 * Représente la phase de traitement bancaire d'une demande.
 * Séparation claire : Demande = données métier client / TraitementDemande = données de traitement banque.
 *
 * Relations :
 *   - Demande  1 → 0..1 TraitementDemande  (OneToOne, UNIQUE sur id_demande)
 *   - Employe  1 → 0..* TraitementDemande  (ManyToOne)
 */
@Entity
@Table(name = "traitement_demande")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class TraitementDemande {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_traitement")
    private Long idTraitement;

    /** Demande associée — UNIQUE : une demande a au plus un traitement */
    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_demande", nullable = false, unique = true)
    @JsonIgnore
    private Demande demande;

    /** Employé responsable du traitement */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_employe", nullable = false)
    @JsonIgnore
    private Employe employe;

    /** Décision bancaire finale : ACCEPTEE ou REFUSEE */
    @Enumerated(EnumType.STRING)
    @Column(name = "decision_banque", length = 20)
    private StatutDemande decisionBanque;

    /** Date de la décision bancaire */
    @Column(name = "decision_banque_date")
    private LocalDateTime decisionBanqueDate;

    /**
     * Décision du client sur la simulation finale.
     * true  = client confirme
     * false = client annule
     * null  = en attente (aucune décision prise)
     */
    @Column(name = "client_decision")
    private Boolean clientDecision;

    /** Date de la décision client */
    @Column(name = "client_decision_date")
    private LocalDateTime clientDecisionDate;

    /** Commentaire interne de l'employé (motif refus, notes, etc.) */
    @Column(name = "commentaire_interne", columnDefinition = "TEXT")
    private String commentaireInterne;

    /** Chemin du fichier de simulation finale uploadé par l'employé */
    @Column(name = "final_simulation_path", length = 500)
    private String finalSimulationPath;

    /** Indique si la simulation finale a été uploadée */
    @Column(name = "final_simulation_uploaded")
    @Builder.Default
    private Boolean finalSimulationUploaded = false;

    /** Date de début du traitement (prise en charge par l'employé) */
    @Column(name = "date_traitement")
    private LocalDateTime dateTraitement;

    @PrePersist
    protected void onCreate() {
        if (dateTraitement == null) {
            dateTraitement = LocalDateTime.now();
        }
        if (finalSimulationUploaded == null) {
            finalSimulationUploaded = false;
        }
    }
}
