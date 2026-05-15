package com.hiba.tamouili.service.impl;

import com.hiba.tamouili.dto.*;
import com.hiba.tamouili.entity.*;
import com.hiba.tamouili.exception.InvalidStateException;
import com.hiba.tamouili.exception.ResourceNotFoundException;
import com.hiba.tamouili.repository.*;
import com.hiba.tamouili.service.FinancementService;
import com.hiba.tamouili.service.NotificationService;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class FinancementServiceImpl implements FinancementService {

    private final FinancementRepository financementRepository;
    private final DemandeRepository demandeRepository;
    private final EcheancierRepository echeancierRepository;
    private final NotificationService notificationService;
    private final com.hiba.tamouili.repository.TraitementDemandeRepository traitementDemandeRepository;

    @Value("${financement.retard.taux:0.05}")
    private BigDecimal tauxRetard;

    @Override
    @Transactional
    public Financement creerFinancement(Long demandeId, Integer duree, BigDecimal taux) {
        Demande demande = demandeRepository.findById(demandeId)
            .orElseThrow(() -> new RuntimeException("Demande non trouvée"));

        if (demande.getStatut() != StatutDemande.ACCEPTEE) {
            throw new IllegalStateException("La demande doit etre acceptee pour creer un financement");
        }

        if (financementRepository.findByDemande_IdDemande(demandeId).isPresent()) {
            throw new IllegalStateException("Un financement existe deja pour cette demande");
        }

        LocalDateTime dateDebut = LocalDateTime.now();
        LocalDateTime dateFin = dateDebut.plusMonths(duree);

        Financement financement = Financement.builder()
            .demande(demande)
            .montant(demande.getMontantFinance())
            .duree(duree)
            .taux(taux)
            .dateDebut(dateDebut)
            .dateFin(dateFin)
            .build();

        financement = financementRepository.save(financement);
        genererEcheancier(financement);

        return financement;
    }

    @Override
    public Optional<Financement> getFinancementByDemandeId(Long demandeId) {
        return financementRepository.findByDemande_IdDemande(demandeId);
    }

    @Override
    public FinancementDTO getFinancementWithEcheanciers(Long demandeId) {
        Financement financement = financementRepository.findByDemandeIdWithEcheanciers(demandeId)
            .orElseThrow(() -> new RuntimeException("Financement non trouve"));
        return mapToDTO(financement);
    }

    @Override
    @Transactional
    public void genererEcheancier(Financement financement) {
        BigDecimal mensualite = financement.calculerMensualite();
        LocalDate dateEcheance = financement.getDateDebut().toLocalDate();
        List<Echeancier> echeanciers = new ArrayList<>();

        for (int i = 0; i < financement.getDuree(); i++) {
            dateEcheance = dateEcheance.plusMonths(1);
            Echeancier echeancier = Echeancier.builder()
                .demande(financement.getDemande())
                .financement(financement)
                .dateEcheance(dateEcheance)
                .montantEcheance(mensualite)
                .etatPaiement(EtatPaiement.EN_ATTENTE)
                .build();
            echeanciers.add(echeancier);
        }

        echeancierRepository.saveAll(echeanciers);
    }

    // ---- Nouveau module financement ----

    @Override
    public FinancementClientDTO getFinancementByClient(Long clientId) {
        Financement financement = financementRepository.findByDemande_Client_IdClient(clientId)
            .orElseThrow(() -> new ResourceNotFoundException("Aucun financement actif"));

        List<Echeancier> echeanciers = echeancierRepository.findByFinancement_IdFinancement(financement.getIdFinancement());
        BigDecimal montantRestant = calculerMontantRestant(echeanciers);

        AtomicInteger index = new AtomicInteger(1);
        List<EcheancierClientDTO> echeancierDTOs = echeanciers.stream()
            .map(e -> {
                boolean hasRecu = e.getPaiements().stream().anyMatch(p -> p.getRecuPath() != null);
                BigDecimal commission = null;
                if (e.getEtatPaiement() == EtatPaiement.EN_RETARD) {
                    commission = calculerCommissionRetard(e, tauxRetard);
                }
                return EcheancierClientDTO.builder()
                    .idEcheance(e.getIdEcheance())
                    .numeroTranche(index.getAndIncrement())
                    .dateEcheance(e.getDateEcheance())
                    .montantEcheance(e.getMontantEcheance())
                    .etatPaiement(e.getEtatPaiement().name())
                    .hasRecu(hasRecu)
                    .commissionRetard(commission)
                    .build();
            })
            .collect(Collectors.toList());

        List<PaiementDTO> paiementDTOs = echeanciers.stream()
            .flatMap(e -> e.getPaiements().stream())
            .map(p -> PaiementDTO.builder()
                .idPaiement(p.getIdPaiement())
                .datePaiement(p.getDatePaiement())
                .montantPaye(p.getMontantPaye())
                .statutPaiement(p.getStatutPaiement().name())
                .hasRecu(p.getRecuPath() != null)
                .build())
            .collect(Collectors.toList());

        return FinancementClientDTO.builder()
            .idFinancement(financement.getIdFinancement())
            .demandeId(financement.getDemande().getIdDemande())
            .montant(financement.getMontant())
            .apport(financement.getDemande().getApport())
            .duree(financement.getDuree())
            .mensualite(financement.calculerMensualite())
            .montantRestant(montantRestant)
            .dateDebut(financement.getDateDebut())
            .echeanciers(echeancierDTOs)
            .paiements(paiementDTOs)
            .build();
    }

    @Override
    @Transactional
    public void declarerPaiement(Long echeanceId, Long clientId) {
        Echeancier echeancier = echeancierRepository.findById(echeanceId)
            .orElseThrow(() -> new ResourceNotFoundException("Echeancier non trouvé"));

        if (echeancier.getEtatPaiement() != EtatPaiement.EN_ATTENTE) {
            throw new InvalidStateException("L'échéance n'est pas en état EN_ATTENTE");
        }

        echeancier.setEtatPaiement(EtatPaiement.EN_ATTENTE_VERIFICATION);
        echeancierRepository.save(echeancier);

        // Notifier l'employé responsable
        traitementDemandeRepository.findByDemande_IdDemande(echeancier.getDemande().getIdDemande())
                .ifPresent(t -> {
                    if (t.getEmploye() != null) {
                        int numeroTranche = getNumeroTranche(echeancier);
                        notificationService.notifyEmployeOfPaiementDeclare(
                            t.getEmploye().getId(),
                            echeancier.getFinancement().getIdFinancement(),
                            numeroTranche
                        );
                    }
                });
    }

    @Override
    @Transactional
    public void demanderRecu(Long echeanceId, Long clientId) {
        Echeancier echeancier = echeancierRepository.findById(echeanceId)
            .orElseThrow(() -> new ResourceNotFoundException("Echeancier non trouvé"));

        // Vérifier que l'écheancier appartient au client
        Long echeancierClientId = echeancier.getDemande().getClient().getIdClient();
        if (!echeancierClientId.equals(clientId)) {
            throw new ResourceNotFoundException("Echeancier non trouvé");
        }

        Employe employe2 = null;
        com.hiba.tamouili.entity.TraitementDemande traitementRecu =
                traitementDemandeRepository.findByDemande_IdDemande(
                        echeancier.getDemande().getIdDemande()).orElse(null);
        if (traitementRecu != null) employe2 = traitementRecu.getEmploye();

        if (employe2 != null) {
            int numeroTranche = getNumeroTranche(echeancier);
            notificationService.notifyEmployeOfRecuDemande(
                employe2.getId(),
                echeancier.getFinancement().getIdFinancement(),
                numeroTranche
            );
        }
    }

    @Override
    @Transactional
    public void verifierEtMarquerRetards() {
        LocalDate today = LocalDate.now();
        List<Echeancier> overdue = echeancierRepository.findOverdueEcheanciers(today, EtatPaiement.PAYEE);

        for (Echeancier e : overdue) {
            if (e.getEtatPaiement() != EtatPaiement.EN_RETARD) {
                e.setEtatPaiement(EtatPaiement.EN_RETARD);
                echeancierRepository.save(e);

                Long clientId = e.getDemande().getClient().getIdClient();
                int numeroTranche = getNumeroTranche(e);
                notificationService.notifyClientOfRetard(
                    clientId,
                    e.getFinancement().getIdFinancement(),
                    numeroTranche
                );
            }
        }
    }

    @Override
    public BigDecimal calculerCommissionRetard(Echeancier echeancier, BigDecimal taux) {
        long joursRetard = ChronoUnit.DAYS.between(echeancier.getDateEcheance(), LocalDate.now());
        if (joursRetard <= 0) return BigDecimal.ZERO;
        return echeancier.getMontantEcheance()
            .multiply(taux)
            .multiply(BigDecimal.valueOf(joursRetard))
            .divide(BigDecimal.valueOf(365), 2, RoundingMode.HALF_UP);
    }

    @Override
    public BigDecimal calculerMontantRestant(List<Echeancier> echeanciers) {
        return echeanciers.stream()
            .filter(e -> e.getEtatPaiement() != EtatPaiement.PAYEE)
            .map(Echeancier::getMontantEcheance)
            .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    @Override
    public String calculerStatutGlobal(List<Echeancier> echeanciers) {
        if (echeanciers.isEmpty()) return "EN_COURS";
        boolean allPaid = echeanciers.stream().allMatch(e -> e.getEtatPaiement() == EtatPaiement.PAYEE);
        return allPaid ? "SOLDE" : "EN_COURS";
    }

    // ---- Helpers ----

    private int getNumeroTranche(Echeancier echeancier) {
        List<Echeancier> all = echeancierRepository.findByFinancement_IdFinancement(
            echeancier.getFinancement().getIdFinancement());
        for (int i = 0; i < all.size(); i++) {
            if (all.get(i).getIdEcheance().equals(echeancier.getIdEcheance())) {
                return i + 1;
            }
        }
        return 1;
    }

    private FinancementDTO mapToDTO(Financement financement) {
        BigDecimal mensualite = financement.calculerMensualite();
        List<FinancementDTO.EcheancierDTO> echeanciersDTO = financement.getEcheanciers().stream()
            .map(e -> FinancementDTO.EcheancierDTO.builder()
                .idEcheance(e.getIdEcheance())
                .dateEcheance(e.getDateEcheance().atStartOfDay())
                .montantEcheance(e.getMontantEcheance())
                .etatPaiement(e.getEtatPaiement().name())
                .estPaye(e.getEtatPaiement() == EtatPaiement.PAYEE)
                .build())
            .collect(Collectors.toList());

        return FinancementDTO.builder()
            .idFinancement(financement.getIdFinancement())
            .demandeId(financement.getDemande().getIdDemande())
            .clientNom(financement.getDemande().getClient().getNom())
            .clientPrenom(financement.getDemande().getClient().getPrenom())
            .clientCin(financement.getDemande().getCin())
            .montant(financement.getMontant())
            .duree(financement.getDuree())
            .taux(financement.getTaux())
            .dateDebut(financement.getDateDebut())
            .dateFin(financement.getDateFin())
            .mensualite(mensualite)
            .echeanciers(echeanciersDTO)
            .build();
    }
}
