package com.hiba.tamouili.service.impl;

import com.hiba.tamouili.dto.CreateDemandeRequestDTO;
import com.hiba.tamouili.dto.SimulationRequestDTO;
import com.hiba.tamouili.dto.SimulationResponseDTO;
import com.hiba.tamouili.entity.*;
import com.hiba.tamouili.repository.DemandeRepository;
import com.hiba.tamouili.repository.SimulationRepository;
import com.hiba.tamouili.service.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/**
 * Implémentation du service Demande
 * Gère le workflow de statut, le calcul du financement, le scoring, le dépôt et
 * la validation
 */
@Service
public class DemandeServiceImpl implements DemandeService {

    @Autowired
    private DemandeRepository demandeRepository;

    @Autowired
    private SimulationRepository simulationRepository;

    @Autowired
    private ClientService clientService;

    @Autowired
    private DocumentService documentService;

    @Autowired
    private NotificationService notificationService;

    @Autowired
    private EmailService emailService;

    @Autowired
    private FinancementService financementService;

    @Override
    public Demande createDemande(CreateDemandeRequestDTO request) {
        // Vérifier que le client existe
        Client client = clientService.getClientById(request.getClientId())
                .orElseThrow(
                        () -> new IllegalArgumentException("Client non trouvé avec l'ID: " + request.getClientId()));

        // Validate that simulation results are provided
        if (request.getMontantFinance() == null || request.getMensualiteEstimee() == null ||
                request.getTauxEndettement() == null || request.getScoring() == null ||
                request.getCoutTotalIndicatif() == null) {
            throw new IllegalArgumentException(
                    "Simulation results are required. Please run simulation before creating demande.");
        }

        // Créer une nouvelle demande
        Demande demande = new Demande();
        demande.setClient(client);
        demande.setTypeFinancement(request.getTypeFinancement());
        demande.setPrixVehicule(request.getPrixVehicule());
        demande.setApport(request.getApport());
        demande.setRevenuBrut(request.getRevenuBrut());
        demande.setDureeRemboursement(request.getDureeRemboursement());

        // Persister le CIN fourni lors de la demande
        demande.setCin(request.getCin());

        // Set simulation results (NO NULL VALUES)
        demande.setMontantFinance(request.getMontantFinance());
        demande.setMensualiteEstimee(request.getMensualiteEstimee());
        demande.setTauxEndettement(request.getTauxEndettement());
        demande.setCoutTotalIndicatif(request.getCoutTotalIndicatif());

        // Convert scoring string to enum
        try {
            Scoring scoring = Scoring.valueOf(request.getScoring());
            demande.setScoring(scoring);
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("Invalid scoring value: " + request.getScoring());
        }

        // Set default statut_financement
        demande.setStatutFinancement(StatutFinancement.EN_COURS);
        demande.setStatut(StatutDemande.BROUILLON);
        demande.setDateCreation(LocalDateTime.now());
        demande.setDateModification(LocalDateTime.now());

        // ALWAYS create and save Simulation with the simulation results provided
        // This ensures every demande has a simulation record
        Simulation simulation = Simulation.builder()
                .client(client)
                .puissanceFiscale(request.getPuissanceFiscale())
                .typeVehicule(request.getTypeVehicule())
                .statutProfessionnel(request.getStatutProfessionnel())
                .secteurTravail(request.getSecteurTravail())
                .totalPrixAcquisition(request.getTotalPrixAcquisition())
                .apportPropre(request.getApportPropre())
                .revenuMensuel(request.getRevenuMensuel())
                .mensualiteAutres(request.getMensualiteAutres())
                .dureeAnnees(request.getDureeAnnees())
                .mensualite(request.getMensualite())
                .montantFinance(request.getMontantFinance())
                .fraisDossier(request.getFraisDossier())
                .tauxEndettement(request.getTauxEndettement())
                .build();

        // Save simulation first
        simulation = simulationRepository.save(simulation);

        // Link simulation to demande
        demande.setSimulation(simulation);

        return demandeRepository.save(demande);
    }

    @Override
    public SimulationResponseDTO simulateFinancement(SimulationRequestDTO simulationRequest) {
        // Calculate Apport Minimum based on Puissance Fiscale business rules
        Integer pf = simulationRequest.getPuissanceFiscale() != null ? simulationRequest.getPuissanceFiscale() : 4;
        BigDecimal apportPercentage;

        if (pf >= 9) {
            apportPercentage = new BigDecimal("0.70"); // 70% for ≥9 CV
        } else if (pf >= 5 && pf <= 8) {
            apportPercentage = new BigDecimal("0.40"); // 40% for 5-8 CV
        } else {
            apportPercentage = new BigDecimal("0.20"); // 20% for ≤4 CV
        }

        // MODE 2: Capacity-based simulation (user provides apport, no TPA)
        // Detect by checking if prixVehicule is null/zero
        if (simulationRequest.getPrixVehicule() == null
                || simulationRequest.getPrixVehicule().compareTo(BigDecimal.ZERO) == 0) {
            return simulateByCapacity(simulationRequest, apportPercentage);
        }

        // MODE 1: Price-based simulation (user provides vehicle price)
        return simulateByPrice(simulationRequest, apportPercentage);
    }

