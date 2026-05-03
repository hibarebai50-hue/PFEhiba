package com.hiba.tamouili.otp;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface OtpRepository extends JpaRepository<Otp, Long> {
    
    @Query("SELECT o FROM Otp o WHERE o.email = :email AND o.code = :code")
    Optional<Otp> findByEmailAndCode(@Param("email") String email, @Param("code") String code);
    
    List<Otp> findByEmailAndDateGenerationAfter(String email, LocalDateTime dateDebut);
    
    void deleteByEmail(String email);
}
