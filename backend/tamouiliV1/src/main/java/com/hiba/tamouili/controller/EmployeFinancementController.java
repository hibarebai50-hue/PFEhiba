package com.hiba.tamouili.controller;

import com.hiba.tamouili.dto.FinancementDTO;
import com.hiba.tamouili.entity.Echeancier;
import com.hiba.tamouili.entity.EtatPaiement;
import com.hiba.tamouili.entity.Financement;
import com.hiba.tamouili.entity.Paiement;
import com.hiba.tamouili.repository.EcheancierRepository;
import com.hiba.tamouili.repository.PaiementRepository;
import com.hiba.tamouili.security.UserPrincipal;
import com.hiba.tamouili.service.FinancementService;
import com.hiba.tamouili.service.PaiementService;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/employe/financements")
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
public class EmployeFinancementController {

    private final FinancementService financementService;
    private final PaiementService paiementService;
    private final EcheancierRepository echeancierRepository;
    private final PaiementRepository paiementRepository;

    /**
     * POST /api/employe/financements/{demandeId} - Create financement
     */
    @PostMapping("/{demandeId}")
    public ResponseEntity<Map<String, Object>> createFinancement(
            @PathVariable Long demandeId,
            @RequestBody Map<String, Object> request) {
        
        try {
            Integer duree = (Integer) request.get("duree");
            BigDecimal taux = new BigDecimal(request.get("taux").toString());
            
            Financement financement = financementService.creerFinancement(demandeId, duree, taux);
            
            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("message", "Financement cree avec succes");
            response.put("idFinancement", financement.getIdFinancement());
            response.put("mensualite", financement.calculerMensualite());
            
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            return ResponseEntity.badRequest()
                .body(Map.of("success", false, "message", e.getMessage()));
        }
    }

    /**
     * GET /api/employe/financements/{demandeId} - Get financement details
     */
    @GetMapping("/{demandeId}")
    public ResponseEntity<FinancementDTO> getFinancement(@PathVariable Long demandeId) {
        try {
            FinancementDTO financement = financementService.getFinancementWithEcheanciers(demandeId);
            return ResponseEntity.ok(financement);
        } catch (Exception e) {
            return ResponseEntity.notFound().build();
        }
    }

    /**
     * GET /api/employe/financements/{demandeId}/echeancier - Get echeancier list
     */
    @GetMapping("/{demandeId}/echeancier")
    public ResponseEntity<List<Map<String, Object>>> getEcheancier(@PathVariable Long demandeId) {
        List<Echeancier> echeanciers = echeancierRepository.findByDemande_IdDemande(demandeId);
        
        List<Map<String, Object>> response = echeanciers.stream()
            .map(e -> {
                Map<String, Object> map = new HashMap<>();
                map.put("idEcheance", e.getIdEcheance());
                map.put("dateEcheance", e.getDateEcheance());
                map.put("montantEcheance", e.getMontantEcheance());
                map.put("etatPaiement", e.getEtatPaiement());
                map.put("datePaiement", e.getDatePaiement());
                map.put("estPaye", e.getEtatPaiement() == EtatPaiement.PAYEE);
                return map;
            })
            .collect(Collectors.toList());
        
        return ResponseEntity.ok(response);
    }

    /**
     * POST /api/employe/financements/echeancier/{echeancierId}/paiement - Record payment (legacy)
     */
    @PostMapping("/echeancier/{echeancierId}/paiement")
    public ResponseEntity<Map<String, Object>> recordPaiement(
            @PathVariable Long echeancierId,
            @RequestBody Map<String, Object> request) {
        
        try {
            Echeancier echeancier = echeancierRepository.findById(echeancierId)
                .orElseThrow(() -> new RuntimeException("Echeance non trouvee"));
            
            BigDecimal montant = new BigDecimal(request.get("montant").toString());
            
            Paiement paiement = Paiement.builder()
                .echeancier(echeancier)
                .montantPaye(montant)
                .datePaiement(LocalDateTime.now())
                .statutPaiement(EtatPaiement.PAYEE)
                .build();
            
            paiementRepository.save(paiement);
            
            echeancier.setEtatPaiement(EtatPaiement.PAYEE);
            echeancier.setDatePaiement(LocalDateTime.now());
            echeancierRepository.save(echeancier);
            
            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("message", "Paiement enregistre avec succes");
            
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            return ResponseEntity.badRequest()
                .body(Map.of("success", false, "message", e.getMessage()));
        }
    }

    /**
     * PUT /api/employe/financements/{id}/echeanciers/{echeanceId}/confirmer
     */
    @PreAuthorize("hasAnyRole('EMPLOYEE', 'MANAGER', 'ADMIN')")
    @PutMapping("/{id}/echeanciers/{echeanceId}/confirmer")
    public ResponseEntity<Map<String, Object>> confirmerPaiement(
            @PathVariable Long id,
            @PathVariable Long echeanceId,
            @AuthenticationPrincipal UserPrincipal principal) {
        paiementService.confirmerPaiement(echeanceId, principal.getId());
        return ResponseEntity.ok(Map.of("success", true, "message", "Paiement confirmé"));
    }

    /**
     * POST /api/employe/financements/{id}/echeanciers/{echeanceId}/recu - Upload reçu
     */
    @PreAuthorize("hasAnyRole('EMPLOYEE', 'MANAGER', 'ADMIN')")
    @PostMapping("/{id}/echeanciers/{echeanceId}/recu")
    public ResponseEntity<Map<String, Object>> uploadRecu(
            @PathVariable Long id,
            @PathVariable Long echeanceId,
            @RequestParam("file") MultipartFile file) {
        String path = paiementService.uploadRecu(echeanceId, file);
        return ResponseEntity.ok(Map.of("success", true, "path", path));
    }

    /**
     * GET /api/employe/financements/{id}/echeanciers/{echeanceId}/recu - Download reçu
     */
    @PreAuthorize("hasAnyRole('EMPLOYEE', 'MANAGER', 'ADMIN')")
    @GetMapping("/{id}/echeanciers/{echeanceId}/recu")
    public ResponseEntity<Resource> downloadRecu(
            @PathVariable Long id,
            @PathVariable Long echeanceId) {
        Resource resource = paiementService.downloadRecu(echeanceId);
        return ResponseEntity.ok()
            .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + resource.getFilename() + "\"")
            .body(resource);
    }

    /**
     * POST /api/employe/financements/check-retards - Déclencher manuellement la vérification
     */
    @PreAuthorize("hasAnyRole('EMPLOYEE', 'MANAGER', 'ADMIN')")
    @PostMapping("/check-retards")
    public ResponseEntity<Map<String, Object>> checkRetards() {
        financementService.verifierEtMarquerRetards();
        return ResponseEntity.ok(Map.of("success", true, "message", "Vérification des retards effectuée"));
    }
}