    /**
     * Mode 1: User knows the price, we calculate monthly payment
     */
    private SimulationResponseDTO simulateByPrice(SimulationRequestDTO simulationRequest, BigDecimal apportPercentage) {
        BigDecimal prixVehicule = simulationRequest.getPrixVehicule();
        BigDecimal apport = simulationRequest.getApport() != null ? simulationRequest.getApport() : BigDecimal.ZERO;

        // Calculate minimum required apport based on CV rules
        BigDecimal apportMinimum = prixVehicule.multiply(apportPercentage).setScale(2, RoundingMode.HALF_UP);

        // CORRECT FORMULA: Financement = TPA - Apport Propre
        BigDecimal montantFinance = prixVehicule.subtract(apport);

        System.out.println("=== SIMULATION DEBUG ===");
        System.out.println("TPA: " + prixVehicule);
        System.out.println("Apport: " + apport);
        System.out.println("Montant Finance: " + montantFinance);

        // Cap at 200,000
        if (montantFinance.compareTo(new BigDecimal("200000")) > 0) {
            montantFinance = new BigDecimal("200000");
        }

        // Calculate monthly payment using correct formula
        // Monthly payment should not exceed 40% of revenu brut
        BigDecimal maxMensualite = simulationRequest.getRevenuBrut().multiply(new BigDecimal("0.40"));

        // Calculate mensuality based on financing amount and duration
        // Using simple annuity formula with appropriate interest rate
        Integer dureeAnnees = simulationRequest.getDureeRemboursement();
        Integer dureeMois = dureeAnnees * 12;

        System.out.println("Durée (années): " + dureeAnnees);
        System.out.println("Durée (mois): " + dureeMois);
        System.out.println("Revenu Brut: " + simulationRequest.getRevenuBrut());
        System.out.println("Max Mensualité (40%): " + maxMensualite);

        // Calculate monthly payment using ANNUITY formula (standard banking practice)
        // M = P × [r(1+r)^n] / [(1+r)^n - 1]
        // Where r = monthly rate, n = number of months, P = principal
        BigDecimal tauxAnnuel = new BigDecimal("0.0625"); // 6.25% annual rate
        BigDecimal tauxMensuel = tauxAnnuel.divide(BigDecimal.valueOf(12), 10, RoundingMode.HALF_UP);

        System.out.println("Taux annuel: " + tauxAnnuel);
        System.out.println("Taux mensuel: " + tauxMensuel);

        BigDecimal mensualiteEstimee;
        // Annuity formula calculation
        BigDecimal unPlusR = BigDecimal.ONE.add(tauxMensuel);
        BigDecimal puissance = unPlusR.pow(dureeMois);
        mensualiteEstimee = montantFinance
                .multiply(tauxMensuel)
                .multiply(puissance)
                .divide(puissance.subtract(BigDecimal.ONE), 2, RoundingMode.HALF_UP);

        System.out.println("Mensualité calculée (avant cap): " + mensualiteEstimee);

        // Ensure monthly payment doesn't exceed 40% of income
        if (mensualiteEstimee.compareTo(maxMensualite) > 0) {
            mensualiteEstimee = maxMensualite.setScale(2, RoundingMode.HALF_UP);
            System.out.println("Mensualité plafonnée à 40%: " + mensualiteEstimee);
        }

        // Mensualités autres financements
        BigDecimal autresMens = simulationRequest.getMensualiteAutresFinancements() != null
                ? simulationRequest.getMensualiteAutresFinancements()
                : BigDecimal.ZERO;

        // CORRECT FORMULA: Taux d'endettement = (Mensualité crédit + Autres
        // mensualités) / Revenu brut × 100
        BigDecimal totalMensualite = mensualiteEstimee.add(autresMens);
        BigDecimal tauxEndettement = totalMensualite.divide(simulationRequest.getRevenuBrut(), 4, RoundingMode.HALF_UP)
                .multiply(new BigDecimal("100"))
                .setScale(2, RoundingMode.HALF_UP);

        // CORRECT FORMULA: Frais d'étude = 2% du financement sollicité
        BigDecimal fraisEtude = montantFinance.multiply(new BigDecimal("0.02")).setScale(2, RoundingMode.HALF_UP);
        if (fraisEtude.compareTo(new BigDecimal("200")) < 0) {
            fraisEtude = new BigDecimal("200");
        }

        // Calculer le scoring préliminaire
        Scoring scoring = calculerScoringPourSimulation(simulationRequest, totalMensualite);

        // COHERENT ELIGIBILITY LOGIC:
        // EXCELLENT, BON, MOYEN = Eligible
        // RISQUE, REFUSE_AUTOMATIQUE = Not eligible
        boolean eligible = (scoring == Scoring.EXCELLENT || scoring == Scoring.BON || scoring == Scoring.MOYEN);

        // Automatic refusal if salary < 450 DT
        if (simulationRequest.getRevenuBrut().compareTo(new BigDecimal("450")) < 0) {
            eligible = false;
            scoring = Scoring.REFUSE_AUTOMATIQUE;
        }

        // Check debt ratio (should be <= 40%)
        if (tauxEndettement.compareTo(new BigDecimal("40")) > 0) {
            eligible = false;
            // Keep the original scoring but mark as not eligible
        }

        // Générer un message explicatif
        String messageExplicatif = genererMessageExplicatif(scoring, eligible, montantFinance.doubleValue(),
                mensualiteEstimee);

        // Créer la réponse de simulation
        SimulationResponseDTO response = new SimulationResponseDTO();
        response.setMontantFinance(montantFinance);
        response.setMensualiteEstimee(mensualiteEstimee);
        response.setCoutTotalIndicatif(mensualiteEstimee.multiply(BigDecimal.valueOf(dureeMois)));
        response.setTauxEndettement(tauxEndettement);
        response.setScoring(scoring);
        response.setMessageExplicatif(messageExplicatif);
        response.setEligible(eligible);
        response.setApportMinimumExige(apportMinimum);
        response.setFraisEtudeDossier(fraisEtude);
        response.setTotalPrixAcquisition(prixVehicule);

        return response;
    }

