package com.hiba.tamouili.controller;

import com.hiba.tamouili.dto.EmployeStatsDTO;
import com.hiba.tamouili.dto.MensuelleStatsDTO;
import com.hiba.tamouili.entity.Demande;
import com.hiba.tamouili.entity.StatutDemande;
import com.hiba.tamouili.repository.DemandeRepository;
import com.hiba.tamouili.repository.FinancementRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/employe/stats")
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
public class EmployeStatsController {

    private final DemandeRepository demandeRepository;
    private final FinancementRepository financementRepository;

    /**
     * GET /api/employe/stats/summary - Get overall statistics
     * Correctly maps all database statuses to UI categories:
     * - ACCEPTEE → Acceptées
     * - REFUSEE → Refusées
     * - EN_ATTENTE_DOCUMENTS → En attente
     * - BROUILLON → Brouillon
     * - EN_ANALYSE → En analyse
     */
    @GetMapping("/summary")
    public ResponseEntity<EmployeStatsDTO> getSummary() {
        // Count all demandes
        long totalDemandes = demandeRepository.count();
        
        // Count by status - correct mapping
        long acceptees = demandeRepository.countByStatut(StatutDemande.ACCEPTEE);
        long refusees = demandeRepository.countByStatut(StatutDemande.REFUSEE);
        long enAttente = demandeRepository.countByStatut(StatutDemande.EN_ATTENTE_DOCUMENTS);
        long enAnalyse = demandeRepository.countByStatut(StatutDemande.EN_ANALYSE);
        long brouillon = demandeRepository.countByStatut(StatutDemande.BROUILLON);
        
        // Calculate total financed amount from ACCEPTED demandes only
        // Use demande.montantFinance field (not Financement table)
        BigDecimal montantTotal = demandeRepository.sumMontantFinanceByStatut(StatutDemande.ACCEPTEE);
        
        if (montantTotal == null) {
            montantTotal = BigDecimal.ZERO;
        }
        
        // Calculate acceptance rate based on total demandes
        double tauxAcceptation = totalDemandes > 0 ? 
            (double) acceptees / totalDemandes * 100 : 0;
        
        // Calculate average processing time (for ACCEPTEE and REFUSEE)
        List<Demande> demandesTraitees = new ArrayList<>();
        demandesTraitees.addAll(demandeRepository.findByStatut(StatutDemande.ACCEPTEE));
        demandesTraitees.addAll(demandeRepository.findByStatut(StatutDemande.REFUSEE));
        
        double delaiMoyen = demandesTraitees.stream()
            .filter(d -> d.getDateTraitement() != null && d.getDateCreation() != null)
            .mapToLong(d -> java.time.Duration.between(d.getDateCreation(), d.getDateTraitement()).toDays())
            .average()
            .orElse(0);
        
        EmployeStatsDTO stats = EmployeStatsDTO.builder()
            .totalDemandes(totalDemandes)
            .acceptees(acceptees)
            .refusees(refusees)
            .enAttente(enAttente)
            .enAnalyse(enAnalyse)
            .montantTotalFinance(montantTotal)
            .tauxAcceptation(Math.round(tauxAcceptation * 100.0) / 100.0)
            .delaiMoyenTraitement(Math.round(delaiMoyen * 100.0) / 100.0)
            .build();
        
        return ResponseEntity.ok(stats);
    }

