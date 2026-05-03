package com.hiba.tamouili.controller;

import com.hiba.tamouili.dto.AdminEmployeCreateDTO;
import com.hiba.tamouili.dto.AdminEmployeResponseDTO;
import com.hiba.tamouili.dto.AdminEmployeUpdateDTO;
import com.hiba.tamouili.entity.Employe;
import com.hiba.tamouili.service.AdminService;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/admin/employees")
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
@PreAuthorize("hasRole('ADMIN')")
public class AdminEmployeController {

    private final AdminService adminService;

    /**
     * GET /api/admin/employees
     * Get all employees
     */
    @GetMapping
    public ResponseEntity<List<AdminEmployeResponseDTO>> getAllEmployees() {
        List<Employe> employees = adminService.getAllEmployees();
        
        List<AdminEmployeResponseDTO> response = employees.stream()
                .map(this::convertToResponseDTO)
                .collect(Collectors.toList());
        
        return ResponseEntity.ok(response);
    }

    /**
     * GET /api/admin/employees/search
     * Search employees by email or date range
     */
    @GetMapping("/search")
    public ResponseEntity<List<AdminEmployeResponseDTO>> searchEmployees(
            @RequestParam(required = false) String email,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dateStart,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dateEnd) {
        
        List<Employe> employees = adminService.searchEmployees(email, dateStart, dateEnd);
        
        List<AdminEmployeResponseDTO> response = employees.stream()
                .map(this::convertToResponseDTO)
                .collect(Collectors.toList());
        
        return ResponseEntity.ok(response);
    }

    /**
     * POST /api/admin/employees
     * Create a new employee
     */
    @PostMapping
    public ResponseEntity<?> createEmployee(@RequestBody AdminEmployeCreateDTO dto) {
        try {
            Employe employe = adminService.createEmploye(dto);
            
            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("message", "Employee created successfully");
            response.put("employee", convertToResponseDTO(employe));
            
            return ResponseEntity.ok(response);
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(Map.of(
                    "success", false,
                    "message", e.getMessage()
            ));
        } catch (Exception e) {
            return ResponseEntity.internalServerError().body(Map.of(
                    "success", false,
                    "message", "Failed to create employee: " + e.getMessage()
            ));
        }
    }

    /**
     * PUT /api/admin/employees/{id}
     * Update an employee
     */
    @PutMapping("/{id}")
    public ResponseEntity<?> updateEmployee(@PathVariable Long id, @RequestBody AdminEmployeUpdateDTO dto) {
        try {
            Employe employe = adminService.updateEmploye(id, dto);
            
            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("message", "Employee updated successfully");
            response.put("employee", convertToResponseDTO(employe));
            
            return ResponseEntity.ok(response);
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(Map.of(
                    "success", false,
                    "message", e.getMessage()
            ));
        } catch (Exception e) {
            return ResponseEntity.internalServerError().body(Map.of(
                    "success", false,
                    "message", "Failed to update employee: " + e.getMessage()
            ));
        }
    }

    /**
     * DELETE /api/admin/employees/{id}
     * Delete an employee (soft delete)
     */
    @DeleteMapping("/{id}")
    public ResponseEntity<?> deleteEmployee(@PathVariable Long id) {
        try {
            adminService.deleteEmploye(id);
            
            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("message", "Employee deleted successfully");
            
            return ResponseEntity.ok(response);
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(Map.of(
                    "success", false,
                    "message", e.getMessage()
            ));
        } catch (Exception e) {
            return ResponseEntity.internalServerError().body(Map.of(
                    "success", false,
                    "message", "Failed to delete employee: " + e.getMessage()
            ));
        }
    }

    /**
     * Helper method to convert Employe entity to AdminEmployeResponseDTO
     */
    private AdminEmployeResponseDTO convertToResponseDTO(Employe employe) {
        return AdminEmployeResponseDTO.builder()
                .id(employe.getId())
                .nom(employe.getNom())
                .prenom(employe.getPrenom())
                .email(employe.getEmail())
                .role(employe.getRole())
                .dateNaissance(employe.getDateNaissance())
                .adresse(employe.getAdresse())
                .telMobile(employe.getTelephoneMobile())
                .telFixe(employe.getTelephoneFixe())
                .createdAt(employe.getCreatedAt())
                .active(employe.getActive())
                .build();
    }
}