    /**
     * Mode 2: User knows their apport and revenu, we calculate what they can afford
     */
    private SimulationResponseDTO simulateByCapacity(SimulationRequestDTO simulationRequest,
            BigDecimal apportPercentage) {
        Integer dureeAnnees = simulationRequest.getDureeRemboursement();
        Integer dureeMois = dureeAnnees * 12;

        // Calculate maximum monthly payment (40% of revenu brut)
        BigDecimal maxMensualiteAllowed = simulationRequest.getRevenuBrut().multiply(new BigDecimal("0.40"));

        // Subtract other existing payments
        BigDecimal autresMens = simulationRequest.getMensualiteAutresFinancements() != null
                ? simulationRequest.getMensualiteAutresFinancements()
                : BigDecimal.ZERO;
        BigDecimal mensualiteDisponible = maxMensualiteAllowed.subtract(autresMens);

        System.out.println("=== CAPACITY MODE DEBUG ===");
        System.out.println("Revenu Brut: " + simulationRequest.getRevenuBrut());
        System.out.println("Max Mensualité (40%): " + maxMensualiteAllowed);
        System.out.println("Autres mensualités: " + autresMens);
        System.out.println("Mensualité disponible pour ce crédit: " + mensualiteDisponible);

        // Get user's apport
        BigDecimal apport = simulationRequest.getApport() != null ? simulationRequest.getApport() : BigDecimal.ZERO;

        System.out.println("Apport utilisateur: " + apport);

        // CORRECT APPROACH: Iteratively find the maximum TPA where:
        // 1. Apport >= minimum percentage of TPA
        // 2. Monthly payment <= mensualiteDisponible

        // Start with the constraint: Apport >= TPA × apportPercentage
        // Therefore: TPA <= Apport / apportPercentage
        BigDecimal tpaMaxFromApport = apport.divide(apportPercentage, 10, RoundingMode.HALF_UP);

        System.out.println("TPA maximum basé sur l'apport ("
                + (apportPercentage.multiply(new BigDecimal("100")).intValue()) + "%): " + tpaMaxFromApport);

        // Now calculate what monthly payment this TPA would require
        // Montant Finance = TPA - Apport
        BigDecimal montantFinanceTest = tpaMaxFromApport.subtract(apport);

        // Calculate monthly payment for this financing
        // Using ANNUITY formula (more accurate for banking): M = P × [r(1+r)^n] /
        // [(1+r)^n - 1]
        // Where r = monthly rate, n = number of months
        BigDecimal tauxAnnuel = new BigDecimal("0.0625"); // 6.25% annual rate
        BigDecimal tauxMensuel = tauxAnnuel.divide(BigDecimal.valueOf(12), 10, RoundingMode.HALF_UP);

        // Calculate monthly payment using annuity formula
        BigDecimal unPlusR = BigDecimal.ONE.add(tauxMensuel);
        BigDecimal puissance = unPlusR.pow(dureeMois);
        BigDecimal mensualiteRequise = montantFinanceTest
                .multiply(tauxMensuel)
                .multiply(puissance)
                .divide(puissance.subtract(BigDecimal.ONE), 2, RoundingMode.HALF_UP);

        System.out.println("Taux annuel: " + tauxAnnuel);
        System.out.println("Taux mensuel: " + tauxMensuel);
        System.out.println("Montant finance test: " + montantFinanceTest);
        System.out.println("Mensualité requise (annuité): " + mensualiteRequise);
        System.out.println("Mensualité disponible: " + mensualiteDisponible);

        BigDecimal montantFinanceMax;
        BigDecimal tpaCalcule;
        BigDecimal mensualiteEstimee;

        // If required monthly payment <= available, use this TPA
        if (mensualiteRequise.compareTo(mensualiteDisponible) <= 0) {
            // Apport is the limiting factor
            montantFinanceMax = montantFinanceTest.setScale(2, RoundingMode.HALF_UP);
            tpaCalcule = tpaMaxFromApport.setScale(2, RoundingMode.HALF_UP);
            mensualiteEstimee = mensualiteRequise;
            System.out.println("✓ Contrainte: APPORT (mensualité requise <= disponible)");
        } else {
            // Monthly payment is the limiting factor - need to reduce TPA
            // Reverse annuity formula: P = M × [(1+r)^n - 1] / [r(1+r)^n]

            BigDecimal montantFinanceFromMensualite = mensualiteDisponible
                    .multiply(puissance.subtract(BigDecimal.ONE))
                    .divide(tauxMensuel.multiply(puissance), 10, RoundingMode.HALF_UP);

            tpaCalcule = montantFinanceFromMensualite.add(apport);

            // Verify apport constraint
            BigDecimal apportMinimumRequis = tpaCalcule.multiply(apportPercentage).setScale(2, RoundingMode.HALF_UP);

            if (apport.compareTo(apportMinimumRequis) >= 0) {
                // Apport constraint satisfied
                montantFinanceMax = montantFinanceFromMensualite.setScale(2, RoundingMode.HALF_UP);
                mensualiteEstimee = mensualiteDisponible;
                System.out.println("✓ Contrainte: MENSUALITÉ (apport suffisant)");
            } else {
                // Both constraints active - use apport-based calculation but cap mensualité
                montantFinanceMax = montantFinanceTest.setScale(2, RoundingMode.HALF_UP);
                tpaCalcule = tpaMaxFromApport.setScale(2, RoundingMode.HALF_UP);
                mensualiteEstimee = mensualiteRequise.min(mensualiteDisponible);
                System.out.println("⚠ Contrainte: LES DEUX (ajustement nécessaire)");
            }
        }

        // Cap at 200,000
        if (montantFinanceMax.compareTo(new BigDecimal("200000")) > 0) {
            montantFinanceMax = new BigDecimal("200000");
        }

        // Recalculate final values
        tpaCalcule = montantFinanceMax.add(apport).setScale(2, RoundingMode.HALF_UP);

        // Calculate minimum required apport based on CV rules
        BigDecimal apportMinimumRequis = tpaCalcule.multiply(apportPercentage).setScale(2, RoundingMode.HALF_UP);

        System.out.println("\n=== RÉSULTATS FINAUX ===");
        System.out.println("TPA calculé: " + tpaCalcule);
        System.out.println("Apport minimum requis (" + (apportPercentage.multiply(new BigDecimal("100")).intValue())
                + "%): " + apportMinimumRequis);
        System.out.println("Montant finance max: " + montantFinanceMax);
        System.out.println("Mensualité estimée: " + mensualiteEstimee);

        // CORRECT FORMULA: Taux d'endettement = (Mensualité crédit + Autres
        // mensualités) / Revenu brut × 100
        BigDecimal totalMensualite = mensualiteEstimee.add(autresMens);
        BigDecimal tauxEndettement = totalMensualite.divide(simulationRequest.getRevenuBrut(), 4, RoundingMode.HALF_UP)
                .multiply(new BigDecimal("100"))
                .setScale(2, RoundingMode.HALF_UP);

        // CORRECT FORMULA: Frais d'étude = 2% du financement sollicité
        BigDecimal fraisEtude = montantFinanceMax.multiply(new BigDecimal("0.02")).setScale(2, RoundingMode.HALF_UP);
        if (fraisEtude.compareTo(new BigDecimal("200")) < 0) {
            fraisEtude = new BigDecimal("200");
        }

        // Create a modified request for scoring calculation
        SimulationRequestDTO scoringRequest = new SimulationRequestDTO();
        scoringRequest.setRevenuBrut(simulationRequest.getRevenuBrut());
        scoringRequest.setPuissanceFiscale(simulationRequest.getPuissanceFiscale());
        scoringRequest.setMensualiteAutresFinancements(autresMens);
        scoringRequest.setApport(apport);
        scoringRequest.setPrixVehicule(tpaCalcule); // Set for scoring validation

        // Calculer le scoring préliminaire
        Scoring scoring = calculerScoringPourSimulation(scoringRequest, totalMensualite);

        // COHERENT ELIGIBILITY LOGIC:
        // EXCELLENT, BON, MOYEN = Eligible
        // RISQUE, REFUSE_AUTOMATIQUE = Not eligible
        boolean eligible = (scoring == Scoring.EXCELLENT || scoring == Scoring.BON || scoring == Scoring.MOYEN);

        // Automatic refusal if salary < 450 DT
        if (simulationRequest.getRevenuBrut().compareTo(new BigDecimal("450")) < 0) {
            eligible = false;
            scoring = Scoring.REFUSE_AUTOMATIQUE;
        }

        // Check debt ratio (should be <= 40%)
        if (tauxEndettement.compareTo(new BigDecimal("40")) > 0) {
            eligible = false;
        }

        // Check if apport meets minimum requirement
        if (apport.compareTo(apportMinimumRequis) < 0) {
            eligible = false;
        }

        // Générer un message explicatif
        String messageExplicatif;
        if (eligible) {
            messageExplicatif = "Votre capacité de remboursement vous permet d'acquérir ce véhicule";
        } else {
            messageExplicatif = "Capacité de remboursement insuffisante pour ce financement";
        }

        // Créer la réponse de simulation
        SimulationResponseDTO response = new SimulationResponseDTO();
        response.setMontantFinance(montantFinanceMax);
        response.setMensualiteEstimee(mensualiteEstimee);
        response.setCoutTotalIndicatif(mensualiteEstimee.multiply(BigDecimal.valueOf(dureeMois)));
        response.setTauxEndettement(tauxEndettement);
        response.setScoring(scoring);
        response.setMessageExplicatif(messageExplicatif);
        response.setEligible(eligible);
        response.setApportMinimumExige(apportMinimumRequis);
        response.setFraisEtudeDossier(fraisEtude);
        response.setTotalPrixAcquisition(tpaCalcule);

        return response;
    }

