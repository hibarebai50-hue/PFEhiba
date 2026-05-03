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
@Table(name = "financement")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Financement {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_financement")
    private Long idFinancement;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_demande", nullable = false, unique = true)
    @JsonIgnore
    private Demande demande;

    @Column(name = "montant", precision = 15, scale = 2, nullable = false)
    private BigDecimal montant;

    @Column(name = "duree", nullable = false)
    private Integer duree; // in months

    @Column(name = "taux", precision = 5, scale = 2, nullable = false)
    private BigDecimal taux; // annual interest rate

    @Column(name = "date_debut", nullable = false)
    private LocalDateTime dateDebut;

    @Column(name = "date_fin", nullable = false)
    private LocalDateTime dateFin;

    @Column(name = "created_at", nullable = false)
    @Builder.Default
    private LocalDateTime createdAt = LocalDateTime.now();

    @OneToMany(mappedBy = "financement", fetch = FetchType.LAZY, cascade = CascadeType.ALL, orphanRemoval = true)
    @Builder.Default
    @JsonIgnore
    private List<Echeancier> echeanciers = new ArrayList<>();

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
    }

    /**
     * Calculate monthly payment using the formula:
     * M = P * [r(1+r)^n] / [(1+r)^n - 1]
     * where P = principal, r = monthly rate, n = number of payments
     */
    public BigDecimal calculerMensualite() {
        if (montant == null || taux == null || duree == null || duree == 0) {
            return BigDecimal.ZERO;
        }

        double principal = montant.doubleValue();
        double monthlyRate = taux.doubleValue() / 100 / 12;
        int numberOfPayments = duree;

        if (monthlyRate == 0) {
            return BigDecimal.valueOf(principal / numberOfPayments);
        }

        double monthlyPayment = principal * 
            (monthlyRate * Math.pow(1 + monthlyRate, numberOfPayments)) / 
            (Math.pow(1 + monthlyRate, numberOfPayments) - 1);

        return BigDecimal.valueOf(monthlyPayment).setScale(2, BigDecimal.ROUND_HALF_UP);
    }
}
