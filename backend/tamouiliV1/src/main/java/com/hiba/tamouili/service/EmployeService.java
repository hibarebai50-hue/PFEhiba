package com.hiba.tamouili.service;

import com.hiba.tamouili.dto.EmployeLoginRequestDTO;
import com.hiba.tamouili.dto.EmployeRegisterDTO;
import com.hiba.tamouili.entity.Employe;
import com.hiba.tamouili.repository.EmployeRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional
public class EmployeService {

    private final EmployeRepository employeRepository;
    private final PasswordEncoder passwordEncoder;

    /**
     * Authenticate employee and return the employe if credentials are valid
     */
    @Transactional(readOnly = true)
    public Employe authenticateEmploye(EmployeLoginRequestDTO request) {
        // Verify email domain
        if (!request.getEmail().contains("@banquezitouna.tn")) {
            throw new RuntimeException("Access restricted to bank employees.");
        }

        // Find employee by email
        Employe employe = employeRepository.findByEmail(request.getEmail())
                .orElseThrow(() -> new RuntimeException("Employee not found"));

        // Verify password
        if (!passwordEncoder.matches(request.getPassword(), employe.getPassword())) {
            throw new RuntimeException("Invalid credentials");
        }

        return employe;
    }

    /**
     * Create a new employee (registration)
     */
    public Employe registerEmploye(EmployeRegisterDTO dto) {
        // Validate email domain
        if (!dto.getEmail().contains("@banquezitouna.tn")) {
            throw new IllegalArgumentException("Employee email must contain @banquezitouna.tn");
        }

        // Check if email already exists
        if (employeRepository.existsByEmail(dto.getEmail())) {
            throw new IllegalArgumentException("Email already exists");
        }

        // Validate password strength (minimum 6 characters)
        if (dto.getPassword() == null || dto.getPassword().length() < 6) {
            throw new IllegalArgumentException("Password must be at least 6 characters long");
        }

        Employe employe = Employe.builder()
                .nom(dto.getNom())
                .prenom(dto.getPrenom())
                .email(dto.getEmail())
                .password(passwordEncoder.encode(dto.getPassword()))
                .build();

        return employeRepository.save(employe);
    }
}