    @Override
    public Demande confirmerDemande(Long demandeId) {
        Demande demande = demandeRepository.findById(demandeId)
                .orElseThrow(() -> new IllegalArgumentException("Demande non trouvée avec l'ID: " + demandeId));

        System.out.println("[confirmerDemande] Tentative de confirmation — Demande #" + demandeId
                + ", statut actuel: " + demande.getStatut());

        // Ne permettre la confirmation que si le statut est BROUILLON
        if (demande.getStatut() != StatutDemande.BROUILLON) {
            throw new IllegalStateException(
                    "La demande doit être au statut BROUILLON pour être confirmée. Statut actuel: "
                            + demande.getStatut());
        }

        // VALIDATION: Vérifier que des documents ont été uploadés
        List<Document> uploadedDocuments = documentService.getDocumentsByDemandeId(demandeId);
        System.out.println("[confirmerDemande] Documents uploadés: " + uploadedDocuments.size());

        if (uploadedDocuments.isEmpty()) {
            throw new IllegalStateException(
                    "Vous devez uploader au moins un document avant de confirmer la demande.");
        }

        // VALIDATION: Vérifier que tous les documents requis selon le profil sont présents
        if (!documentService.verifierCompletudeDocuments(demandeId)) {
            List<String> documentsManquants = documentService.getDocumentsManquants(demandeId);
            String listeManquants = String.join(", ", documentsManquants);
            System.out.println("[confirmerDemande] Documents manquants: " + listeManquants);
            throw new IllegalStateException(
                    "Documents obligatoires manquants: " + listeManquants
                            + ". Veuillez uploader tous les documents requis avant de confirmer.");
        }

        // Changer le statut à EN_ATTENTE_DOCUMENTS
        demande.setStatut(StatutDemande.EN_ATTENTE_DOCUMENTS);
        demande.setDateModification(LocalDateTime.now());

        Demande demandeMiseAJour = demandeRepository.save(demande);

        // Envoyer une notification de confirmation de dépôt
        notificationService.envoyerNotificationConfirmationDepot(demande.getClient().getIdClient(),
                demande.getIdDemande());

        return demandeMiseAJour;
    }