    /**
     * GET /api/employe/stats/monthly - Get monthly statistics (last 12 months)
     */
    @GetMapping("/monthly")
    public ResponseEntity<List<MensuelleStatsDTO>> getMonthlyStats() {
        List<MensuelleStatsDTO> monthlyStats = new ArrayList<>();
        LocalDateTime now = LocalDateTime.now();
        
        for (int i = 11; i >= 0; i--) {
            LocalDateTime monthStart = now.minusMonths(i).withDayOfMonth(1).withHour(0).withMinute(0).withSecond(0);
            LocalDateTime monthEnd = monthStart.plusMonths(1).minusSeconds(1);
            
            String mois = monthStart.format(DateTimeFormatter.ofPattern("yyyy-MM"));
            
            long nombreDemandes = demandeRepository.countByDateCreationBetween(monthStart, monthEnd);
            
            long acceptees = demandeRepository.countByStatutAndDateCreationBetween(
                StatutDemande.ACCEPTEE, monthStart, monthEnd);
            
            BigDecimal montantFinance = financementRepository.sumMontantByDateDebutBetween(monthStart, monthEnd);
            if (montantFinance == null) {
                montantFinance = BigDecimal.ZERO;
            }
            
            double tauxAcceptation = nombreDemandes > 0 ? 
                (double) acceptees / nombreDemandes * 100 : 0;
            
            monthlyStats.add(MensuelleStatsDTO.builder()
                .mois(mois)
                .nombreDemandes(nombreDemandes)
                .montantFinance(montantFinance)
                .tauxAcceptation(Math.round(tauxAcceptation * 100.0) / 100.0)
                .build());
        }
        
        return ResponseEntity.ok(monthlyStats);
    }

    /**
     * GET /api/employe/stats/by-status - Get count by status
     */
    @GetMapping("/by-status")
    public ResponseEntity<Map<String, Long>> getByStatus() {
        Map<String, Long> stats = new HashMap<>();
        stats.put("BROUILLON", demandeRepository.countByStatut(StatutDemande.BROUILLON));
        stats.put("EN_ATTENTE_DOCUMENTS", demandeRepository.countByStatut(StatutDemande.EN_ATTENTE_DOCUMENTS));
        stats.put("EN_ANALYSE", demandeRepository.countByStatut(StatutDemande.EN_ANALYSE));
        stats.put("ACCEPTEE", demandeRepository.countByStatut(StatutDemande.ACCEPTEE));
        stats.put("REFUSEE", demandeRepository.countByStatut(StatutDemande.REFUSEE));
        
        return ResponseEntity.ok(stats);
    }

    /**
     * GET /api/employe/stats/acceptance-rate - Get acceptance rate
     */
    @GetMapping("/acceptance-rate")
    public ResponseEntity<Map<String, Object>> getAcceptanceRate() {
        long total = demandeRepository.count();
        long acceptees = demandeRepository.countByStatut(StatutDemande.ACCEPTEE);
        long refusees = demandeRepository.countByStatut(StatutDemande.REFUSEE);
        
        double taux = total > 0 ? (double) acceptees / total * 100 : 0;
        
        Map<String, Object> response = new HashMap<>();
        response.put("total", total);
        response.put("acceptees", acceptees);
        response.put("refusees", refusees);
        response.put("taux", Math.round(taux * 100.0) / 100.0);
        
        return ResponseEntity.ok(response);
    }

    /**
     * GET /api/employe/stats/average-processing-time - Get average processing time
     */
    @GetMapping("/average-processing-time")
    public ResponseEntity<Map<String, Object>> getAverageProcessingTime() {
        List<Demande> demandesTraitees = new ArrayList<>();
        demandesTraitees.addAll(demandeRepository.findByStatut(StatutDemande.ACCEPTEE));
        demandesTraitees.addAll(demandeRepository.findByStatut(StatutDemande.REFUSEE));
        
        double delaiMoyen = demandesTraitees.stream()
            .filter(d -> d.getDateTraitement() != null && d.getDateCreation() != null)
            .mapToLong(d -> java.time.Duration.between(d.getDateCreation(), d.getDateTraitement()).toDays())
            .average()
            .orElse(0);
        
        Map<String, Object> response = new HashMap<>();
        response.put("delaiMoyen", Math.round(delaiMoyen * 100.0) / 100.0);
        response.put("unite", "jours");
        response.put("nombreDemandes", demandesTraitees.size());
        
        return ResponseEntity.ok(response);
    }
}
