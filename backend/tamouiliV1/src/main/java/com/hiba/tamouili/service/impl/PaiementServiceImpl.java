package com.hiba.tamouili.service.impl;

import com.hiba.tamouili.dto.PaiementDTO;
import com.hiba.tamouili.entity.*;
import com.hiba.tamouili.exception.InvalidStateException;
import com.hiba.tamouili.exception.ResourceNotFoundException;
import com.hiba.tamouili.repository.EcheancierRepository;
import com.hiba.tamouili.repository.PaiementRepository;
import com.hiba.tamouili.service.FileStorageService;
import com.hiba.tamouili.service.NotificationService;
import com.hiba.tamouili.service.PaiementService;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class PaiementServiceImpl implements PaiementService {

    private final EcheancierRepository echeancierRepository;
    private final PaiementRepository paiementRepository;
    private final NotificationService notificationService;
    private final FileStorageService fileStorageService;

    @Override
    @Transactional
    public Paiement confirmerPaiement(Long echeanceId, Long employeId) {
        Echeancier echeancier = echeancierRepository.findById(echeanceId)
            .orElseThrow(() -> new ResourceNotFoundException("Echeancier non trouvé"));

        if (echeancier.getEtatPaiement() != EtatPaiement.EN_ATTENTE_VERIFICATION) {
            throw new InvalidStateException("L'échéance n'est pas en état EN_ATTENTE_VERIFICATION");
        }

        echeancier.setEtatPaiement(EtatPaiement.PAYEE);
        echeancier.setDatePaiement(LocalDateTime.now());
        echeancierRepository.save(echeancier);

        Paiement paiement = Paiement.builder()
            .echeancier(echeancier)
            .montantPaye(echeancier.getMontantEcheance())
            .datePaiement(LocalDateTime.now())
            .statutPaiement(EtatPaiement.PAYEE)
            .build();
        paiementRepository.save(paiement);

        // Notifier le client
        Long clientId = echeancier.getDemande().getClient().getIdClient();
        int numeroTranche = getNumeroTranche(echeancier);
        notificationService.notifyClientOfPaiementConfirme(
            clientId,
            echeancier.getFinancement().getIdFinancement(),
            numeroTranche
        );

        return paiement;
    }

    @Override
    @Transactional
    public String uploadRecu(Long echeanceId, MultipartFile file) {
        Echeancier echeancier = echeancierRepository.findById(echeanceId)
            .orElseThrow(() -> new ResourceNotFoundException("Echeancier non trouvé"));

        String subDir = echeancier.getFinancement().getIdFinancement() + "/" + echeanceId;
        String path = fileStorageService.store(file, subDir);

        // Mettre à jour le recuPath sur le paiement existant ou créer un nouveau
        List<Paiement> paiements = paiementRepository.findByEcheancier_IdEcheance(echeanceId);
        if (!paiements.isEmpty()) {
            Paiement paiement = paiements.get(paiements.size() - 1);
            paiement.setRecuPath(path);
            paiementRepository.save(paiement);
        }

        // Notifier le client
        Long clientId = echeancier.getDemande().getClient().getIdClient();
        int numeroTranche = getNumeroTranche(echeancier);
        notificationService.notifyClientOfRecuDisponible(
            clientId,
            echeancier.getFinancement().getIdFinancement(),
            numeroTranche
        );

        return path;
    }

    @Override
    public Resource downloadRecu(Long echeanceId) {
        List<Paiement> paiements = paiementRepository.findByEcheancier_IdEcheance(echeanceId);
        String recuPath = paiements.stream()
            .filter(p -> p.getRecuPath() != null)
            .map(Paiement::getRecuPath)
            .findFirst()
            .orElseThrow(() -> new ResourceNotFoundException("Aucun reçu disponible pour cette échéance"));

        return fileStorageService.load(recuPath);
    }

    @Override
    public List<PaiementDTO> getPaiementsByFinancement(Long financementId) {
        List<Echeancier> echeanciers = echeancierRepository.findByFinancement_IdFinancement(financementId);
        return echeanciers.stream()
            .flatMap(e -> e.getPaiements().stream())
            .map(p -> PaiementDTO.builder()
                .idPaiement(p.getIdPaiement())
                .datePaiement(p.getDatePaiement())
                .montantPaye(p.getMontantPaye())
                .statutPaiement(p.getStatutPaiement().name())
                .hasRecu(p.getRecuPath() != null)
                .build())
            .collect(Collectors.toList());
    }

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
}