    @Override
    public Optional<Demande> getDemandeById(Long id) {
        return demandeRepository.findById(id);
    }

    @Override
    public Demande updateStatutDemande(Long demandeId, StatutDemande nouveauStatut) {
        Demande demande = demandeRepository.findById(demandeId)
                .orElseThrow(() -> new IllegalArgumentException("Demande non trouvée avec l'ID: " + demandeId));

        // Logique métier pour valider les transitions de statut
        if (!estTransitionValide(demande.getStatut(), nouveauStatut)) {
            throw new IllegalStateException(
                    "Transition de statut non valide: " + demande.getStatut() + " -> " + nouveauStatut);
        }

        String ancienStatut = demande.getStatut().toString();
        demande.setStatut(nouveauStatut);
        demande.setDateModification(LocalDateTime.now());

        Demande demandeMiseAJour = demandeRepository.save(demande);

        // Envoyer une notification de changement de statut
        notificationService.envoyerNotificationChangementStatut(
                demande.getClient().getIdClient(),
                demande.getIdDemande(),
                ancienStatut,
                nouveauStatut.toString());

        return demandeMiseAJour;
    }

    @Override
    public Demande passerEnAnalyse(Long demandeId) {
        Demande demande = demandeRepository.findById(demandeId)
                .orElseThrow(() -> new IllegalArgumentException("Demande non trouvée avec l'ID: " + demandeId));

        // Vérifier que le statut est EN_ATTENTE_DOCUMENTS
        if (demande.getStatut() != StatutDemande.EN_ATTENTE_DOCUMENTS) {
            throw new IllegalStateException(
                    "Seules les demandes EN_ATTENTE_DOCUMENTS peuvent passer en analyse. Statut actuel: "
                            + demande.getStatut());
        }

        // Vérifier que tous les documents requis sont présents
        if (!documentService.verifierCompletudeDocuments(demandeId)) {
            List<String> manquants = documentService.getDocumentsManquants(demandeId);
            throw new IllegalStateException(
                    "Documents obligatoires manquants: " + String.join(", ", manquants));
        }

        // Changer le statut à EN_ANALYSE
        demande.setStatut(StatutDemande.EN_ANALYSE);
        demande.setDateModification(LocalDateTime.now());

        // Transition tous les documents UPLOADE → EN_VERIFICATION
        List<Document> documents = documentService.getDocumentsByDemandeId(demandeId);
        for (Document doc : documents) {
            if (doc.getStatut() == StatutDocument.UPLOADE) {
                documentService.updateStatutDocument(doc.getIdDocument(), StatutDocument.EN_VERIFICATION);
            }
        }

        Demande demandeMiseAJour = demandeRepository.save(demande);

        notificationService.envoyerNotificationEnAnalyse(demande.getClient().getIdClient(), demande.getIdDemande());

        return demandeMiseAJour;
    }

