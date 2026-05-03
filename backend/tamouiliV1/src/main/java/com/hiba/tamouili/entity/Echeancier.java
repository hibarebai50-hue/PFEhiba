package com.hiba.tamouili.entity;

import jakarta.persistence.*;
import lombok.*;
import com.fasterxml.jackson.annotation.JsonIgnore;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "echeancier")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Echeancier {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_echeance")
    private Long idEcheance;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_demande", nullable = false)
    @JsonIgnore
    private Demande demande;
    
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_financement")
    @JsonIgnore
    private Financement financement;

    @Column(name = "date_echeance", nullable = false)
    private LocalDate dateEcheance;

    @Column(name = "montant_echeance", precision = 15, scale = 2, nullable = false)
    private BigDecimal montantEcheance;

    @Enumerated(EnumType.STRING)
    @Column(name = "etat_paiement", nullable = false)
    private EtatPaiement etatPaiement;

    @Column(name = "date_paiement")
    private LocalDateTime datePaiement;

    @OneToMany(mappedBy = "echeancier", fetch = FetchType.LAZY, cascade = CascadeType.ALL)
    @Builder.Default
    @JsonIgnore
    private List<Paiement> paiements = new ArrayList<>();
}
