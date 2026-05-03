package com.hiba.tamouili.repository;

import com.hiba.tamouili.entity.Employe;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Repository
public interface EmployeRepository extends JpaRepository<Employe, Long> {
    Optional<Employe> findByEmail(String email);

    boolean existsByEmail(String email);
    
    // Admin-specific query methods
    List<Employe> findByRole(String role);
    
    List<Employe> findByEmailContainingIgnoreCase(String email);
    
    List<Employe> findByCreatedAtBetween(LocalDate start, LocalDate end);
    
    boolean existsByEmailAndIdNot(String email, Long id);
    
    List<Employe> findByRoleIn(List<String> roles);
}