    @Override
    public Demande prendreDecisionFinale(Long demandeId, StatutDemande decision) {
        if (decision != StatutDemande.ACCEPTEE && decision != StatutDemande.REFUSEE) {
            throw new IllegalArgumentException("La decision finale doit etre ACCEPTEE ou REFUSEE");
        }

        Demande demande = demandeRepository.findById(demandeId)
                .orElseThrow(() -> new IllegalArgumentException("Demande non trouvee avec l'ID: " + demandeId));

        // Mettre a jour le statut avec la decision finale
        demande.setStatut(decision);
        demande.setDateModification(LocalDateTime.now());

        Demande demandeMiseAJour = demandeRepository.save(demande);

        // Envoyer une notification de decision finale au client
        notificationService.envoyerNotificationDecisionFinale(
                demande.getClient().getIdClient(),
                demande.getIdDemande(),
                decision.toString());

        // Send email to client
        if (decision == StatutDemande.ACCEPTEE) {
            emailService.sendDecisionAcceptedEmail(
                    demande.getClient().getEmail(),
                    demande.getClient().getNom(),
                    demandeId);

            // Auto-create financement for accepted demandes
            try {
                Integer duree = demande.getDureeRemboursement();
                BigDecimal taux = new BigDecimal("7.5"); // Default taux

                if (duree != null && demande.getMontantFinance() != null) {
                    financementService.creerFinancement(demandeId, duree, taux);
                    System.out.println("[AUTO] Financement cree automatiquement pour demande #" + demandeId);
                }
            } catch (Exception e) {
                System.err.println("[WARNING] Echec de la creation automatique du financement: " + e.getMessage());
            }
        } else {
            emailService.sendDecisionRefusedEmail(
                    demande.getClient().getEmail(),
                    demande.getClient().getNom(),
                    demandeId,
                    null); // commentaire géré dans TraitementDemande
        }

        return demandeMiseAJour;
    }

