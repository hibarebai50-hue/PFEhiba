package com.hiba.tamouili.controller;

import com.hiba.tamouili.dto.EmployeStatsDTO;
import com.hiba.tamouili.dto.MensuelleStatsDTO;
import com.hiba.tamouili.entity.Demande;
import com.hiba.tamouili.entity.StatutDemande;
import com.hiba.tamouili.entity.TraitementDemande;
import com.hiba.tamouili.repository.DemandeRepository;
import com.hiba.tamouili.repository.FinancementRepository;
import com.hiba.tamouili.repository.TraitementDemandeRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.LocalDate;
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
    private final TraitementDemandeRepository traitementDemandeRepository;

    /**
     * GET /api/employe/stats/summary
     * Supports optional startDate / endDate query params (ISO date: yyyy-MM-dd)
     * If omitted → all-time stats
     */
    @GetMapping("/summary")
    public ResponseEntity<EmployeStatsDTO> getSummary(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate) {

        boolean filtered = startDate != null && endDate != null;
        LocalDateTime start = filtered ? startDate.atStartOfDay() : null;
        LocalDateTime end   = filtered ? endDate.atTime(23, 59, 59) : null;

        long totalDemandes, acceptees, refusees, enAttente, enAnalyse;
        BigDecimal montantTotal;

        if (filtered) {
            totalDemandes = demandeRepository.countByDateCreationBetween(start, end);
            acceptees     = demandeRepository.countByStatutAndDateCreationBetween(StatutDemande.ACCEPTEE, start, end);
            refusees      = demandeRepository.countByStatutAndDateCreationBetween(StatutDemande.REFUSEE, start, end);
            enAttente     = demandeRepository.countByStatutAndDateCreationBetween(StatutDemande.EN_ATTENTE_DOCUMENTS, start, end);
            enAnalyse     = demandeRepository.countByStatutAndDateCreationBetween(StatutDemande.EN_ANALYSE, start, end);
            montantTotal  = demandeRepository.sumMontantFinanceByStatutAndDateCreationBetween(StatutDemande.ACCEPTEE, start, end);
        } else {
            totalDemandes = demandeRepository.count();
            acceptees     = demandeRepository.countByStatut(StatutDemande.ACCEPTEE);
            refusees      = demandeRepository.countByStatut(StatutDemande.REFUSEE);
            enAttente     = demandeRepository.countByStatut(StatutDemande.EN_ATTENTE_DOCUMENTS);
            enAnalyse     = demandeRepository.countByStatut(StatutDemande.EN_ANALYSE);
            montantTotal  = demandeRepository.sumMontantFinanceByStatut(StatutDemande.ACCEPTEE);
        }

        if (montantTotal == null) montantTotal = BigDecimal.ZERO;

        double tauxAcceptation = totalDemandes > 0 ? (double) acceptees / totalDemandes * 100 : 0;

        List<TraitementDemande> traitements = traitementDemandeRepository.findAll();
        double delaiMoyen = traitements.stream()
            .filter(t -> t.getDateTraitement() != null && t.getDemande() != null
                    && t.getDemande().getDateCreation() != null)
            .mapToLong(t -> java.time.Duration.between(
                    t.getDemande().getDateCreation(), t.getDateTraitement()).toDays())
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
     * GET /api/employe/stats/monthly
     * Supports optional startDate / endDate to limit the range shown.
     * If omitted → last 12 months.
     */
    @GetMapping("/monthly")
    public ResponseEntity<List<MensuelleStatsDTO>> getMonthlyStats(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate) {

        List<MensuelleStatsDTO> monthlyStats = new ArrayList<>();
        LocalDateTime now = LocalDateTime.now();

        LocalDateTime rangeStart = startDate != null ? startDate.atStartOfDay() : now.minusMonths(11).withDayOfMonth(1).withHour(0).withMinute(0).withSecond(0);
        LocalDateTime rangeEnd   = endDate   != null ? endDate.atTime(23, 59, 59) : now;

        // Iterate month by month within the range
        LocalDateTime cursor = rangeStart.withDayOfMonth(1).withHour(0).withMinute(0).withSecond(0);
        while (!cursor.isAfter(rangeEnd)) {
            LocalDateTime monthStart = cursor;
            LocalDateTime monthEnd   = cursor.plusMonths(1).minusSeconds(1);
            if (monthEnd.isAfter(rangeEnd)) monthEnd = rangeEnd;

            String mois = monthStart.format(DateTimeFormatter.ofPattern("MMM yy", java.util.Locale.FRENCH));

            long nombreDemandes = demandeRepository.countByDateCreationBetween(monthStart, monthEnd);
            long acceptees      = demandeRepository.countByStatutAndDateCreationBetween(StatutDemande.ACCEPTEE, monthStart, monthEnd);

            BigDecimal montantFinance = financementRepository.sumMontantByDateDebutBetween(monthStart, monthEnd);
            if (montantFinance == null) montantFinance = BigDecimal.ZERO;

            double tauxAcceptation = nombreDemandes > 0 ? (double) acceptees / nombreDemandes * 100 : 0;

            monthlyStats.add(MensuelleStatsDTO.builder()
                .mois(mois)
                .nombreDemandes(nombreDemandes)
                .montantFinance(montantFinance)
                .tauxAcceptation(Math.round(tauxAcceptation * 100.0) / 100.0)
                .build());

            cursor = cursor.plusMonths(1);
        }

        return ResponseEntity.ok(monthlyStats);
    }

    /**
     * GET /api/employe/stats/by-status
     * Supports optional startDate / endDate
     */
    @GetMapping("/by-status")
    public ResponseEntity<Map<String, Long>> getByStatus(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate) {

        boolean filtered = startDate != null && endDate != null;
        LocalDateTime start = filtered ? startDate.atStartOfDay() : null;
        LocalDateTime end   = filtered ? endDate.atTime(23, 59, 59) : null;

        Map<String, Long> stats = new LinkedHashMap<>();
        if (filtered) {
            stats.put("BROUILLON",              demandeRepository.countByStatutAndDateCreationBetween(StatutDemande.BROUILLON, start, end));
            stats.put("EN_ATTENTE_DOCUMENTS",   demandeRepository.countByStatutAndDateCreationBetween(StatutDemande.EN_ATTENTE_DOCUMENTS, start, end));
            stats.put("EN_ANALYSE",             demandeRepository.countByStatutAndDateCreationBetween(StatutDemande.EN_ANALYSE, start, end));
            stats.put("ACCEPTEE",               demandeRepository.countByStatutAndDateCreationBetween(StatutDemande.ACCEPTEE, start, end));
            stats.put("REFUSEE",                demandeRepository.countByStatutAndDateCreationBetween(StatutDemande.REFUSEE, start, end));
        } else {
            stats.put("BROUILLON",              demandeRepository.countByStatut(StatutDemande.BROUILLON));
            stats.put("EN_ATTENTE_DOCUMENTS",   demandeRepository.countByStatut(StatutDemande.EN_ATTENTE_DOCUMENTS));
            stats.put("EN_ANALYSE",             demandeRepository.countByStatut(StatutDemande.EN_ANALYSE));
            stats.put("ACCEPTEE",               demandeRepository.countByStatut(StatutDemande.ACCEPTEE));
            stats.put("REFUSEE",                demandeRepository.countByStatut(StatutDemande.REFUSEE));
        }

        return ResponseEntity.ok(stats);
    }

    /**
     * GET /api/employe/stats/recent-demandes
     * Returns the 5 most recent demandes (sorted by dateCreation DESC)
     */
    @GetMapping("/recent-demandes")
    public ResponseEntity<List<Map<String, Object>>> getRecentDemandes() {
        List<Demande> demandes = demandeRepository.findTop5ByOrderByDateCreationDesc();

        List<Map<String, Object>> result = demandes.stream().map(d -> {
            Map<String, Object> map = new LinkedHashMap<>();
            map.put("idDemande", d.getIdDemande());
            map.put("clientNom",    d.getClient() != null ? d.getClient().getNom()    : "");
            map.put("clientPrenom", d.getClient() != null ? d.getClient().getPrenom() : "");
            map.put("cin", d.getCin());
            map.put("montantFinance", d.getMontantFinance());
            map.put("statut", d.getStatut() != null ? d.getStatut().name() : "");
            map.put("dateCreation", d.getDateCreation() != null ? d.getDateCreation().toString() : "");
            return map;
        }).collect(Collectors.toList());

        return ResponseEntity.ok(result);
    }
}
