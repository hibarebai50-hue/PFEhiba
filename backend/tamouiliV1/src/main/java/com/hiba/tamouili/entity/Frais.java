package com.hiba.tamouili.entity;

import jakarta.persistence.*;
import lombok.*;
import com.fasterxml.jackson.annotation.JsonIgnore;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "frais")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Frais {
    
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_frais")
    private Long idFrais;
    
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_demande", nullable = false)
    @JsonIgnore
    private Demande demande;
    
    @Enumerated(EnumType.STRING)
    @Column(name = "type_frais", nullable = false)
    private TypeFrais typeFrais;
    
    @Column(name = "montant", precision = 15, scale = 2, nullable = false)
    private BigDecimal montant;
    
    @Column(name = "date_application", nullable = false)
    private LocalDateTime dateApplication;
    
    @Enumerated(EnumType.STRING)
    @Column(name = "statut_paiement")
    private EtatPaiement statutPaiement;
    
    // Lifecycle callbacks
    @PrePersist
    protected void onCreate() {
        dateApplication = LocalDateTime.now();
    }
}