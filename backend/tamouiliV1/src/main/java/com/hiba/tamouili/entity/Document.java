package com.hiba.tamouili.entity;

import jakarta.persistence.*;
import lombok.*;
import com.fasterxml.jackson.annotation.JsonIgnore;

import java.time.LocalDateTime;

@Entity
@Table(name = "document")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Document {
    
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_document")
    private Long idDocument;
    
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_demande", nullable = false)
    @JsonIgnore
    private Demande demande;
    
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_client", nullable = false)
    @JsonIgnore
    private Client client;
    
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_type_doc", nullable = false)
    @JsonIgnore
    private TypeDocument typeDocument;
    
    @Column(name = "chemin_fichier", nullable = false, length = 500)
    private String cheminFichier;
    
    @Enumerated(EnumType.STRING)
    @Column(name = "statut", nullable = false)
    private StatutDocument statut;
    
    @Column(name = "date_upload", nullable = false)
    private LocalDateTime dateUpload;
    
    @Column(name = "commentaire", columnDefinition = "TEXT")
    private String commentaire;
    
    // Lifecycle callbacks
    @PrePersist
    protected void onCreate() {
        dateUpload = LocalDateTime.now();
        if (statut == null) {
            statut = StatutDocument.EN_VERIFICATION;  // NEW DEFAULT STATUS
        }
    }
}