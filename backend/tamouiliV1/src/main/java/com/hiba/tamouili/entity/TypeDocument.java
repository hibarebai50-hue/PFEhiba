package com.hiba.tamouili.entity;

import jakarta.persistence.*;
import lombok.*;
import com.fasterxml.jackson.annotation.JsonIgnore;

import java.util.List;

@Entity
@Table(name = "type_document")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class TypeDocument {
    
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_type_doc")
    private Long idTypeDoc;
    
    @Enumerated(EnumType.STRING)
    @Column(name = "categorie", nullable = false)
    private CategorieDocument categorie;
    
    @Column(name = "nom_document", nullable = false, length = 150)
    private String nomDocument;
    
    @Column(name = "code_document", nullable = false, unique = true, length = 50)
    private String codeDocument;
    
    @Column(name = "validite_mois")
    private Integer validiteMois;
    
    @Column(name = "obligatoire", nullable = false)
    private Boolean obligatoire;
    
    @Column(name = "remarque", columnDefinition = "TEXT")
    private String remarque;
    
    // Relationships
    @OneToMany(mappedBy = "typeDocument", fetch = FetchType.LAZY, cascade = CascadeType.ALL)
    @Builder.Default
    @JsonIgnore
    private List<Document> documents = new java.util.ArrayList<>();
}