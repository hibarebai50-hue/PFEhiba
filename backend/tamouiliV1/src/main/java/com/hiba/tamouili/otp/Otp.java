package com.hiba.tamouili.otp;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "otp")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Otp {
    
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_otp")
    private Long idOtp;
    
    @Column(name = "email", nullable = false, length = 150)
    private String email;
    
    @Column(name = "code", nullable = false, length = 6)
    private String code;
    
    @Column(name = "date_generation", nullable = false)
    private LocalDateTime dateGeneration;
    
    @Column(name = "date_expiration", nullable = false)
    private LocalDateTime dateExpiration;
    
    @Column(name = "utilise", nullable = false)
    private Boolean utilise;
    
    @PrePersist
    protected void onCreate() {
        if (utilise == null) {
            utilise = false;
        }
    }
}
