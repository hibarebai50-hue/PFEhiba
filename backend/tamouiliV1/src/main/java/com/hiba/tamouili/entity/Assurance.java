package com.hiba.tamouili.entity;

import jakarta.persistence.*;
import lombok.*;
import com.fasterxml.jackson.annotation.JsonIgnore;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "assurance")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Assurance {
    
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_assurance")
    private Long idAssurance;
    
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_demande", nullable = false)
    @JsonIgnore
    private Demande demande;
    
    @Column(name = "type_assurance", nullable = false, length = 100)
    private String typeAssurance;
    
    @Column(name = "montant_prime", precision = 15, scale = 2, nullable = false)
    private BigDecimal montantPrime;
    
    @Column(name = "finance_par_banque", nullable = false)
    private Boolean financeParBanque;
    
    @Column(name = "date_souscription", nullable = false)
    private LocalDateTime dateSouscription;
    
    @Enumerated(EnumType.STRING)
    @Column(name = "statut_paiement")
    private EtatPaiement statutPaiement;
    
    // Lifecycle callbacks
    @PrePersist
    protected void onCreate() {
        dateSouscription = LocalDateTime.now();
    }
}