package com.hiba.tamouili;

import com.hiba.tamouili.entity.CategorieDocument;
import com.hiba.tamouili.entity.Demande;
import com.hiba.tamouili.entity.Employe;
import com.hiba.tamouili.entity.StatutDemande;
import com.hiba.tamouili.entity.TypeDocument;
import com.hiba.tamouili.repository.DemandeRepository;
import com.hiba.tamouili.repository.EmployeRepository;
import com.hiba.tamouili.repository.TypeDocumentRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.List;

@Component
public class DataInitializer implements CommandLineRunner {

        @Autowired
        private EmployeRepository employeRepository;

        @Autowired
        private TypeDocumentRepository typeDocumentRepository;

        @Autowired
        private DemandeRepository demandeRepository;

        @Autowired
        private PasswordEncoder passwordEncoder;

        @Override
        public void run(String... args) throws Exception {
                System.out.println("=== Initializing test data ===");

                // Initialize TypeDocument records
                initializeTypeDocuments();

                // Create test employees
                initializeEmployees();
                
                // Create default admin user
                initializeAdminUser();

                // Fix existing accepted demandes with NULL montantFinance
                fixMontantFinanceForAcceptedDemandes();

                System.out.println("=== Initialization complete ===");
        }

        private void initializeTypeDocuments() {
                System.out.println("\n--- Initializing Type Documents ---");
                try {
                        // Check if type documents already exist
                        long count = typeDocumentRepository.count();
                        if (count > 0) {
                                System.out.println("✓ TypeDocuments already exist (" + count + " records)");
                                return;
                        }

                        // Insert type documents using JPA (no id_type_client)
                        List<TypeDocument> typeDocuments = Arrays.asList(
                                        // 🟦 Dossier Administratif
                                        TypeDocument.builder()
                                                        .categorie(CategorieDocument.DOSSIER_ADMINISTRATIF)
                                                        .nomDocument("Copie CIN")
                                                        .validiteMois(120)
                                                        .obligatoire(true)
                                                        .remarque("Copie recto-verso")
                                                        .build(),
                                        TypeDocument.builder()
                                                        .categorie(CategorieDocument.DOSSIER_ADMINISTRATIF)
                                                        .nomDocument("Demande de financement signée")
                                                        .validiteMois(6)
                                                        .obligatoire(true)
                                                        .remarque("Document signé par le client")
                                                        .build(),
                                        TypeDocument.builder()
                                                        .categorie(CategorieDocument.DOSSIER_ADMINISTRATIF)
                                                        .nomDocument("Attestation de travail")
                                                        .validiteMois(3)
                                                        .obligatoire(true)
                                                        .remarque("Validité 3 mois")
                                                        .build(),
                                        TypeDocument.builder()
                                                        .categorie(CategorieDocument.DOSSIER_ADMINISTRATIF)
                                                        .nomDocument("PV de nomination (si gérant)")
                                                        .validiteMois(12)
                                                        .obligatoire(false)
                                                        .remarque("Seulement pour gérant")
                                                        .build(),
                                        TypeDocument.builder()
                                                        .categorie(CategorieDocument.DOSSIER_ADMINISTRATIF)
                                                        .nomDocument("Registre de commerce")
                                                        .validiteMois(3)
                                                        .obligatoire(false)
                                                        .remarque("Validité 3 mois - confirme statut gérant")
                                                        .build(),

                                        // 🟩 Dossier Financier
                                        TypeDocument.builder()
                                                        .categorie(CategorieDocument.DOSSIER_FINANCIER)
                                                        .nomDocument("Attestation de salaire")
                                                        .validiteMois(3)
                                                        .obligatoire(true)
                                                        .remarque("Validité 3 mois")
                                                        .build(),
                                        TypeDocument.builder()
                                                        .categorie(CategorieDocument.DOSSIER_FINANCIER)
                                                        .nomDocument("Fiches de paie (3 dernières)")
                                                        .validiteMois(3)
                                                        .obligatoire(true)
                                                        .remarque("3 derniers mois")
                                                        .build(),
                                        TypeDocument.builder()
                                                        .categorie(CategorieDocument.DOSSIER_FINANCIER)
                                                        .nomDocument("Relevé bancaire")
                                                        .validiteMois(3)
                                                        .obligatoire(true)
                                                        .remarque("3 derniers mois")
                                                        .build(),
                                        TypeDocument.builder()
                                                        .categorie(CategorieDocument.DOSSIER_FINANCIER)
                                                        .nomDocument("Historique CNSS")
                                                        .validiteMois(6)
                                                        .obligatoire(false)
                                                        .remarque("Pour secteur privé")
                                                        .build(),
                                        TypeDocument.builder()
                                                        .categorie(CategorieDocument.DOSSIER_FINANCIER)
                                                        .nomDocument("Renseignements sur employeur")
                                                        .validiteMois(6)
                                                        .obligatoire(false)
                                                        .remarque("Pour secteur privé")
                                                        .build(),
                                        TypeDocument.builder()
                                                        .categorie(CategorieDocument.DOSSIER_FINANCIER)
                                                        .nomDocument("Tableau d'amortissement")
                                                        .validiteMois(12)
                                                        .obligatoire(false)
                                                        .remarque("Si client endetté")
                                                        .build(),
                                        TypeDocument.builder()
                                                        .categorie(CategorieDocument.DOSSIER_FINANCIER)
                                                        .nomDocument("Extrait compte banque prêteuse")
                                                        .validiteMois(6)
                                                        .obligatoire(false)
                                                        .remarque("selon cas")
                                                        .build(),

                                        // 🟨 Revenus locatifs
                                        TypeDocument.builder()
                                                        .categorie(CategorieDocument.REVENUS_LOCATIFS)
                                                        .nomDocument("Justificatif de propriété")
                                                        .validiteMois(12)
                                                        .obligatoire(false)
                                                        .remarque("Si revenu locatif")
                                                        .build(),
                                        TypeDocument.builder()
                                                        .categorie(CategorieDocument.REVENUS_LOCATIFS)
                                                        .nomDocument("Contrat de location")
                                                        .validiteMois(12)
                                                        .obligatoire(false)
                                                        .remarque("Si revenu locatif")
                                                        .build(),
                                        TypeDocument.builder()
                                                        .categorie(CategorieDocument.REVENUS_LOCATIFS)
                                                        .nomDocument("Relevé compte (loyer)")
                                                        .validiteMois(6)
                                                        .obligatoire(false)
                                                        .remarque("3-6 mois")
                                                        .build(),

                                        // 🚗 Véhicule Neuf
                                        TypeDocument.builder()
                                                        .categorie(CategorieDocument.VEHICULE_NEUF)
                                                        .nomDocument("Facture pro-forma")
                                                        .validiteMois(1)
                                                        .obligatoire(true)
                                                        .remarque("Doit mentionner Banque Zitouna")
                                                        .build(),

                                        // 🚙 Véhicule Occasion
                                        TypeDocument.builder()
                                                        .categorie(CategorieDocument.VEHICULE_OCCASION)
                                                        .nomDocument("Offre de prix")
                                                        .validiteMois(1)
                                                        .obligatoire(true)
                                                        .remarque("Prix + caractéristiques")
                                                        .build(),
                                        TypeDocument.builder()
                                                        .categorie(CategorieDocument.VEHICULE_OCCASION)
                                                        .nomDocument("Carte grise")
                                                        .validiteMois(120)
                                                        .obligatoire(true)
                                                        .remarque("Copie")
                                                        .build(),
                                        TypeDocument.builder()
                                                        .categorie(CategorieDocument.VEHICULE_OCCASION)
                                                        .nomDocument("Rapport d'expertise")
                                                        .validiteMois(1)
                                                        .obligatoire(true)
                                                        .remarque("Prix confirmé")
                                                        .build());

                        typeDocumentRepository.saveAll(typeDocuments);
                        System.out.println("✓ TypeDocuments successfully populated in DB! (" + typeDocuments.size()
                                        + " records)");
                } catch (Exception e) {
                        System.err.println("⚠ Failed to auto-insert TypeDocuments: " + e.getMessage());
                        e.printStackTrace();
                }
        }

