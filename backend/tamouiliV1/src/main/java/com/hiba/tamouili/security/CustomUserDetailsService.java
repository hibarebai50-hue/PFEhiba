package com.hiba.tamouili.security;

import com.hiba.tamouili.entity.Client;
import com.hiba.tamouili.entity.Employe;
import com.hiba.tamouili.repository.ClientRepository;
import com.hiba.tamouili.repository.EmployeRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Service de chargement des détails utilisateur pour Spring Security
 * Supporte à la fois les Clients et les Employés
 */
@Service
@RequiredArgsConstructor
public class CustomUserDetailsService implements UserDetailsService {

    private final ClientRepository clientRepository;
    private final EmployeRepository employeRepository;

    @Override
    @Transactional(readOnly = true)
    public UserDetails loadUserByUsername(String email) throws UsernameNotFoundException {
        // Normalize email: trim and lowercase
        String normalizedEmail = email.trim().toLowerCase();
        
        // First, try to find as Employee (check by email domain)
        if (normalizedEmail.endsWith("@banquezitouna.com")) {
            return loadEmployeByEmail(normalizedEmail);
        }
        
        // Otherwise, try to find as Client
        return loadClientByEmail(normalizedEmail);
    }

    /**
     * Load client by email
     */
    private UserDetails loadClientByEmail(String email) {
        Client client = clientRepository.findByEmail(email)
                .orElseThrow(() -> new UsernameNotFoundException(
                        "Client not found with email: " + email));

        String role = "ROLE_CLIENT";

        return UserPrincipal.create(
                client.getIdClient(),
                client.getEmail(),
                client.getMotDePasse(),
                role,
                true // enabled
        );
    }

    /**
     * Load employee by email
     */
    private UserDetails loadEmployeByEmail(String email) {
        Employe employe = employeRepository.findByEmail(email)
                .orElseThrow(() -> new UsernameNotFoundException(
                        "Employee not found with email: " + email));

        // Determine role based on employee role field
        String role = employe.getRole() != null ? (employe.getRole().startsWith("ROLE_") ? employe.getRole() : "ROLE_" + employe.getRole()) : "ROLE_EMPLOYEE";

        return UserPrincipal.create(
                employe.getId(),
                employe.getEmail(),
                employe.getPassword(),
                role,
                employe.getActive() != null ? employe.getActive() : true
        );
    }

    /**
     * Charger les détails utilisateur par ID (utilisé dans JWT)
     * Supporte à la fois Clients et Employés
     */
    @Transactional(readOnly = true)
    public UserDetails loadUserById(Long id, boolean isEmployee) {
        if (isEmployee) {
            return loadEmployeById(id);
        }
        return loadClientById(id);
    }

    /**
     * Load client by ID
     */
    private UserDetails loadClientById(Long id) {
        Client client = clientRepository.findById(id)
                .orElseThrow(() -> new UsernameNotFoundException("Client not found with id: " + id));

        return UserPrincipal.create(
                client.getIdClient(),
                client.getEmail(),
                client.getMotDePasse(),
                "ROLE_CLIENT",
                true
        );
    }

    /**
     * Load employee by ID
     */
    private UserDetails loadEmployeById(Long id) {
        Employe employe = employeRepository.findById(id)
                .orElseThrow(() -> new UsernameNotFoundException("Employee not found with id: " + id));

        String role = employe.getRole() != null ? (employe.getRole().startsWith("ROLE_") ? employe.getRole() : "ROLE_" + employe.getRole()) : "ROLE_EMPLOYEE";

        return UserPrincipal.create(
                employe.getId(),
                employe.getEmail(),
                employe.getPassword(),
                role,
                employe.getActive() != null ? employe.getActive() : true
        );
    }
}