    @Override
    public Demande annulerDemande(Long demandeId) {
        Demande demande = demandeRepository.findById(demandeId)
                .orElseThrow(() -> new IllegalArgumentException("Demande non trouvée avec l'ID: " + demandeId));

        // Changer le statut à REFUSEE (annulation = refus)
        demande.setStatut(StatutDemande.REFUSEE);
        demande.setDateModification(LocalDateTime.now());

        Demande demandeMiseAJour = demandeRepository.save(demande);

        // Envoyer une notification d'annulation
        notificationService.envoyerNotification(
                demande.getClient().getIdClient(),
                demande.getIdDemande(),
                "Votre demande de financement a été annulée.",
                "Demande annulée");

        return demandeMiseAJour;
    }

    @Override
    public List<Demande> getDemandesByClientId(Long clientId) {
        return demandeRepository.findByClient_IdClient(clientId);
    }

    @Override
    public List<Demande> getDemandesByStatut(StatutDemande statut) {
        return demandeRepository.findByStatut(statut);
    }

    @Override
    public Double calculerMontantFinancable(Double prixVehicule, Integer typeVehicule) {
        double tauxFinancement;

        if (typeVehicule <= 4) {
            // Pour les véhicules jusqu'à 4CV, 80% de financement
            tauxFinancement = 0.8;
        } else if (typeVehicule >= 9) {
            // Pour les véhicules de 9CV et plus, 30% de financement
            tauxFinancement = 0.3;
        } else {
            // Pour les autres véhicules, 60% de financement
            tauxFinancement = 0.6;
        }

        return prixVehicule * tauxFinancement;
    }

    @Override
    public Double calculerTauxEndettement(Double revenuBrut, Double mensualitesExistantes) {
        if (revenuBrut == null || revenuBrut == 0) {
            return 0.0;
        }

        // Calculer le taux d'endettement comme (mensualités existantes / revenu brut) *
        // 100
        return (mensualitesExistantes / revenuBrut) * 100;
    }

    @Override
    public Scoring calculerScoring(Demande demande) {
        // Calculate taux d'endettement
        double tauxEndettement = demande.getTauxEndettement() != null ? demande.getTauxEndettement().doubleValue()
                : 0.0;

        // Use new scoring logic based on taux_endettement
        return calculateScoringFromTaux(tauxEndettement);
    }

    /**
     * Calculate scoring based on taux d'endettement (NEW BUSINESS RULE)
     * 
     * @param tauxEndettement The debt ratio percentage
     * @return Scoring enum value
     */
    public Scoring calculateScoringFromTaux(double tauxEndettement) {
        if (tauxEndettement > 45) {
            return Scoring.REFUSE_AUTOMATIQUE;
        } else if (tauxEndettement > 35) {
            return Scoring.RISQUE;
        } else if (tauxEndettement > 25) {
            return Scoring.MOYEN;
        } else if (tauxEndettement > 15) {
            return Scoring.BON;
        } else {
            return Scoring.EXCELLENT;
        }
    }

    /**
     * Méthode utilitaire pour calculer le scoring pour une simulation
     */
    private Scoring calculerScoringPourSimulation(SimulationRequestDTO request, BigDecimal totalMensualite) {

        double tauxEndettement = calculerTauxEndettement(
                request.getRevenuBrut().doubleValue(),
                totalMensualite.doubleValue());

        // Use new scoring logic based on taux_endettement
        return calculateScoringFromTaux(tauxEndettement);
    }

    /**
     * Méthode utilitaire pour calculer la mensualité estimée
     */
    private BigDecimal calculerMensualiteEstimee(BigDecimal montantFinance, Integer dureeMois,
            BigDecimal tauxInteretMensuel) {
        if (montantFinance.compareTo(BigDecimal.ZERO) <= 0 || dureeMois <= 0) {
            return BigDecimal.ZERO;
        }

        // Calcul simplifié de la mensualité: (montant * taux) / (1 - (1 +
        // taux)^(-duree))
        // Pour un calcul plus précis, on utiliserait la formule de l'annuité
        BigDecimal numerateur = montantFinance.multiply(tauxInteretMensuel);
        BigDecimal unPlusTauxPuissanceDuree = BigDecimal.ONE.add(tauxInteretMensuel).pow(Math.abs(dureeMois));
        BigDecimal denominateur = BigDecimal.ONE
                .subtract(BigDecimal.ONE.divide(unPlusTauxPuissanceDuree, 10, RoundingMode.HALF_UP));

        return numerateur.divide(denominateur, 2, RoundingMode.HALF_UP);
    }

