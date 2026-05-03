# 📚 Documentation Complète - Tamouili Backend
## Système de Financement Automobile Islamique

**Dernière Mise à Jour:** Mars 2026  
**Version:** 1.0  
**Statut:** ✅ Projet opérationnel et fonctionnel

---

## 📋 Table des Matières

1. [Aperçu du Projet](#aperçu-du-projet)
2. [Architecture Technique](#architecture-technique)
3. [Configuration](#configuration)
4. [Workflow Métier (7 Phases)](#workflow-métier-7-phases)
5. [Sécurité & Authentification](#sécurité--authentification)
6. [API Endpoints Complets](#api-endpoints-complets)
7. [Entités JPA](#entités-jpa)
8. [Services Métier](#services-métier)
9. [Repositories](#repositories)
10. [DTOs (Data Transfer Objects)](#dtos-data-transfer-objects)
11. [Module OTP](#module-otp)
12. [Règles Métier](#règles-métier)
13. [Guide de Démarrage](#guide-de-démarrage)
14. [Exemples de Requêtes](#exemples-de-requêtes)
15. [Fonctionnalités Implémentées](#fonctionnalités-implémentées)

---

## 🎯 Aperçu du Projet

**Nom du Projet:** Tamouili  
**Technologies:** Java 17+, Spring Boot 3+, Spring Data JPA, MySQL  
**Architecture:** En couches (Controller / Service / Repository / Entity / DTO)  
**Objectif:** Système complet de demande de financement de véhicules basé sur le principe islamique de la Mourabaha

### Description du Workflow Financier

Le projet suit un workflow à 7 phases inspiré du financement islamique :

1. **Découverte & Simulation** - Simulation du financement et calcul de l'éligibilité
2. **Dépôt de la Demande** - Création officielle de la demande
3. **Collection des Documents** - Upload des documents requis
4. **Vérification** - Validation des documents soumis
5. **Analyse Financière** - Analyse approfondie du profil financier
6. **Comité de Crédit** - Décision finale sur la demande
7. **Contrat Murabaha** - Finalisation du contrat et décaissement

---

## 🏗️ Architecture Technique

### Structure des Packages

```
src/main/java/com/hiba/tamouili/
├── config/              # Configuration de l'application
│   └── SecurityConfig.java
├── controller/          # Contrôleurs REST API
│   ├── AuthController.java
│   ├── ClientController.java
│   ├── DashboardController.java
│   ├── DemandeController.java
│   ├── DocumentController.java
│   ├── EmployeAuthController.java
│   ├── NotificationController.java
│   ├── OtpController.java
│   └── PasswordResetController.java
├── dto/                 # Data Transfer Objects
│   ├── AnalyseFinanciereDTO.java
│   ├── AuthResponseDTO.java
│   ├── ClientRegisterDTO.java
│   ├── ClientRegisterResponseDTO.java
│   ├── CreateDemandeRequestDTO.java
│   ├── DashboardDemandeDTO.java
│   ├── DashboardDocumentDTO.java
│   ├── DashboardStatsDTO.java
│   ├── DecisionFinaleDTO.java
│   ├── DemandeResponseDTO.java
│   ├── DocumentResponseDTO.java
│   ├── DocumentUploadDTO.java
│   ├── EmployeLoginRequestDTO.java
│   ├── EmployeRegisterDTO.java
│   ├── ForgotPasswordRequestDTO.java
│   ├── LoginRequestDTO.java
│   ├── OtpRequestDTO.java
│   ├── OtpResponseDTO.java
│   ├── RefreshTokenRequestDTO.java
│   ├── ResetPasswordRequestDTO.java
│   ├── SimulationRequestDTO.java
│   └── SimulationResponseDTO.java
├── entity/              # Entités JPA
│   ├── Assurance.java
│   ├── CategorieDocument.java
│   ├── Client.java
│   ├── Demande.java
│   ├── Document.java
│   ├── Employe.java
│   ├── Frais.java
│   ├── Notification.java
│   ├── PasswordResetToken.java
│   ├── Scoring.java
│   ├── StatutClient.java
│   ├── StatutDemande.java
│   ├── StatutDocument.java
│   ├── TypeClient.java
│   ├── TypeDocument.java
│   ├── TypeFinancement.java
│   └── TypeFrais.java
├── exception/           # Gestion des exceptions
│   ├── GlobalExceptionHandler.java
│   └── ResourceNotFoundException.java
├── otp/                 # Module OTP (One-Time Password)
│   ├── Otp.java
│   ├── OtpRepository.java
│   └── OtpService.java
├── repository/          # Repositories Spring Data JPA
│   ├── AssuranceRepository.java
│   ├── ClientRepository.java
│   ├── DemandeRepository.java
│   ├── DocumentRepository.java
│   ├── EmployeRepository.java
│   ├── FraisRepository.java
│   ├── NotificationRepository.java
│   ├── PasswordResetTokenRepository.java
│   ├── TypeClientRepository.java
│   └── TypeDocumentRepository.java
├── security/            # Sécurité JWT et Spring Security
│   ├── CustomUserDetailsService.java
│   ├── JwtAuthenticationFilter.java
│   ├── JwtTokenProvider.java
│   └── UserPrincipal.java
├── service/             # Services métier
│   ├── impl/
│   │   ├── ClientServiceImpl.java
│   │   ├── DemandeServiceImpl.java
│   │   ├── DocumentServiceImpl.java
│   │   ├── EmployeServiceImpl.java
│   │   └── NotificationServiceImpl.java
│   ├── ClientService.java
│   ├── DemandeService.java
│   ├── DocumentService.java
│   ├── EmployeService.java
│   ├── NotificationService.java
│   ├── PasswordResetService.java
├── DataInitializer.java
├── PasswordFixRunner.java
├── TamouiliV1Application.java
└── TestPasswordUpdate.java
```

---

## ⚙️ Configuration

### Classe d'Application Principale

**Fichier:** `TamouiliV1Application.java`

Point d'entrée de l'application Spring Boot.

### Propriétés de l'Application

**Fichier:** `application.properties`

```properties
spring.application.name=tamouiliV1
spring.main.allow-circular-references=true

# DATABASE CONFIGURATION
spring.datasource.url=jdbc:mysql://localhost:3306/tamouili_db?useSSL=false&serverTimezone=UTC&createDatabaseIfNotExist=true
spring.datasource.username=root
spring.datasource.password=

# HIBERNATE DIALECT
spring.jpa.database-platform=org.hibernate.dialect.MySQLDialect
spring.datasource.driver-class-name=com.mysql.cj.jdbc.Driver

# JPA / HIBERNATE
spring.jpa.hibernate.ddl-auto=update
spring.jpa.show-sql=true

# FILE UPLOAD
spring.servlet.multipart.max-file-size=10MB
spring.servlet.multipart.max-request-size=10MB

# EMAIL CONFIGURATION (SMTP)
spring.mail.host=smtp.gmail.com
spring.mail.port=587
spring.mail.username=hibarebaaii@gmail.com
spring.mail.password=aafz uijp icpp okbk
spring.mail.properties.mail.smtp.auth=true
spring.mail.properties.mail.smtp.starttls.enable=true

# JWT CONFIGURATION
app.jwt.secret=VGhpc0lzQVNlY3JldEtleUZvckpXVEF1dGhlbnRpY2F0aW9uSW5UYW1vdWlsaUJhY2tlbmRTeXN0ZW1Gb3JUZXN0aW5nUHVycG9zZXMxMjM0NTY3ODkw
app.jwt.expiration-ms=86400000
app.jwt.refresh-expiration-ms=604800000
```

---

## 🔄 Workflow Métier (7 Phases)

### 1. Découverte & Simulation
**Endpoint:** `POST /api/demandes/simulate`

Simule le financement et calcule l'éligibilité du client.

```json
{
  "typeFinancement": "VOITURE_NEUVE",
  "prixVehicule": 200000,
  "apport": 40000,
  "revenuBrut": 8000,
  "dureeRemboursement": 60
}
```

### 2. Dépôt de la Demande
**Endpoint:** `POST /api/demandes`

Crée une demande officielle avec statut BROUILLON.

### 3. Collection des Documents
**Endpoints:**
- `POST /api/documents/upload` - Uploader un document
- `GET /api/documents/demande/{id}` - Lister les documents
- `GET /api/documents/check-completeness/{id}` - Vérifier complétude

### 4. Vérification des Documents
**Endpoints:**
- `PUT /api/documents/{id}/validate` - Valider un document
- `PUT /api/documents/{id}/reject` - Refuser un document

### 5. Analyse Financière
**Endpoints:**
- `PUT /api/demandes/{id}/analyse` - Passer en analyse
- `GET /api/dashboard/analyse/{id}` - Voir analyse détaillée

### 6. Comité de Crédit
**Endpoint:** `PUT /api/demandes/{id}/decision`

Prendre la décision finale (ACCEPTÉE ou REFUSÉE).

### 7. Contrat Mourabaha
Géré via notifications.

---

## 🔐 Sécurité & Authentification

### Configuration Spring Security avec JWT

**Fichiers clés :**
- `SecurityConfig.java` - Configuration principale de sécurité
- `JwtTokenProvider.java` - Génération et validation des tokens JWT
- `JwtAuthenticationFilter.java` - Filtre d'authentification JWT
- `CustomUserDetailsService.java` - Chargement des utilisateurs
- `UserPrincipal.java` - Principal utilisateur pour Spring Security

### Endpoints d'Authentification

#### 1. Connexion Client
```http
POST /api/auth/login
Content-Type: application/json

{
  "email": "client@example.com",
  "motDePasse": "password123"
}

Response:
{
  "success": true,
  "token": "eyJhbGciOiJIUzUxMiJ9...",
  "refreshToken": "eyJhbGciOiJIUzUxMiJ9...",
  "clientId": 1,
  "email": "client@example.com",
  "nom": "Dupont",
  "prenom": "Jean",
  "role": "ROLE_CLIENT"
}
```

#### 2. Connexion Employé
```http
POST /api/auth/employe/login
Content-Type: application/json

{
  "email": "agent@banquezitouna.com",
  "password": "agent123"
}
```

#### 3. Inscription Client (avec OTP)
```http
POST /api/client/register
Content-Type: application/json

{
  "nom": "Dupont",
  "prenom": "Jean",
  "email": "client@example.com",
  "telephone": "0612345678",
  "motDePasse": "password123",
  "dateNaissance": "1990-05-15",
  "adresse": "Paris",
  "idTypeClient": 1,
  "otpCode": "123456"
}
```

#### 4. Inscription Employé
```http
POST /api/auth/employe/register
Content-Type: application/json

{
  "nom": "Gharbi",
  "prenom": "Sami",
  "email": "sami.gharbi@banquezitouna.com",
  "password": "SecurePass123"
}
```

### Routes Publiques
- `/api/otp/**` - Envoi et vérification OTP
- `/api/client/register` - Inscription client
- `/api/client/check-email` - Vérification email
- `/api/auth/**` - Authentification
- `/api/auth/employe/**` - Authentification employé

### Routes Protégées (nécessitent JWT)
- `/api/demandes/**` - Gestion des demandes
- `/api/documents/**` - Gestion des documents
- `/api/notifications/**` - Notifications
- `/api/dashboard/**` - Tableau de bord

---

## 📡 API Endpoints Complets

### Authentification & Sécurité

#### AuthController
```http
POST   /api/auth/login                    # Connexion client
POST   /api/auth/refresh                  # Rafraîchir token JWT
GET    /api/auth/me                       # Infos utilisateur connecté
```

#### EmployeAuthController
```http
POST   /api/auth/employe/login            # Connexion employé
POST   /api/auth/employe/register         # Inscription employé
```

#### ClientController
```http
POST   /api/client/register               # Inscription avec OTP
POST   /api/client/check-email            # Vérifier disponibilité email
```

#### OtpController
```http
POST   /api/otp/send                      # Envoyer code OTP
POST   /api/otp/verify                    # Vérifier code OTP
```

#### PasswordResetController
```http
POST   /api/password/forgot               # Demander reset mot de passe
POST   /api/password/reset                # Réinitialiser mot de passe
```

---

### Gestion des Demandes de Financement

#### DemandeController
```http
POST   /api/demandes/simulate                        # Simulation financement
POST   /api/demandes                                 # Créer nouvelle demande
GET    /api/demandes/my-demandes                     # Liste demandes du client
GET    /api/demandes/{id}                            # Détails demande
PUT    /api/demandes/{id}/confirm                    # Confirmer demande
PUT    /api/demandes/{id}/analyse                    # Passer en analyse financière
PUT    /api/demandes/{id}/decision?decision=XXX      # Décision finale
PUT    /api/demandes/{id}/cancel                     # Annuler demande
```

---

### Gestion des Documents

#### DocumentController
```http
POST   /api/documents/upload                              # Uploader document
GET    /api/documents/demande/{demandeId}                 # Liste documents
PUT    /api/documents/{id}/validate?commentaire=XXX       # Valider document
PUT    /api/documents/{id}/reject?commentaire=XXX         # Refuser document
GET    /api/documents/check-completeness/{demandeId}      # Vérifier complétude
```

---

### Notifications

#### NotificationController
```http
GET    /api/notifications/my-notifications        # Toutes notifications client
GET    /api/notifications/unread                  # Notifications non lues
PUT    /api/notifications/{id}/mark-as-read       # Marquer comme lue
PUT    /api/notifications/mark-all-as-read        # Tout marquer comme lu
GET    /api/notifications/count-unread            # Nombre de non lues
```

---

### Tableau de Bord Administratif

#### DashboardController
```http
GET    /api/dashboard/stats                                    # Statistiques générales
GET    /api/dashboard/demandes                                 # Toutes demandes
GET    /api/dashboard/documents                                # Documents en attente
GET    /api/dashboard/analyse/{demandeId}                      # Analyse financière détaillée
GET    /api/dashboard/demandes/by-statut/{statut}              # Demandes par statut
```

**Statistiques retournées:**
```json
{
  "totalDemandes": 50,
  "demandesEnAttente": 15,
  "demandesEnAnalyse": 10,
  "demandesAcceptees": 20,
  "demandesRefusees": 5,
  "documentsEnAttente": 8,
  "montantTotalFinance": 5000000,
  "nouveauxClients": 30
}
```

---

## 🏷️ Enums et Valeurs Possibles

### TypeFinancement
- `VOITURE_NEUVE`
- `VOITURE_OCCASION`

### StatutDemande
- `BROUILLON`
- `EN_ATTENTE_DOCUMENTS`
- `EN_ANALYSE`
- `COMPLEMENT_DEMANDE`
- `ACCEPTEE`
- `REFUSEE`
- `ANNULEE`

### StatutDocument
- `UPLOADE`
- `EN_ATTENTE_VERIFICATION`
- `VALIDE`
- `REFUSE`
- `EXPIRE`

### Scoring
- `EXCELLENT`
- `TRES_BON`
- `BON`
- `MOYEN`
- `FAIBLE`

### TypeClient
- `PARTICULIER_SALARIE`
- `PROFESSIONNEL`

---

## 💾 Entités JPA

### Entités Principales

1. **Assurance** - Informations d'assurance liées à une demande
2. **CategorieDocument** - Catégories de documents pour classification
3. **Client** - Clients/utilisateurs du système
4. **Demande** - Demandes de financement
5. **Document** - Documents téléchargés
6. **Employe** - Employés de la banque
7. **Frais** - Frais associés aux demandes
8. **Notification** - Notifications clients
9. **PasswordResetToken** - Tokens de réinitialisation

### Énumérations

- **Scoring** - Niveaux de notation d'éligibilité
- **StatutClient** - Statuts des clients
- **StatutDemande** - Statuts des demandes
- **StatutDocument** - Statuts des documents
- **TypeClient** - Types de clients
- **TypeDocument** - Types de documents
- **TypeFinancement** - Options de financement
- **TypeFrais** - Catégories de frais

---

## 🔧 Services Métier

### 1. ClientService
Gère la création, mise à jour et récupération des clients.

**Méthodes Principales:**
- `createClient(Client client)` - Créer un nouveau client
- `getClientById(Long id)` - Récupérer un client par ID
- `getClientByEmail(String email)` - Récupérer un client par email
- `updateClient(Long id, Client client)` - Mettre à jour un client
- `deleteClient(Long id)` - Supprimer un client
- `existsByEmail(String email)` - Vérifier existence par email

### 2. DemandeService
Orchestre le workflow de financement en 7 phases.

**Méthodes Principales:**
- `createDemande(CreateDemandeRequestDTO request)` - Créer une demande
- `simulateFinancement(SimulationRequestDTO simulationRequest)` - Simulation de financement
- `confirmerDemande(Long demandeId)` - Confirmer une demande
- `updateStatutDemande(Long demandeId, StatutDemande nouveauStatut)` - Mettre à jour statut
- `passerEnAnalyse(Long demandeId)` - Passer en analyse
- `prendreDecisionFinale(Long demandeId, StatutDemande decision)` - Décision finale
- `calculerMontantFinancable(Double prixVehicule, Integer typeVehicule)` - Calcul montant finançable
- `calculerScoring(Demande demande)` - Calculer scoring

### 3. DocumentService
Gère l'upload, la vérification de complétude et la validation/refus des documents.

**Méthodes Principales:**
- `uploadDocument(DocumentUploadDTO documentUploadDTO)` - Télécharger document
- `validerDocument(Long documentId, String commentaire)` - Valider document
- `refuserDocument(Long documentId, String commentaire)` - Refuser document
- `verifierCompletudeDocuments(Long demandeId)` - Vérifier complétude
- `getDocumentsManquants(Long demandeId)` - Obtenir documents manquants
- `genererChecklistDocuments(Long clientId, Integer typeVehicule)` - Générer checklist

### 4. NotificationService
Gère la création et l'envoi automatique des notifications.

**Méthodes Principales:**
- `envoyerNotification(Long clientId, Long demandeId, String contenu, String sujet)` - Envoyer notification
- `envoyerNotificationChangementStatut(...)` - Notification changement statut
- `marquerCommeLue(Long notificationId)` - Marquer comme lue
- `getNotificationsByClientId(Long clientId)` - Notifications par client

### 6. EmployeService
Gère les employés de la banque.

**Méthodes Principales:**
- `registerEmploye(EmployeRegisterDTO dto)` - Inscrire un employé
- `loginEmploye(EmployeLoginRequestDTO dto)` - Connecter un employé
- `findByEmail(String email)` - Trouver par email

### 7. PasswordResetService
Gère la réinitialisation des mots de passe.

**Méthodes Principales:**
- `forgotPassword(ForgotPasswordRequestDTO dto)` - Demander reset
- `resetPassword(ResetPasswordRequestDTO dto)` - Réinitialiser

---

## 📂 Repositories

Interfaces Spring Data JPA pour chaque entité avec méthodes de requêtage personnalisées:

- **ClientRepository** - Recherche par email, statut, type, nom
- **DemandeRepository** - Recherche par client, statut, scoring, type, dates
- **DocumentRepository** - Recherche par demande, statut, type document
- **TypeDocumentRepository** - Recherche par type client
- **TypeClientRepository** - Recherche par libelle
- **NotificationRepository** - Recherche par client, statut de lecture
- **FraisRepository** - Recherche par demande, type de frais
- **AssuranceRepository** - Recherche par demande
- **EmployeRepository** - Recherche par email
- **PasswordResetTokenRepository** - Recherche par token

---

## 📦 DTOs (Data Transfer Objects)

### Authentification
- **LoginRequestDTO** - Requête de connexion
- **AuthResponseDTO** - Réponse d'authentification
- **RefreshTokenRequestDTO** - Rafraîchissement token
- **EmployeLoginRequestDTO** - Login employé
- **EmployeRegisterDTO** - Inscription employé

### Client
- **ClientRegisterDTO** - Inscription client
- **ClientRegisterResponseDTO** - Réponse inscription

### Simulation & Demande
- **SimulationRequestDTO** - Requête simulation
- **SimulationResponseDTO** - Réponse simulation
- **CreateDemandeRequestDTO** - Création demande
- **DemandeResponseDTO** - Réponse demande

### Documents
- **DocumentUploadDTO** - Upload document
- **DocumentResponseDTO** - Réponse document

### Dashboard
- **DashboardStatsDTO** - Statistiques tableau de bord
- **DashboardDemandeDTO** - Demandes pour dashboard
- **DashboardDocumentDTO** - Documents pour dashboard
- **AnalyseFinanciereDTO** - Analyse financière
- **DecisionFinaleDTO** - Décision finale

### OTP & Sécurité
- **OtpRequestDTO** - Requête OTP
- **OtpResponseDTO** - Réponse OTP
- **ForgotPasswordRequestDTO** - Demande reset mot de passe
- **ResetPasswordRequestDTO** - Réinitialisation mot de passe

---

## 🔐 Module OTP

### Vue d'ensemble

Module d'authentification OTP (One-Time Password) pour vérification par email lors de la création d'une demande de financement.

### Endpoints OTP

#### 1. Envoyer un code OTP
```http
POST /api/otp/send
Content-Type: application/json

{
  "email": "client@email.com"
}

Response (200):
{
  "success": true,
  "message": "Code OTP envoyé avec succès à client@email.com",
  "otpValide": false
}
```

#### 2. Vérifier un code OTP
```http
POST /api/otp/verify
Content-Type: application/json

{
  "email": "client@email.com",
  "code": "123456"
}

Response (200):
{
  "success": true,
  "message": "Code OTP valide avec succès",
  "otpValide": true
}
```

### Règles de Sécurité OTP

#### 1. Rate Limiting (Anti-Abus)
- **Maximum 3 OTP** par email
- **Période :** 10 minutes glissantes
- **Sanction :** Erreur 429 (Too Many Requests)

#### 2. Validité du Code
- **Durée de vie :** 5 minutes
- **Format :** 6 chiffres 
- **Usage unique :** Le code est marqué comme utilisé après validation

#### 3. Nettoyage Automatique
- Les OTP expirés sont automatiquement supprimés
- Seuls les OTP récents (< 1 jour) sont conservés

---

## 📊 Règles Métier

### Calcul du Montant Finançable
- **Véhicule ≤ 4CV:** 80% du prix
- **Véhicule 5-8CV:** 60% du prix
- **Véhicule ≥ 9CV:** 30% du prix

### Taux d'Endettement
```
Taux = (Mensualité + Autres crédits) / Revenu Brut
Limite: 45% maximum
```

### Scoring
Basé sur:
- Revenu brut
- Taux d'endettement
- Apport personnel
- Type de véhicule

---

## 🔑 Headers Requis

### Pour les routes protégées
```
Authorization: Bearer {jwt_token}
Content-Type: application/json
```

### CORS
Les origines suivantes sont autorisées:
- `http://localhost:3000`
- `http://localhost:4200`
- `http://localhost:8080`
- `*` (toutes origines)

---

## 📋 Codes HTTP de Réponse

| Code | Signification | Exemple |
|------|---------------|---------|
| 200  | Succès        | Données retournées |
| 201  | Créé          | Ressource créée |
| 400  | Requête invalide | Erreur de validation |
| 401  | Non authentifié | Token manquant ou invalide |
| 403  | Accès refusé  | Permissions insuffisantes |
| 404  | Non trouvé    | Ressource inexistante |
| 409  | Conflit       | Email déjà utilisé |
| 500  | Erreur serveur | Exception interne |

---

## 🚀 Guide de Démarrage

### 1. Configurer la base de données
```sql
CREATE DATABASE tamouili_db;
```

### 2. Modifier application.properties
Modifier `src/main/resources/application.properties` avec vos identifiants MySQL et configuration email.

### 3. Lancer l'application
```bash
./mvnw spring-boot:run
```

### 4. Tester l'API
- Swagger UI: `http://localhost:8080/swagger-ui.html` (si configuré)
- Ou utiliser Postman/cURL

---

## 🧪 Exemples de Requêtes

### 1. Inscription complète avec OTP
```bash
# Étape 1: Envoyer OTP
curl -X POST http://localhost:8080/api/otp/send \
  -H "Content-Type: application/json" \
  -d '{"email":"client@example.com"}'

# Étape 2: Inscrire client
curl -X POST http://localhost:8080/api/client/register \
  -H "Content-Type: application/json" \
  -d '{
    "nom": "Dupont",
    "prenom": "Jean",
    "email": "client@example.com",
    "telephone": "0612345678",
    "motDePasse": "password123",
    "dateNaissance": "1990-05-15",
    "adresse": "Paris",
    "idTypeClient": 1,
    "otpCode": "123456"
  }'
```

### 2. Connexion et utilisation
```bash
# Connexion
curl -X POST http://localhost:8080/api/auth/login \
  -H "Content-Type: application/json" \
  -d '{
    "email": "client@example.com",
    "motDePasse": "password123"
  }'

# Récupérer mes demandes (avec token)
curl -X GET http://localhost:8080/api/demandes/my-demandes \
  -H "Authorization: Bearer {token}"
```

### 3. Simulation de financement
```bash
curl -X POST http://localhost:8080/api/demandes/simulate \
  -H "Content-Type: application/json" \
  -d '{
    "typeFinancement": "VOITURE_NEUVE",
    "prixVehicule": 200000,
    "apport": 40000,
    "revenuBrut": 8000,
    "dureeRemboursement": 60
  }'
```

---

## 🔄 Workflow Complet

```
1. Simulation → POST /api/demandes/simulate
2. Inscription → POST /api/client/register (avec OTP)
3. Connexion → POST /api/auth/login
4. Création demande → POST /api/demandes
5. Upload documents → POST /api/documents/upload
6. Confirmation → PUT /api/demandes/{id}/confirm
7. Validation documents (employé) → PUT /api/documents/{id}/validate
8. Analyse financière → PUT /api/demandes/{id}/analyse
9. Décision finale → PUT /api/demandes/{id}/decision
10. Notification → GET /api/notifications/my-notifications
```

---

## ✅ Fonctionnalités Implémentées

### Authentification & Sécurité
- [x] JWT complet (génération, validation, refresh)
- [x] Filtre d'authentification
- [x] UserDetailsService personnalisé
- [x] Gestion des rôles (ROLE_CLIENT, ROLE_EMPLOYE)
- [x] Routes publiques/protégées
- [x] Inscription employé avec validation email bancaire
- [x] Réinitialisation mot de passe

### Gestion des Clients
- [x] Inscription avec OTP
- [x] Vérification email
- [x] Connexion avec JWT
- [x] Rafraîchissement token

### Workflow de Financement
- [x] Simulation de financement
- [x] Création de demande
- [x] Confirmation de demande
- [x] Passage en analyse
- [x] Décision finale
- [x] Annulation

### Gestion des Documents
- [x] Upload de documents
- [x] Validation/refus par employé
- [x] Vérification de complétude
- [x] Liste des documents manquants

### Notifications
- [x] Notifications automatiques
- [x] Marquer comme lue
- [x] Compter non lues
- [x] Notifications par événement

### Tableau de Bord
- [x] Statistiques générales
- [x] Liste des demandes
- [x] Documents à valider
- [x] Analyse financière détaillée
- [x] Filtrage par statut

### Exception Handling
- [x] Gestionnaire global
- [x] Réponses HTTP structurées
- [x] Messages d'erreur clairs

---

## 📦 Dépendances Principales

- Spring Boot 4.0.3
- Spring Security + JWT (io.jsonwebtoken)
- Spring Data JPA
- MySQL Connector
- Lombok
- Spring Mail (pour OTP)
- Spring Validation

---

## 📝 Notes Importantes

1. **OTP:** Le code OTP expire après 5 minutes
2. **JWT:** 
   - Token d'accès: valide 24h
   - Refresh token: valide 7 jours
3. **Documents:** Taille maximale 10MB par fichier
4. **Rate Limiting:** Maximum 3 OTPs par email toutes les 10 minutes
5. **Workflow:** Les transitions de statut suivent des règles métier strictes
6. **Employés:** Seuls les emails `@banquezitouna.com` sont acceptés

---

## 🏁 Conclusion

L'implémentation backend complète du système Tamouili est maintenant **opérationnelle**. Tous les controllers nécessaires pour couvrir le workflow métier en 7 phases ont été créés, ainsi qu'une configuration Spring Security complète avec authentification JWT.

Le système est prêt pour:
- ✅ L'inscription et l'authentification des clients
- ✅ La simulation et création de demandes
- ✅ La gestion complète des documents
- ✅ Le workflow de validation et d'analyse
- ✅ La prise de décision finale
- ✅ La gestion des notifications 
- ✅ L'administration via tableau de bord
- ✅ La gestion des employés de la banque

---

**Dernière Mise à Jour:** Mars 2026  
**Version:** 1.0  
**Statut:** ✅ Projet opérationnel et fonctionnel