        private void initializeEmployees() {
                System.out.println("\n--- Initializing Employees ---");

                // Create test employee 1 only if not exists
                if (!employeRepository.existsByEmail("agent1@banquezitouna.com")) {
                        Employe employe1 = Employe.builder()
                                        .nom("Ben Ahmed")
                                        .prenom("Mohamed")
                                        .email("agent1@banquezitouna.com")
                                        .password(passwordEncoder.encode("agent123"))
                                        .role("EMPLOYEE")
                                        .active(true)
                                        .build();
                        employeRepository.save(employe1);
                        System.out.println("✓ Created employee: agent1@banquezitouna.com (password: agent123)");
                } else {
                        System.out.println("✓ Employee agent1@banquezitouna.com already exists");
                }

                // Create test employee 2 only if not exists
                if (!employeRepository.existsByEmail("agent2@banquezitouna.com")) {
                        Employe employe2 = Employe.builder()
                                        .nom("Trabelsi")
                                        .prenom("Leila")
                                        .email("agent2@banquezitouna.com")
                                        .password(passwordEncoder.encode("agent456"))
                                        .role("EMPLOYEE")
                                        .active(true)
                                        .build();
                        employeRepository.save(employe2);
                        System.out.println("✓ Created employee: agent2@banquezitouna.com (password: agent456)");
                } else {
                        System.out.println("✓ Employee agent2@banquezitouna.com already exists");
                }

                // Create manager employee only if not exists
                if (!employeRepository.existsByEmail("manager@banquezitouna.com")) {
                        Employe manager = Employe.builder()
                                        .nom("Hamdi")
                                        .prenom("Sami")
                                        .email("manager@banquezitouna.com")
                                        .password(passwordEncoder.encode("manager123"))
                                        .role("ADMIN")
                                        .active(true)
                                        .build();
                        employeRepository.save(manager);
                        System.out.println("✓ Created manager: manager@banquezitouna.com (password: manager123)");
                } else {
                        System.out.println("✓ Manager manager@banquezitouna.com already exists");
                }
        }
        