    /**
     * Méthode utilitaire pour générer un message explicatif
     */
    private String genererMessageExplicatif(Scoring scoring, boolean eligible, Double montantFinancable,
            BigDecimal mensualiteEstimee) {
        StringBuilder message = new StringBuilder();

        // COHERENT MESSAGES: Match scoring label with eligibility
        switch (scoring) {
            case EXCELLENT:
                if (eligible) {
                    message.append("Excellent profil financier ! Vous êtes éligible à ce financement.");
                } else {
                    message.append("Excellent profil, mais certains critères ne sont pas respectés.");
                }
                break;
            case BON:
                if (eligible) {
                    message.append("Très bon profil financier ! Vous êtes éligible à ce financement.");
                } else {
                    message.append("Bon profil, mais certains critères ne sont pas respectés.");
                }
                break;
            case MOYEN:
                if (eligible) {
                    message.append("Profil financier acceptable. Vous êtes éligible sous conditions.");
                } else {
                    message.append("Profil moyen nécessitant une analyse approfondie.");
                }
                break;
            case RISQUE:
                message.append("Profil financier risqué. Vous n'êtes pas éligible pour ce financement.");
                break;
            case REFUSE_AUTOMATIQUE:
                message.append(
                        "Demande automatiquement refusée (revenu insuffisant ou taux d'endettement trop élevé).");
                break;
            default:
                message.append("Profil financier à analyser.");
        }

        message.append("\nMontant finançable: ")
                .append(BigDecimal.valueOf(montantFinancable).setScale(2, RoundingMode.HALF_UP))
                .append(" TND. Mensualité estimée: ").append(mensualiteEstimee.setScale(2, RoundingMode.HALF_UP))
                .append(" TND.");

        return message.toString();
    }

    /**
     * Méthode utilitaire pour vérifier si une transition de statut est valide
     * Machine d'états officielle :
     *   BROUILLON → EN_ATTENTE_DOCUMENTS (via confirmerDemande)
     *   BROUILLON → EN_ANALYSE (via start-analysis employé — raccourci direct)
     *   EN_ATTENTE_DOCUMENTS → EN_ANALYSE (via passerEnAnalyse / start-analysis)
     *   EN_ANALYSE → ACCEPTEE | REFUSEE | EN_ATTENTE_DOCUMENTS (retour si docs manquants)
     *   BROUILLON | EN_ATTENTE_DOCUMENTS → ANNULEE_PAR_CLIENT
     */
    private boolean estTransitionValide(StatutDemande ancienStatut, StatutDemande nouveauStatut) {
        switch (ancienStatut) {
            case BROUILLON:
                return nouveauStatut == StatutDemande.EN_ATTENTE_DOCUMENTS
                        || nouveauStatut == StatutDemande.EN_ANALYSE
                        || nouveauStatut == StatutDemande.ANNULEE_PAR_CLIENT;
            case EN_ATTENTE_DOCUMENTS:
                return nouveauStatut == StatutDemande.EN_ANALYSE
                        || nouveauStatut == StatutDemande.ANNULEE_PAR_CLIENT;
            case EN_ANALYSE:
                return nouveauStatut == StatutDemande.ACCEPTEE
                        || nouveauStatut == StatutDemande.REFUSEE
                        || nouveauStatut == StatutDemande.EN_ATTENTE_DOCUMENTS;
            default:
                return false;
        }
    }

    @Override
    public List<Demande> getAllDemandes() {
        return demandeRepository.findAll();
    }

    @Override
    public long countAll() {
        return demandeRepository.count();
    }

    @Override
    public long countByStatut(StatutDemande statut) {
        return demandeRepository.countByStatut(statut);
    }

    @Override
    public void deleteDemande(Long demandeId) {
        Demande demande = demandeRepository.findById(demandeId)
                .orElseThrow(() -> new IllegalArgumentException("Demande non trouvée avec l'ID: " + demandeId));

        // Only allow deletion if status is BROUILLON or EN_ATTENTE_DOCUMENTS
        if (demande.getStatut() != StatutDemande.BROUILLON &&
                demande.getStatut() != StatutDemande.EN_ATTENTE_DOCUMENTS) {
            throw new IllegalStateException(
                    "Impossible de supprimer une demande avec le statut: " + demande.getStatut() +
                            ". Seules les demandes en BROUILLON ou EN_ATTENTE_DOCUMENTS peuvent être supprimées.");
        }

        demandeRepository.delete(demande);
    }
}