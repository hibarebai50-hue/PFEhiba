package com.hiba.tamouili.repository;

import com.hiba.tamouili.entity.Client;
import com.hiba.tamouili.entity.StatutClient;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ClientRepository extends JpaRepository<Client, Long> {
    
    Optional<Client> findByEmail(String email);
    
    List<Client> findByStatutClient(StatutClient statutClient);
    
    boolean existsByEmail(String email);
    
    List<Client> findByNomContainingIgnoreCaseOrPrenomContainingIgnoreCase(String nom, String prenom);
}