        private void initializeAdminUser() {
                System.out.println("\n--- Initializing Admin User ---");
                
                if (!employeRepository.existsByEmail("admin@banquezitouna.com")) {
                        Employe admin = Employe.builder()
                                        .nom("Admin")
                                        .prenom("Super")
                                        .email("admin@banquezitouna.com")
                                        .password(passwordEncoder.encode("admin123"))
                                        .role("ADMIN")
                                        .adresse("Tunis, Tunisie")
                                        .telephoneMobile("+21612345678")
                                        .active(true)
                                        .build();
                        employeRepository.save(admin);
                        System.out.println("✓ Created admin: admin@banquezitouna.com (password: admin123)");
                } else {
                        System.out.println("✓ Admin admin@banquezitouna.com already exists");
                }
        }

        /**
         * One-time migration: Populate montantFinance for all accepted demandes that
         * have NULL values
         * This fixes the statistics calculation issue where Montant Financé shows 0
         */
        private void fixMontantFinanceForAcceptedDemandes() {
                System.out.println("\n--- Fixing montantFinance for accepted demandes ---");
                try {
                        // Get all accepted demandes
                        List<Demande> acceptedDemandes = demandeRepository.findByStatut(StatutDemande.ACCEPTEE);

                        int updatedCount = 0;
                        int skippedCount = 0;

                        for (Demande demande : acceptedDemandes) {
                                // Only update if montantFinance is NULL
                                if (demande.getMontantFinance() == null) {
                                        // Calculate montantFinance = prixVehicule - apport
                                        if (demande.getPrixVehicule() != null) {
                                                BigDecimal prixVehicule = demande.getPrixVehicule();
                                                BigDecimal apport = demande.getApport() != null ? demande.getApport()
                                                                : BigDecimal.ZERO;
                                                BigDecimal montantFinance = prixVehicule.subtract(apport);

                                                demande.setMontantFinance(montantFinance);
                                                demandeRepository.save(demande);

                                                updatedCount++;
                                                System.out.println("  ✓ Updated demande #" + demande.getIdDemande() +
                                                                ": montantFinance = " + montantFinance);
                                        } else {
                                                skippedCount++;
                                                System.out.println("  ⚠ Skipped demande #" + demande.getIdDemande() +
                                                                ": prixVehicule is NULL");
                                        }
                                } else {
                                        skippedCount++;
                                }
                        }

                        System.out.println("✓ Migration complete: " + updatedCount + " updated, " +
                                        skippedCount + " skipped (already had value or missing prixVehicule)");
                } catch (Exception e) {
                        System.err.println("⚠ Failed to fix montantFinance: " + e.getMessage());
                        e.printStackTrace();
                }
        }
}
