import React, { useState, useEffect } from 'react';
import { useNavigate } from 'react-router-dom';
import { useTranslation } from 'react-i18next';
import { useAuth } from '../context/AuthContext';
import simulationService from '../services/simulationService';
import demandeService from '../services/demandeService';
import typeDocumentService from '../services/typeDocumentService';
import clientService from '../services/clientService';
import Header from '../components/Header.jsx';
import Sidebar from '../components/Sidebar.jsx';
import Footer from '../components/Footer.jsx';
import './AjoutDemande.css';

const AjoutDemande = () => {
  const navigate = useNavigate();
  const { t, i18n } = useTranslation();
  const { user, isAuthenticated } = useAuth();
  const [isRTL, setIsRTL] = useState(i18n.language === 'ar');
  const [isSidebarOpen, setIsSidebarOpen] = useState(false);

  // Form state - Vehicle Information
  const [vehicleInfo, setVehicleInfo] = useState({
    typeFinancement: 'VOITURE_NEUVE',
    puissanceFiscale: '4',
    prixVehicule: ''
  });

  // Form state - Financing Information
  const [financingInfo, setFinancingInfo] = useState({
    apport: '',
    revenuBrut: '',
    mensualiteAutresFinancements: '0',
    dureeRemboursement: ''
  });

  // Client profile loaded from backend (cin, statutProfessionnel, secteurTravail)
  const [clientProfile, setClientProfile] = useState(null);
  const [profileLoading, setProfileLoading] = useState(true);
  const [profileError, setProfileError] = useState('');

  const [simulationResult, setSimulationResult] = useState(null);
  const [loading, setLoading] = useState(false);
  const [isSubmitting, setIsSubmitting] = useState(false); // garde anti-double-soumission
  const [error, setError] = useState('');
  const [apportMinimum, setApportMinimum] = useState(0);
  const [demandeId, setDemandeId] = useState(null);
  const [uploadedDocuments, setUploadedDocuments] = useState({});
  const [currentStep, setCurrentStep] = useState(0);
  const [uploadingDocuments, setUploadingDocuments] = useState({});
  const [stepValidation, setStepValidation] = useState({});
  const [documentTypes, setDocumentTypes] = useState([]);
  const [loadingDocuments, setLoadingDocuments] = useState(false);

  const isfr = i18n.language === 'fr';

  // Ce flag indique que la simulation est utilisée dans le workflow d'ajout de demande.
  // Il permet de masquer le bloc scoring/éligibilité qui n'est pas pertinent dans ce contexte.
  // Dans Simulation.jsx (simulation simple), ce flag n'existe pas → le bloc reste affiché.
  const isInAjoutDemande = true;

  // Define the application phase: 'simulation' | 'results' | 'documents'
  const [applicationPhase, setApplicationPhase] = useState('simulation');

  useEffect(() => {
    setIsRTL(i18n.language === 'ar');
    
    // Redirect if not authenticated
    if (!isAuthenticated) {
      navigate('/login', { state: { from: '/ajout-demande' } });
      return;
    }

    // Load client profile (cin, statutProfessionnel, secteurTravail)
    clientService.getProfile()
      .then(p => setClientProfile(p))
      .catch(() => setProfileError(
        isfr
          ? 'Impossible de charger votre profil. Veuillez compléter votre profil avant de soumettre une demande.'
          : 'تعذّر تحميل ملفك الشخصي. يرجى إكمال ملفك الشخصي قبل تقديم الطلب.'
      ))
      .finally(() => setProfileLoading(false));

    // Load saved form data from localStorage
    const savedVehicleInfo = localStorage.getItem('vehicleInfo');
    const savedFinancingInfo = localStorage.getItem('financingInfo');
    
    if (savedVehicleInfo) {
      try {
        setVehicleInfo(JSON.parse(savedVehicleInfo));
      } catch (e) {
        console.error('Error loading saved vehicle info:', e);
      }
    }
    
    if (savedFinancingInfo) {
      try {
        setFinancingInfo(JSON.parse(savedFinancingInfo));
      } catch (e) {
        console.error('Error loading saved financing info:', e);
      }
    }
  }, [i18n.language, isAuthenticated, navigate]);

  // Fetch document types from backend when entering document phase.
  // Les dépendances incluent le profil complet pour que la liste soit
  // recalculée si le profil change (ne devrait pas arriver en pratique
  // car le profil est figé avant d'entrer en phase documents).
  useEffect(() => {
    if (applicationPhase === 'documents') {
      fetchDocumentTypes();
    }
  }, [
    applicationPhase,
    vehicleInfo.typeFinancement,
    clientProfile,
    financingInfo.mensualiteAutresFinancements
  ]);

  const fetchDocumentTypes = async () => {
    setLoadingDocuments(true);
    try {
      // Utiliser les données du profil client (priorité) ou des valeurs par défaut
      const statutProfessionnel = clientProfile?.statutProfessionnel || 'NON_GERANT';
      const secteurTravail      = clientProfile?.secteurTravail      || 'PRIVE';

      const typeDocs = await typeDocumentService.getRequiredDocuments({
        isGerant: statutProfessionnel === 'GERANT',
        secteur: secteurTravail,
        typeVehicule: vehicleInfo.typeFinancement || 'VOITURE_NEUVE',
        mensualiteAutresFinancements: parseFloat(financingInfo.mensualiteAutresFinancements) || 0
      });

      const grouped = typeDocumentService.groupByCategory(
        typeDocs,
        vehicleInfo.typeFinancement || 'VOITURE_NEUVE'
      );
      setDocumentTypes(grouped);
    } catch (err) {
      console.error('❌ Error fetching document types:', err);
      setError(isfr
        ? 'Erreur lors du chargement des types de documents'
        : 'خطأ أثناء تحميل أنواع الوثائق'
      );
    } finally {
      setLoadingDocuments(false);
    }
  };

  // Save form data to localStorage whenever it changes
  useEffect(() => {
    localStorage.setItem('vehicleInfo', JSON.stringify(vehicleInfo));
  }, [vehicleInfo]);

  useEffect(() => {
    localStorage.setItem('financingInfo', JSON.stringify(financingInfo));
  }, [financingInfo]);

  // Calculate minimum apport based on puissance fiscale
  useEffect(() => {
    if (vehicleInfo.prixVehicule) {
      const parsed = parseFloat(vehicleInfo.prixVehicule);
      const cv = parseInt(vehicleInfo.puissanceFiscale, 10);
      
      if (!isNaN(parsed) && !isNaN(cv)) {
        let apportPercentage = 0.20;
        
        if (cv >= 5 && cv <= 8) {
          apportPercentage = 0.40;
        } else if (cv >= 9) {
          apportPercentage = 0.70;
        }
        
        setApportMinimum((parsed * apportPercentage).toFixed(2));
      }
    }
  }, [vehicleInfo.prixVehicule, vehicleInfo.puissanceFiscale]);

  const handleVehicleChange = (e) => {
    const { name, value } = e.target;
    setVehicleInfo(prev => ({
      ...prev,
      [name]: value
    }));
  };

  const handleFinancingChange = (e) => {
    const { name, value } = e.target;
    setFinancingInfo(prev => ({
      ...prev,
      [name]: value
    }));
  };

  const handleSimulate = async (e) => {
    e.preventDefault();
    setError('');
    setSimulationResult(null);

    // Validation
    if (!vehicleInfo.prixVehicule || parseFloat(vehicleInfo.prixVehicule) <= 0) {
      setError(isfr ? 'Veuillez entrer un prix valide' : 'الرجاء إدخال سعر صحيح');
      return;
    }

    const apportMin = parseFloat(apportMinimum);
    const apport = financingInfo.apport ? parseFloat(financingInfo.apport) : 0;
    
    if (apport < apportMin) {
      const cv = parseInt(vehicleInfo.puissanceFiscale, 10);
      let percentage = 20;
      if (cv >= 5 && cv <= 8) percentage = 40;
      else if (cv >= 9) percentage = 70;
      
      setError(isfr 
        ? `L'apport doit être au moins ${apportMin.toFixed(2)} DT (${percentage}%)` 
        : `التمويل الذاتي يجب أن يكون على الأقل ${apportMin.toFixed(2)} دينار (${percentage}٪)`
      );
      return;
    }

    if (!financingInfo.revenuBrut || parseFloat(financingInfo.revenuBrut) < 450) {
      setError(isfr ? 'Le revenu brut doit être au moins 450 DT' : 'الدخل الخام يجب أن يكون على الأقل 450 دينار');
      return;
    }

    if (!financingInfo.dureeRemboursement) {
      setError(isfr ? 'Veuillez sélectionner une durée' : 'الرجاء اختيار المدة');
      return;
    }

    setLoading(true);

    try {
      const requestData = {
        puissanceFiscale: parseInt(vehicleInfo.puissanceFiscale, 10),
        typeFinancement: vehicleInfo.typeFinancement,
        prixVehicule: parseFloat(vehicleInfo.prixVehicule),
        apport: apport,
        revenuBrut: parseFloat(financingInfo.revenuBrut),
        mensualiteAutresFinancements: parseFloat(financingInfo.mensualiteAutresFinancements) || 0,
        dureeRemboursement: parseInt(financingInfo.dureeRemboursement, 10)
      };

      const result = await simulationService.simulateFinancement(requestData);
      setSimulationResult(result);
    } catch (err) {
      console.error('Simulation error:', err);
      setError(isfr 
        ? 'Une erreur est survenue lors de la simulation' 
        : 'حدث خطأ أثناء المحاكاة'
      );
    } finally {
      setLoading(false);
    }
  };

  const handleAnnuler = () => {
    const confirmMessage = isfr 
      ? 'Êtes-vous sûr de vouloir annuler? Toutes les données non sauvegardées seront perdues.'
      : 'هل أنت متأكد من الإلغاء؟ سيتم فقدان جميع البيانات غير المحفوظة.';
    
    if (window.confirm(confirmMessage)) {
      navigate('/');
    }
  };

  // Download template PDF
  const handleDownloadTemplate = () => {
    const pdfUrl = '/documents/check-list-financement-auto_0.pdf';
    const link = document.createElement('a');
    link.href = pdfUrl;
    link.download = 'check-list-financement-auto_0.pdf';
    link.target = '_blank';
    document.body.appendChild(link);
    link.click();
    document.body.removeChild(link);
    
    console.log('✅ Template PDF downloaded: check-list-financement-auto_0.pdf');
  };

  // Print specific document (for "Demande de financement signée")
  const handlePrintDocument = () => {
    const pdfUrl = '/documents/check-list-financement-auto_0.pdf';
    window.open(pdfUrl, '_blank');
    console.log('📄 Print document opened:', pdfUrl);
  };

  const handleContinuerVersDocuments = () => {
    // Juste passer à la phase documents — PAS de création en DB
    if (!simulationResult) {
      setError(isfr
        ? 'Veuillez d\'abord effectuer une simulation'
        : 'الرجاء إجراء المحاكاة أولاً');
      return;
    }
    setApplicationPhase('documents');
    setCurrentStep(0);
    setError('');
    console.log('✅ Passage à la phase documents (sans création en DB)');
  };

  const handleSubmitDemande = async () => {
    // ── Garde anti-double-soumission ──────────────────────────────────────
    // isSubmitting bloque tout re-clic pendant qu'une soumission est en cours.
    // Même après une erreur, le flag est remis à false pour permettre une
    // nouvelle tentative — mais une soumission réussie navigue vers le dashboard,
    // rendant toute re-soumission impossible.
    if (isSubmitting) {
      console.warn('⚠️ Soumission déjà en cours — ignorée');
      return;
    }

    setError('');

    if (!simulationResult) {
      setError(isfr
        ? 'Veuillez d\'abord effectuer une simulation'
        : 'الرجاء إجراء المحاكاة أولاً');
      return;
    }

    if (!validateAllDocumentsUploaded()) {
      // validateAllDocumentsUploaded() a déjà appelé setError() avec la liste des docs manquants.
      // On ajoute un log pour faciliter le debug si les clés ne correspondent pas.
      console.debug('[debug] uploadedDocuments keys:', Object.keys(uploadedDocuments));
      console.debug('[debug] required docs ids:', documentTypes
        .flatMap(cat => cat.documents.filter(d => d.required))
        .map(d => ({ id: d.id, name: d.name, type: typeof d.id }))
      );
      return;
    }

    // Validation CIN — depuis le profil client
    const cinValue = clientProfile?.cin;
    if (!cinValue || !/^\d{8}$/.test(cinValue)) {
      setError(isfr
        ? 'Votre CIN est manquant ou invalide. Veuillez mettre à jour votre profil.'
        : 'رقم بطاقة هويتك مفقود أو غير صحيح. يرجى تحديث ملفك الشخصي.');
      return;
    }

    // Activer le verrou AVANT tout appel réseau
    setIsSubmitting(true);
    setLoading(true);

    try {
      // ── Construction du payload JSON ──────────────────────────────────────
      // Appel POST /api/demandes/submit avec Content-Type: application/json
      // → même pattern que tous les autres appels du projet
      // → Spring Security lit le header Authorization sans problème
      // → transaction @Transactional côté backend : si quoi que ce soit échoue,
      //   rien n'est persisté en base.
      const allDocs = documentTypes.flatMap(cat => cat.documents || []);
      const documents = allDocs
        .filter(doc => uploadedDocuments[String(doc.id)])
        .map(doc => ({
          typeDocumentId: doc.id,
          fileName: uploadedDocuments[String(doc.id)].fileName
        }));

      const payload = {
        clientId:             user.id,
        cin:                  clientProfile?.cin,
        typeFinancement:      vehicleInfo.typeFinancement,
        prixVehicule:         parseFloat(vehicleInfo.prixVehicule),
        apport:               parseFloat(financingInfo.apport),
        revenuBrut:           parseFloat(financingInfo.revenuBrut),
        dureeRemboursement:   parseInt(financingInfo.dureeRemboursement, 10),
        montantFinance:       parseFloat(simulationResult.montantFinance),
        mensualiteEstimee:    parseFloat(simulationResult.mensualiteEstimee),
        tauxEndettement:      parseFloat(simulationResult.tauxEndettement),
        scoring:              simulationResult.scoring,
        coutTotalIndicatif:   parseFloat(simulationResult.coutTotalIndicatif),
        puissanceFiscale:     parseInt(vehicleInfo.puissanceFiscale, 10),
        typeVehicule:         vehicleInfo.typeFinancement,
        statutProfessionnel:  clientProfile?.statutProfessionnel || 'NON_GERANT',
        secteurTravail:       clientProfile?.secteurTravail      || 'PRIVE',
        totalPrixAcquisition: parseFloat(vehicleInfo.prixVehicule),
        apportPropre:         parseFloat(financingInfo.apport),
        revenuMensuel:        parseFloat(financingInfo.revenuBrut),
        mensualiteAutres:     parseFloat(financingInfo.mensualiteAutresFinancements) || 0,
        dureeAnnees:          parseInt(financingInfo.dureeRemboursement, 10),
        mensualite:           parseFloat(simulationResult.mensualiteEstimee),
        fraisDossier:         parseFloat(simulationResult.fraisEtudeDossier || 0),
        documents
      };

      const data = await demandeService.submitDemande(payload);

      if (!data.success) {
        throw new Error(data.message || 'Erreur lors de la soumission');
      }

      console.log('✅ Demande créée avec ID:', data.idDemande, '— statut:', data.statut);

      // Nettoyage localStorage
      localStorage.removeItem('vehicleInfo');
      localStorage.removeItem('financingInfo');

      alert(isfr
        ? 'Votre demande a été ajoutée avec succès ! Vous serez notifier prochainement.'
        : 'تمت إضافة طلبك بنجاح! سيتم الاتصال بك قريبًا.');

      navigate('/dashboard-client');

    } catch (err) {
      console.error('❌ Erreur lors de la soumission:', err);

      // Distinguer erreur réseau (backend injoignable) et erreur métier (400/403/500)
      let message;
      if (err.code === 'ERR_NETWORK' || err.message === 'Network Error') {
        message = isfr
          ? 'Le serveur est injoignable. Vérifiez que le backend est démarré sur le port 8080.'
          : 'الخادم غير متاح. تحقق من تشغيل الخادم على المنفذ 8080.';
      } else {
        message = err.response?.data?.message || err.message || 'Erreur inconnue';
      }

      setError(isfr
        ? `Erreur lors de la soumission: ${message}`
        : `خطأ أثناء إرسال الطلب: ${message}`
      );
      // Libérer le verrou pour permettre une nouvelle tentative
      setIsSubmitting(false);
    } finally {
      setLoading(false);
      // Note : isSubmitting reste true en cas de succès car on navigue
      // immédiatement — pas besoin de le remettre à false.
    }
  };

  const handleDocumentUpload = async (documentType, file) => {
    // Validate file exists
    if (!file) {
      setError(isfr ? 'Aucun fichier sélectionné' : 'لم يتم اختيار ملف');
      return false;
    }

    // Validate file before upload
    if (!validateFile(file)) {
      return false;
    }

    // Validate typeDocumentId exists
    if (!documentType.id) {
      setError(isfr ? 'Erreur: type de document manquant' : 'خطأ: نوع الوثيقة مفقود');
      return false;
    }

    try {
      console.log('📁 Stockage local du document:', documentType.name, file.name);

      // Stocker le fichier localement — l'upload backend se fait à la soumission finale
      setUploadedDocuments(prev => ({
        ...prev,
        [documentType.id]: {
          fileName: file.name,
          fileSize: file.size,
          uploadedAt: new Date(),
          fileUrl: URL.createObjectURL(file),
          file: file, // Fichier conservé pour l'upload final
          documentId: null
        }
      }));

      console.log('✅ Document stocké localement:', documentType.name);
      setError('');
      return true;
    } catch (err) {
      console.error('❌ Erreur stockage document:', err);
      setError(isfr
        ? `Erreur lors de la sélection de ${documentType.name}`
        : `خطأ أثناء اختيار ${documentType.name}`
      );
      return false;
    }
  };

  const handleDocumentDelete = async (documentType) => {
    const uploaded = uploadedDocuments[documentType.id];
    if (!uploaded) {
      console.error('❌ No document found to delete');
      return;
    }

    try {
      console.log('🗑️ Deleting document:', documentType.name);
      
      // TODO: Once backend has delete endpoint with document ID, use it
      // For now, we'll just remove from local state
      // await demandeService.deleteDocument(uploaded.documentId);
      
      setUploadedDocuments(prev => {
        const updated = { ...prev };
        // Revoke object URL to free memory
        if (updated[documentType.id]?.fileUrl) {
          URL.revokeObjectURL(updated[documentType.id].fileUrl);
        }
        delete updated[documentType.id];
        return updated;
      });

      console.log('✅ Document deleted successfully');
      setError(''); // Clear any errors
    } catch (err) {
      console.error('❌ Error deleting document:', err);
      setError(isfr 
        ? 'Erreur lors de la suppression du document' 
        : 'خطأ أثناء حذف الوثيقة'
      );
    }
  };

  const handleViewDocument = (documentType) => {
    const uploaded = uploadedDocuments[documentType.id];
    if (uploaded && uploaded.fileUrl) {
      // Open document in new tab
      window.open(uploaded.fileUrl, '_blank');
    } else {
      console.error('❌ No document found to view');
    }
  };

  // Validate all required documents are uploaded
  const validateAllDocumentsUploaded = () => {
    const allRequiredDocs = documentTypes.flatMap(cat => 
      cat.documents.filter(doc => doc.required)
    );

    // Comparaison robuste : convertir les clés en string pour éviter
    // tout problème de type number vs string dans les clés d'objet JS.
    const uploadedKeys = new Set(Object.keys(uploadedDocuments).map(String));
    const missingDocs = allRequiredDocs.filter(doc => !uploadedKeys.has(String(doc.id)));

    if (missingDocs.length > 0) {
      const missingNames = missingDocs.map(doc => doc.name).join(', ');
      setError(isfr 
        ? `Documents manquants: ${missingNames}` 
        : `الوثائق المفقودة: ${missingNames}`
      );
      return false;
    }

    return true;
  };

  // Validate current step - check if all required documents in current step are uploaded
  const validateCurrentStep = () => {
    const currentCategory = documentTypes[currentStep];
    if (!currentCategory) {
      return false;
    }

    const requiredDocs = currentCategory.documents.filter(doc => doc.required);
    const uploadedKeys = new Set(Object.keys(uploadedDocuments).map(String));
    const missingDocs = requiredDocs.filter(doc => !uploadedKeys.has(String(doc.id)));

    if (missingDocs.length > 0) {
      const missingNames = missingDocs.map(doc => doc.name).join(', ');
      setError(isfr 
        ? `Document requis manquant: ${missingNames}` 
        : `مستند مطلوب مفقود: ${missingNames}`
      );
      return false;
    }

    // Mark step as validated
    setStepValidation(prev => ({
      ...prev,
      [currentStep]: true
    }));

    return true;
  };

  // Check if current step is complete
  const isCurrentStepComplete = () => {
    const currentCategory = documentTypes[currentStep];
    if (!currentCategory) {
      return false;
    }

    const requiredDocs = currentCategory.documents.filter(doc => doc.required);
    const uploadedKeys = new Set(Object.keys(uploadedDocuments).map(String));
    return requiredDocs.every(doc => uploadedKeys.has(String(doc.id)));
  };

  // Check if all steps are complete
  const areAllStepsComplete = () => {
    const allRequiredDocs = documentTypes.flatMap(cat => 
      cat.documents.filter(doc => doc.required)
    );
    const uploadedKeys = new Set(Object.keys(uploadedDocuments).map(String));
    return allRequiredDocs.every(doc => uploadedKeys.has(String(doc.id)));
  };

  // Navigate to next step with validation
  const goToNextStep = () => {
    setError('');
    
    // Validate current step
    if (!validateCurrentStep()) {
      return;
    }

    // Move to next step
    if (currentStep < documentTypes.length - 1) {
      setCurrentStep(prev => prev + 1);
      window.scrollTo({ top: 0, behavior: 'smooth' });
    }
  };

  // Navigate to previous step
  const goToPreviousStep = () => {
    setError('');
    if (currentStep > 0) {
      setCurrentStep(prev => prev - 1);
      window.scrollTo({ top: 0, behavior: 'smooth' });
    }
  };

  // File validation helper
  const validateFile = (file) => {
    const maxSize = 5 * 1024 * 1024; // 5MB
    const allowedTypes = ['application/pdf', 'image/jpeg', 'image/jpg', 'image/png'];
    const allowedExtensions = ['.pdf', '.jpg', '.jpeg', '.png'];

    // Check file size
    if (file.size > maxSize) {
      setError(isfr 
        ? `Le fichier est trop volumineux. Taille maximum: 5MB` 
        : `الملف كبير جدًا. الحد الأقصى: 5 ميقابايت`
      );
      return false;
    }

    // Check file type
    if (!allowedTypes.includes(file.type)) {
      setError(isfr 
        ? `Type de fichier non supporté. Formats acceptés: PDF, JPG, PNG` 
        : `نوع الملف غير مدعوم. الصيغ المقبولة: PDF, JPG, PNG`
      );
      return false;
    }

    // Check file extension
    const extension = '.' + file.name.split('.').pop().toLowerCase();
    if (!allowedExtensions.includes(extension)) {
      setError(isfr 
        ? `Extension de fichier non supportée. Extensions acceptées: .pdf, .jpg, .png` 
        : `امتداد الملف غير مدعوم. الامتدادات المقبولة: .pdf, .jpg, .png`
      );
      return false;
    }

    return true;
  };

  // Get available duration options based on vehicle type
  const getDurationOptions = () => {
    const maxDuree = vehicleInfo.typeFinancement === 'VOITURE_NEUVE' ? 7 : 5;
    const options = [];
    for (let i = 1; i <= maxDuree; i++) {
      options.push(i);
    }
    return options;
  };

  return (
    <div className={`ajout-demande-page ${isRTL ? 'rtl' : ''}`}>
      <Header 
        onMenuClick={() => setIsSidebarOpen(true)}
        isRTL={isRTL}
      />

      <Sidebar 
        isOpen={isSidebarOpen}
        onClose={() => setIsSidebarOpen(false)}
      />

      <main className="main-content">
        <div className="ajout-demande-container">
          {/* Header Section */}
          <div className="page-header">
            <h1>{isfr ? 'Créer une demande de financement' : 'إنشاء طلب تمويل'}</h1>
            {user && (
              <p className="welcome-message">
                {isfr 
                  ? `Bienvenue Mr/Mme ${user.nom} ${user.prenom} chez Banque Zitouna`
                  : `مرحبا ${user.nom} ${user.prenom} في مصرف الزيتونة`
                }
              </p>
            )}
          </div>

          {error && (
            <div className="error-message">
              {error}
            </div>
          )}

          {/* Show form if no simulation, results if simulated but not submitted, documents if submitted */}
          {!simulationResult && (
            <form onSubmit={handleSimulate} className="demande-form">
              {/* Formulaire 1: Informations Véhicule */}
              <div className="form-section">
                <h2>{isfr ? 'Informations du véhicule' : 'معلومات السيارة'}</h2>
                
                <div className="form-group">
                  <label>{isfr ? 'Type de véhicule *' : 'نوع السيارة *'}</label>
                  <select 
                    className="form-control" 
                    name="typeFinancement" 
                    value={vehicleInfo.typeFinancement} 
                    onChange={handleVehicleChange}
                    required
                  >
                    <option value="VOITURE_NEUVE">{isfr ? 'Voiture Neuve' : 'سيارة جديدة'}</option>
                    <option value="VOITURE_OCCASION">{isfr ? 'Voiture Occasion' : 'سيارة مستعملة'}</option>
                  </select>
                </div>

                <div className="form-group">
                  <label>{isfr ? 'Puissance fiscale *' : 'القوة الجبائية *'}</label>
                  <select 
                    className="form-control" 
                    name="puissanceFiscale" 
                    value={vehicleInfo.puissanceFiscale} 
                    onChange={handleVehicleChange}
                    required
                  >
                    {[4, 5, 6, 7, 8, 9].map(cv => (
                      <option key={cv} value={cv}>{cv} CV</option>
                    ))}
                  </select>
                </div>

                <div className="form-group">
                  <label>{isfr ? 'Total Prix Acquisition (TPA) *' : 'السعر الجملي للسيارة *'}</label>
                  <input 
                    type="number" 
                    className="form-control" 
                    name="prixVehicule"
                    min="1000"
                    value={vehicleInfo.prixVehicule} 
                    onChange={handleVehicleChange}
                    placeholder={isfr ? 'Ex: 50000' : 'مثال: 50000'}
                    required
                  />
                </div>
              </div>

              {/* Formulaire 2: Informations Financement */}
              <div className="form-section">
                <h2>{isfr ? 'Informations de financement' : 'معلومات التمويل'}</h2>

                {/* Bandeau profil — affiche les données lues depuis le compte client */}
                {profileLoading ? (
                  <div style={{ padding: '10px 14px', background: '#f5f5f5', borderRadius: 8, marginBottom: 16, fontSize: '0.88rem', color: '#888' }}>
                    {isfr ? '⏳ Chargement de votre profil...' : '⏳ جاري تحميل ملفك الشخصي...'}
                  </div>
                ) : profileError ? (
                  <div style={{ padding: '12px 16px', background: '#fff3e0', border: '1px solid #ffb74d', borderRadius: 8, marginBottom: 16, fontSize: '0.88rem', color: '#e65100' }}>
                    ⚠️ {profileError}
                    <a href="/client/profile" style={{ marginLeft: 8, color: '#2e7d32', fontWeight: 700, textDecoration: 'underline' }}>
                      {isfr ? 'Compléter mon profil' : 'إكمال ملفي الشخصي'}
                    </a>
                  </div>
                ) : (
                  <div style={{ padding: '12px 16px', background: '#e8f5e9', border: '1px solid #a5d6a7', borderRadius: 8, marginBottom: 16, fontSize: '0.88rem', color: '#2e7d32' }}>
                    <strong>✓ {isfr ? 'Données de votre profil utilisées :' : 'بيانات ملفك الشخصي المستخدمة :'}</strong>
                    <span style={{ marginLeft: 12, color: '#333' }}>
                      CIN : <strong>{clientProfile?.cin || '—'}</strong>
                      {' · '}
                      {isfr ? 'Statut' : 'الوضع'} : <strong>{clientProfile?.statutProfessionnel === 'GERANT' ? (isfr ? 'Gérant' : 'مسير') : clientProfile?.statutProfessionnel === 'NON_GERANT' ? (isfr ? 'Non gérant' : 'غير مسير') : '—'}</strong>
                      {' · '}
                      {isfr ? 'Secteur' : 'القطاع'} : <strong>{clientProfile?.secteurTravail === 'PRIVE' ? (isfr ? 'Privé' : 'خاص') : clientProfile?.secteurTravail === 'PUBLIC' ? (isfr ? 'Public' : 'عمومي') : '—'}</strong>
                    </span>
                    <a href="/client/profile" style={{ marginLeft: 12, color: '#2e7d32', fontWeight: 600, fontSize: '0.82rem', textDecoration: 'underline' }}>
                      {isfr ? 'Modifier' : 'تعديل'}
                    </a>
                  </div>
                )}
                
                <div className="form-group">
                  <label>{isfr ? 'Apport propre *' : 'التمويل الذاتي *'}</label>
                  <input 
                    type="number" 
                    className="form-control" 
                    name="apport"
                    min={apportMinimum}
                    value={financingInfo.apport} 
                    onChange={handleFinancingChange}
                    placeholder={isfr ? `Ex: ${apportMinimum || 10000}` : `مثال: ${apportMinimum || 10000}`}
                    required
                  />
                  <span className="input-hint">
                    {isfr 
                      ? `Minimum requis: ${apportMinimum} DT` 
                      : `الحد الأدنى المطلوب: ${apportMinimum} دينار`
                    }
                  </span>
                </div>

                <div className="form-group">
                  <label>{isfr ? 'Revenu brut *' : 'الدخل الخام *'}</label>
                  <input 
                    type="number" 
                    className="form-control" 
                    name="revenuBrut"
                    min="450"
                    value={financingInfo.revenuBrut} 
                    onChange={handleFinancingChange}
                    placeholder={isfr ? 'Ex: 2500' : 'مثال: 2500'}
                    required
                  />
                </div>

                <div className="form-group">
                  <label>{isfr ? 'Mensualité autres crédits' : 'أقساط قروض أخرى'}</label>
                  <input 
                    type="number" 
                    className="form-control" 
                    name="mensualiteAutresFinancements"
                    min="0"
                    value={financingInfo.mensualiteAutresFinancements} 
                    onChange={handleFinancingChange}
                    placeholder="0"
                  />
                </div>

                <div className="form-group">
                  <label>{isfr ? 'Durée de remboursement *' : 'مدة الاستخلاص *'}</label>
                  <select 
                    className="form-control" 
                    name="dureeRemboursement" 
                    value={financingInfo.dureeRemboursement} 
                    onChange={handleFinancingChange}
                    required
                  >
                    <option value="">{isfr ? 'Sélectionner...' : 'اختيار...'}</option>
                    {getDurationOptions().map(duree => (
                      <option key={duree} value={duree}>
                        {duree} {duree === 1 ? (isfr ? 'an' : 'سنة') : (isfr ? 'ans' : 'سنوات')}
                      </option>
                    ))}
                  </select>
                  <span className="input-hint">
                    {isfr 
                      ? (vehicleInfo.typeFinancement === 'VOITURE_NEUVE' ? 'Max 7 ans pour voiture neuve' : 'Max 5 ans pour voiture occasion') 
                      : (vehicleInfo.typeFinancement === 'VOITURE_NEUVE' ? 'أقصى حد 7 سنوات للسيارة الجديدة' : 'أقصى حد 5 سنوات للسيارة المستعملة')
                    }
                  </span>
                </div>
              </div>

              {/* Action Buttons */}
              <div className="form-actions">
                <button type="submit" className="btn-primary" disabled={loading}>
                  {loading 
                    ? (isfr ? 'Calcul en cours...' : 'جاري الحساب...') 
                    : (isfr ? 'Simuler' : 'محاكاة')}
                </button>
                <button type="button" className="btn-secondary" onClick={handleAnnuler}>
                  {isfr ? 'Annuler' : 'إلغاء'}
                </button>
              </div>
            </form>
          )}

          {simulationResult && !demandeId && (
            <div className="results-section">
              <h2>{isfr ? 'Résultats de la simulation' : 'نتائج المحاكاة'}</h2>
              
              <div className="simulation-results">
                <div className="result-item">
                  <label>{isfr ? 'Remboursement mensuel' : 'القسط الشهري'}</label>
                  <strong className="highlight">
                    {simulationService.formatCurrency(simulationResult.mensualiteEstimee, i18n.language)}
                  </strong>
                </div>
              
                <div className="result-item">
                  <label>{isfr ? 'Financement sollicité' : 'المبلغ المطلوب'}</label>
                  <strong>
                    {simulationService.formatCurrency(simulationResult.montantFinance, i18n.language)}
                  </strong>
                </div>
              
                <div className="result-item">
                  <label>{isfr ? "Taux d'endettement" : 'نسبة التداين'}</label>
                  <strong>{simulationResult.tauxEndettement?.toFixed(2)}%</strong>
                </div>
              
                <div className="result-item">
                  <label>{isfr ? 'Frais de dossier' : 'مصاريف الملف'}</label>
                  <strong>
                    {simulationService.formatCurrency(simulationResult.fraisEtudeDossier, i18n.language)}
                  </strong>
                </div>
              </div>
              
              {/* Animated Scoring Display — masqué dans le workflow ajout de demande.
                  Le scoring reste calculé et utilisé, mais l'affichage du bloc
                  risque/éligibilité n'est pas pertinent ici : le client a déjà
                  passé la validation et continue vers l'upload des documents. */}
              {!isInAjoutDemande && (
                <div className="scoring-display">
                  <div className="scoring-badge">
                    <span className="scoring-icon">{simulationResult.eligible ? '✓' : '✗'}</span>
                    <div className="scoring-info">
                      <h3 className="scoring-title">
                        {simulationResult.scoring === 'EXCELLENT' && (isfr ? 'Excellent profil' : 'ملف ممتاز')}
                        {simulationResult.scoring === 'BON' && (isfr ? 'Bon profil' : 'ملف جيد')}
                        {simulationResult.scoring === 'MOYEN' && (isfr ? 'Accepté sous conditions' : 'مقبول بشروط')}
                        {simulationResult.scoring === 'RISQUE' && (isfr ? 'Risque élevé' : 'مخاطر عالية')}
                        {simulationResult.scoring === 'REFUSE_AUTOMATIQUE' && (isfr ? 'Refus automatique' : 'مرفوض تلقائياً')}
                      </h3>
                      <p className="scoring-message">
                        {isfr ? "Taux d'endettement" : 'نسبة التداين'}: {simulationResult.tauxEndettement?.toFixed(2)}%
                      </p>
                      <p className="scoring-detail">
                        {simulationResult.messageExplicatif}
                      </p>
                    </div>
                  </div>
                </div>
              )}

              {/* Action Buttons - Continue to Document Upload */}
              <div className="form-actions">
                <button className="btn-primary" onClick={handleContinuerVersDocuments} disabled={loading}>
                  {isfr ? 'Continuer →' : '← متابعة'}
                </button>
                <button className="btn-secondary" onClick={handleAnnuler}>
                  {isfr ? 'Annuler' : 'إلغاء'}
                </button>
              </div>
            </div>
          )}

          {simulationResult && applicationPhase === 'documents' && (
            <div className="results-section">
              <h2>{isfr ? 'Documents requis' : 'الوثائق المطلوبة'}</h2>
              
              <div className="documents-section">
                
                {/* Loading Indicator - Show while fetching or if no data */}
                {loadingDocuments || documentTypes.length === 0 ? (
                  <div className="loading-documents">
                    <div className="spinner"></div>
                    <p>{isfr ? 'Chargement des types de documents...' : 'جاري تحميل أنواع الوثائق...'}</p>
                  </div>
                ) : (
                  <>
                    {/* Debug logging */}
                    {console.log('📋 documentTypes loaded:', documentTypes)}
                    
                    {/* Upload Progress Summary */}
                    <div className="upload-summary">
                      {(() => {
                        const allRequiredDocs = documentTypes.flatMap(cat => 
                          cat.documents?.filter(doc => doc.required) || []
                        );
                        const uploadedCount = allRequiredDocs.filter(doc => uploadedDocuments[doc.id]).length;
                        const totalCount = allRequiredDocs.length;
                        const percentage = totalCount > 0 ? (uploadedCount / totalCount * 100).toFixed(0) : 0;
                        
                        return (
                          <div className="summary-content">
                            <div className="summary-stats">
                              <span className="stat-badge uploaded">
                                ✓ {uploadedCount} {isfr ? 'téléchargé(s)' : 'تم رفعه'}
                              </span>
                              <span className="stat-badge total">
                                {isfr ? 'Total:' : 'المجموع:'} {totalCount}
                              </span>
                              <span className={`stat-badge percentage ${percentage === '100' ? 'complete' : ''}`}>
                                {percentage}%
                              </span>
                            </div>
                            {percentage === '100' && (
                              <div className="success-message">
                                {isfr ? '✓ Tous les documents sont téléchargés !' : '✓ تم تحميل جميع الوثائق!'}
                              </div>
                            )}
                          </div>
                        );
                      })()}
                    </div>
                    
                    {/* Step Progress Indicator - Stepper */}
                    <div className="step-progress">
                      {documentTypes?.map((category, idx) => {
                        const isCompleted = stepValidation[idx];
                        const isCurrent = idx === currentStep;
                        const isLocked = idx > currentStep;
                        
                        return (
                          <div 
                            key={idx} 
                            className={`step-item ${isCurrent ? 'active' : ''} ${isCompleted ? 'completed' : ''} ${isLocked ? 'locked' : ''}`}
                          >
                            <div className={`step-circle ${isCompleted ? 'completed' : ''} ${isCurrent ? 'current' : ''}`}>
                              {isCompleted ? '✓' : (idx + 1)}
                            </div>
                            <span className="step-label">
                              {typeDocumentService.getCategoryLabel(
                                category.category, 
                                isfr, 
                                vehicleInfo.typeFinancement
                              )}
                            </span>
                          </div>
                        );
                      })}
                    </div>

                    {/* Document Categories - Show only current step */}
                    <div className="document-category">
                      {(() => {
                        // Calculate safe step index
                        const safeStep = Math.min(currentStep, Math.max(0, documentTypes.length - 1));
                        const currentCategory = documentTypes[safeStep];
                        
                        if (!currentCategory || !currentCategory.documents) {
                          return (
                            <div className="loading-documents">
                              <p>{isfr ? 'Aucune catégorie de document trouvée' : 'لم يتم العثور على فئة وثائق'}</p>
                            </div>
                          );
                        }
                        
                        return (
                          <>
                            <h4>{typeDocumentService.getCategoryLabel(
                              currentCategory.category || '', 
                              isfr, 
                              vehicleInfo.typeFinancement
                            )}</h4>
                            
                            {currentCategory.documents.map(doc => (
                              <div key={doc.id} className="document-item">
                                <div className="document-info">
                                  <span className="document-name">
                                    {doc.name}
                                    {doc.required && <span className="required-badge">*</span>}
                                  </span>

                                  {/* Annotation contextuelle — indique pourquoi ce document est requis */}
                                  {doc.profilRequis && (
                                    <span style={{
                                      display: 'inline-block',
                                      fontSize: '0.72rem',
                                      fontWeight: 600,
                                      padding: '1px 7px',
                                      borderRadius: 10,
                                      marginLeft: 6,
                                      background: '#e8f5e9',
                                      color: '#2e7d32',
                                      border: '1px solid #a5d6a7'
                                    }}>
                                      {doc.profilRequis === 'GERANT' && (isfr ? 'Gérant' : 'مسير')}
                                      {doc.profilRequis === 'PRIVE' && (isfr ? 'Secteur privé' : 'قطاع خاص')}
                                      {doc.profilRequis === 'ENDETTE' && (isfr ? 'Autres crédits' : 'قروض أخرى')}
                                      {doc.profilRequis === 'VOITURE_NEUVE' && (isfr ? 'Voiture neuve' : 'سيارة جديدة')}
                                      {doc.profilRequis === 'VOITURE_OCCASION' && (isfr ? 'Voiture occasion' : 'سيارة مستعملة')}
                                    </span>
                                  )}

                                  {/* Show remarque if exists */}
                                  {doc.remarque && (
                                    <span className="document-remarque">
                                      💡 {doc.remarque}
                                    </span>
                                  )}
                                  
                                  {/* Show validity if exists */}
                                  {doc.validite && (
                                    <span className="document-validity">
                                      {isfr ? `Validité: ${doc.validite} mois` : `الصلاحية: ${doc.validite} شهر`}
                                    </span>
                                  )}
                                  
                                  {uploadedDocuments[doc.id] && (
                                    <span className="uploaded-badge">
                                      ✓ {uploadedDocuments[doc.id].fileName}
                                      <span className="file-size">
                                        ({(uploadedDocuments[doc.id].fileSize / 1024).toFixed(1)} KB)
                                      </span>
                                    </span>
                                  )}
                                </div>
                                
                                <div className="document-actions">
                                  {/* Print button ONLY for "Demande de financement signée" */}

                                  
                                  {doc.template && !uploadedDocuments[doc.id] && (
                                    <button 
                                      type="button"
                                      className="btn-download"
                                      onClick={handleDownloadTemplate}
                                    >
                                      {isfr ? ' Télécharger le formulaire' : ' تحميل النموذج'}
                                    </button>
                                  )}
                                  
                                  {!uploadedDocuments[doc.id] ? (
                                    <label className={`btn-upload ${uploadingDocuments[doc.id] ? 'disabled' : ''}`}>
                                      <input
                                        type="file"
                                        style={{ display: 'none' }}
                                        onChange={(e) => {
                                          const file = e.target.files[0];
                                          if (file) {
                                            handleDocumentUpload(doc, file);
                                            e.target.value = ''; // Reset input
                                          }
                                        }}
                                        accept=".pdf,.jpg,.jpeg,.png"
                                        disabled={uploadingDocuments[doc.id]}
                                      />
                                      {uploadingDocuments[doc.id] 
                                        ? (isfr ? ' Upload...' : ' جاري الرفع...')
                                        : (isfr ? ' Uploader' : ' رفع')
                                      }
                                    </label>
                                  ) : (
                                    <>
                                      <button 
                                        type="button"
                                        className="btn-view"
                                        onClick={() => handleViewDocument(doc)}
                                        title={isfr ? 'Voir le document' : 'عرض الوثيقة'}
                                      >
                                        👁️ {isfr ? 'Voir' : 'عرض'}
                                      </button>
                                      <label 
                                        className={`btn-modify ${uploadingDocuments[doc.id] ? 'disabled' : ''}`}
                                        title={isfr ? 'Modifier le document' : 'تعديل الوثيقة'}
                                      >
                                        <input
                                          type="file"
                                          style={{ display: 'none' }}
                                          onChange={(e) => {
                                            const file = e.target.files[0];
                                            if (file) {
                                              handleDocumentUpload(doc, file);
                                              e.target.value = ''; // Reset input
                                            }
                                          }}
                                          accept=".pdf,.jpg,.jpeg,.png"
                                          disabled={uploadingDocuments[doc.id]}
                                        />
                                        {uploadingDocuments[doc.id] 
                                          ? (isfr ? ' Upload...' : ' جاري الرفع...')
                                          : ` ${isfr ? 'Modifier' : 'تعديل'}`
                                        }
                                      </label>
                                      <button 
                                        type="button"
                                        className="btn-delete"
                                        onClick={() => handleDocumentDelete(doc)}
                                        title={isfr ? 'Supprimer le document' : 'حذف الوثيقة'}
                                      >
                                         {isfr ? 'Supprimer' : 'حذف'}
                                      </button>
                                    </>
                                  )}
                                </div>
                              </div>
                            ))}
                            
                            {/* Navigation Buttons */}
                            <div className="category-nav">
                              {currentStep > 0 && (
                                <button 
                                  type="button"
                                  className="btn-nav"
                                  onClick={goToPreviousStep}
                                >
                                  {isfr ? '← Retour' : 'الرجوع →'}
                                </button>
                              )}
                              {currentStep < documentTypes.length - 1 ? (
                                <button 
                                  type="button"
                                  className="btn-nav btn-next"
                                  onClick={goToNextStep}
                                >
                                  {isfr ? 'Suivant →' : '← التالي'}
                                </button>
                              ) : (
                                <button 
                                  type="button"
                                  className="btn-submit-final"
                                  disabled={loading || isSubmitting}
                                  onClick={async () => {
                                    // La validation se fait dans handleSubmitDemande —
                                    // le bouton n'est jamais silencieusement bloqué.
                                    const confirmMessage = isfr 
                                      ? 'Êtes-vous sûr de vouloir soumettre votre demande? Cette action est irréversible.'
                                      : 'هل أنت متأكد من إرسال طلبك؟ هذا الإجراء لا رجعة فيه.';
                                    
                                    if (!window.confirm(confirmMessage)) {
                                      return;
                                    }

                                    await handleSubmitDemande();
                                  }}
                                >
                                  {loading || isSubmitting
                                    ? (isfr ? 'Soumission en cours...' : 'جاري الإرسال...')
                                    : (isfr ? '✓ Soumettre la demande' : '✓ إرسال الطلب')
                                  }</button>
                              )}
                            </div>
                          </>
                        );
                      })()}
                    </div>
                  </>
                )}
              </div>
            </div>
          )}
        </div>
      </main>

      <Footer />
    </div>
  );
};

export default AjoutDemande;