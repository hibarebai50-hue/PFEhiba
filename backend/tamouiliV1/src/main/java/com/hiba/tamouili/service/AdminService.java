package com.hiba.tamouili.service;

import com.hiba.tamouili.dto.AdminEmployeCreateDTO;
import com.hiba.tamouili.dto.AdminEmployeUpdateDTO;
import com.hiba.tamouili.entity.Employe;
import com.hiba.tamouili.repository.EmployeRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.Period;
import java.util.List;
import java.util.regex.Pattern;

@Service
@RequiredArgsConstructor
@Transactional
public class AdminService {

    private final EmployeRepository employeRepository;
    private final PasswordEncoder passwordEncoder;

    /**
     * Create a new employee with full validation
     */
    public Employe createEmploye(AdminEmployeCreateDTO dto) {
        // Validate email
        validateEmail(dto.getEmail());
        
        // Check if email already exists
        if (employeRepository.existsByEmail(dto.getEmail())) {
            throw new IllegalArgumentException("Email already exists: " + dto.getEmail());
        }
        
        // Validate password
        validatePassword(dto.getPassword());
        
        // Validate age if date of birth provided
        if (dto.getDateNaissance() != null) {
            validateAge(dto.getDateNaissance());
        }
        
        // Validate phone numbers if provided
        if (dto.getTelMobile() != null) {
            validatePhone(dto.getTelMobile(), true);
        }
        if (dto.getTelFixe() != null) {
            validatePhone(dto.getTelFixe(), false);
        }
        
        // Validate role
        if (dto.getRole() != null && !dto.getRole().equals("ROLE_EMPLOYEE") && !dto.getRole().equals("ROLE_ADMIN")) {
            throw new IllegalArgumentException("Invalid role. Must be ROLE_EMPLOYEE or ROLE_ADMIN");
        }
        
        // Create employee
        Employe employe = Employe.builder()
                .nom(dto.getNom())
                .prenom(dto.getPrenom())
                .email(dto.getEmail())
                .password(passwordEncoder.encode(dto.getPassword()))
                .role(dto.getRole() != null ? dto.getRole() : "ROLE_EMPLOYEE")
                .adresse(dto.getAdresse())
                .telephoneMobile(dto.getTelMobile())
                .telephoneFixe(dto.getTelFixe())
                .dateNaissance(dto.getDateNaissance())
                .active(true)
                .build();
        
        return employeRepository.save(employe);
    }

    /**
     * Get all employees
     */
    @Transactional(readOnly = true)
    public List<Employe> getAllEmployees() {
        return employeRepository.findAll();
    }

    /**
     * Search employees by email or date range
     */
    @Transactional(readOnly = true)
    public List<Employe> searchEmployees(String email, LocalDate dateStart, LocalDate dateEnd) {
        if (email != null && !email.trim().isEmpty()) {
            return employeRepository.findByEmailContainingIgnoreCase(email);
        } else if (dateStart != null && dateEnd != null) {
            return employeRepository.findByCreatedAtBetween(dateStart, dateEnd);
        } else {
            return employeRepository.findAll();
        }
    }

    /**
     * Update employee
     */
    public Employe updateEmploye(Long id, AdminEmployeUpdateDTO dto) {
        Employe employe = employeRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Employee not found with id: " + id));
        
        // Validate phone numbers if provided
        if (dto.getTelMobile() != null) {
            validatePhone(dto.getTelMobile(), true);
        }
        if (dto.getTelFixe() != null) {
            validatePhone(dto.getTelFixe(), false);
        }
        
        // Validate role if provided
        if (dto.getRole() != null && !dto.getRole().equals("ROLE_EMPLOYEE") && !dto.getRole().equals("ROLE_ADMIN")) {
            throw new IllegalArgumentException("Invalid role. Must be ROLE_EMPLOYEE or ROLE_ADMIN");
        }
        
        // Update ONLY allowed fields — nom, prenom, dateNaissance are immutable
        if (dto.getAdresse() != null) employe.setAdresse(dto.getAdresse());
        if (dto.getTelMobile() != null) employe.setTelephoneMobile(dto.getTelMobile());
        if (dto.getTelFixe() != null) employe.setTelephoneFixe(dto.getTelFixe());
        if (dto.getRole() != null) employe.setRole(dto.getRole());
        
        return employeRepository.save(employe);
    }

    /**
     * Delete employee (hard delete from database)
     */
    public void deleteEmploye(Long id) {
        if (!employeRepository.existsById(id)) {
            throw new IllegalArgumentException("Employee not found with id: " + id);
        }
        employeRepository.deleteById(id);
    }

    // ========== Validation Methods ==========

    private void validateEmail(String email) {
        if (email == null || email.trim().isEmpty()) {
            throw new IllegalArgumentException("Email is required");
        }
        if (!email.endsWith("@banquezitouna.com")) {
            throw new IllegalArgumentException("Email must contain @banquezitouna.com");
        }
    }

    private void validatePassword(String password) {
        if (password == null || password.length() < 8) {
            throw new IllegalArgumentException("Password must be at least 8 characters long");
        }
        if (!Pattern.compile(".*\\d.*").matcher(password).find()) {
            throw new IllegalArgumentException("Password must contain at least one digit");
        }
    }

    private void validateAge(LocalDate dateNaissance) {
        if (dateNaissance == null) {
            throw new IllegalArgumentException("Date of birth is required");
        }
        int age = Period.between(dateNaissance, LocalDate.now()).getYears();
        if (age < 20) {
            throw new IllegalArgumentException("Employee must be at least 20 years old");
        }
    }

    private void validatePhone(String phone, boolean isMobile) {
        if (isMobile) {
            // Mobile: +216XXXXXXXX (8 digits)
            if (!Pattern.compile("^\\+216\\d{8}$").matcher(phone).matches()) {
                throw new IllegalArgumentException("Mobile phone must be in format +216XXXXXXXX (8 digits)");
            }
        } else {
            // Fixed: 8 digits only
            if (!Pattern.compile("^\\d{8}$").matcher(phone).matches()) {
                throw new IllegalArgumentException("Fixed phone must be 8 digits");
            }
        }
    }
}
