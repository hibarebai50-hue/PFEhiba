import React, { useState, useEffect } from 'react';
import { useNavigate } from 'react-router-dom';
import { useTranslation } from 'react-i18next';
import { useAuth } from '../context/AuthContext';
import simulationService from '../services/simulationService';
import demandeService from '../services/demandeService';
import typeDocumentService from '../services/typeDocumentService';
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
    dureeRemboursement: '',
    statutProfessionnel: '', // 'GERANT' or 'NON_GERANT'
    secteurTravail: '' // 'PRIVE' or 'PUBLIC'
  });

  const [simulationResult, setSimulationResult] = useState(null);
  const [loading, setLoading] = useState(false);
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

  // Define the application phase: 'simulation' | 'results' | 'documents'
  const [applicationPhase, setApplicationPhase] = useState('simulation');

  useEffect(() => {
    setIsRTL(i18n.language === 'ar');
    
    // Redirect if not authenticated
    if (!isAuthenticated) {
      navigate('/login', { state: { from: '/ajout-demande' } });
    }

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

  // Fetch document types from backend when demande is created
  useEffect(() => {
    if (demandeId && applicationPhase === 'documents') {
      fetchDocumentTypes();
    }
  }, [demandeId, applicationPhase, vehicleInfo.typeFinancement]);

  const fetchDocumentTypes = async () => {
    setLoadingDocuments(true);
    try {
      console.log('📥 Fetching document types from backend...');
      
      // Fetch from backend (no typeClientId needed)
      const typeDocs = await typeDocumentService.getTypeDocuments();
      
      console.log('📋 Received type documents:', typeDocs);
      
      // Group by category and filter based on vehicle type
      const grouped = typeDocumentService.groupByCategory(
        typeDocs, 
        vehicleInfo.typeFinancement || 'VOITURE_NEUVE'
      );
      
      console.log('📁 Grouped document types:', grouped);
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

  const handleSubmitDemande = async () => {
    setLoading(true);
    setError('');

    // Validate that simulation was completed
    if (!simulationResult) {
      setError(isfr 
        ? 'Veuillez d\'abord effectuer une simulation' 
        : 'الرجاء إجراء المحاكاة أولاً'
      );
      setLoading(false);
      return;
    }

    try {
      // Step 1: Create demande in database WITH COMPLETE simulation results
      const demandeData = {
        clientId: user.id,
        typeFinancement: vehicleInfo.typeFinancement,
        prixVehicule: parseFloat(vehicleInfo.prixVehicule),
        apport: parseFloat(financingInfo.apport),
        revenuBrut: parseFloat(financingInfo.revenuBrut),
        dureeRemboursement: parseInt(financingInfo.dureeRemboursement, 10),
        
        // Simulation results (REQUIRED - NO NULL VALUES)
        montantFinance: parseFloat(simulationResult.montantFinance),
        mensualiteEstimee: parseFloat(simulationResult.mensualiteEstimee),
        tauxEndettement: parseFloat(simulationResult.tauxEndettement),
        scoring: simulationResult.scoring,  // String: 'EXCELLENT', 'BON', 'MOYEN', 'RISQUE', 'REFUSE_AUTOMATIQUE'
        coutTotalIndicatif: parseFloat(simulationResult.coutTotalIndicatif),
        
        // Simulation input data (for complete Simulation entity recording)
        puissanceFiscale: parseInt(vehicleInfo.puissanceFiscale, 10),
        typeVehicule: vehicleInfo.typeFinancement,
        statutProfessionnel: financingInfo.statutProfessionnel || 'NON_GERANT',
        secteurTravail: financingInfo.secteurTravail || 'PRIVE',
        totalPrixAcquisition: parseFloat(vehicleInfo.prixVehicule),
        apportPropre: parseFloat(financingInfo.apport),
        revenuMensuel: parseFloat(financingInfo.revenuBrut),
        mensualiteAutres: parseFloat(financingInfo.mensualiteAutresFinancements) || 0,
        dureeAnnees: parseInt(financingInfo.dureeRemboursement, 10),
        
        // Simulation results (additional fields)
        mensualite: parseFloat(simulationResult.mensualiteEstimee),
        fraisDossier: parseFloat(simulationResult.fraisEtudeDossier || 0)
      };

      console.log('📤 Creating demande with simulation results:', demandeData);

      const demandeResponse = await demandeService.createDemande(demandeData);
      const newDemandeId = demandeResponse.idDemande;
      setDemandeId(newDemandeId);

      // Step 2: Move to document upload phase, starting at step 0
      setApplicationPhase('documents');
      setCurrentStep(0);
      setError('');
      
      console.log('✅ Demande created with all simulation data, starting document upload from Step 1');
    } catch (err) {
      console.error('Error creating demande:', err);
      setError(isfr 
        ? 'Erreur lors de la création de la demande' 
        : 'خطأ أثناء إنشاء الطلب'
      );
    } finally {
      setLoading(false);
    }
  };

  const handleDocumentUpload = async (documentType, file) => {
    // Validate demandeId
    if (!demandeId) {
      console.error('❌ No demandeId found');
      setError(isfr ? 'Erreur système: demande non trouvée' : 'خطأ في النظام: الطلب غير موجود');
      return false;
    }

    // Validate file exists
    if (!file) {
      console.error('❌ No file provided');
      setError(isfr ? 'Aucun fichier sélectionné' : 'لم يتم اختيار ملف');
      return false;
    }

    // Validate file before upload
    if (!validateFile(file)) {
      return false;
    }

    // Validate typeDocumentId exists
    if (!documentType.id) {
      console.error('❌ No typeDocumentId found');
      setError(isfr ? 'Erreur: type de document manquant' : 'خطأ: نوع الوثيقة مفقود');
      return false;
    }

    try {
      console.log('📤 Uploading document:', {
        demandeId,
        documentType: documentType.name,
        fileName: file.name,
        fileSize: file.size,
        typeDocumentId: documentType.id
      });

      // Set uploading state for this document
      setUploadingDocuments(prev => ({
        ...prev,
        [documentType.id]: true
      }));

      // Build FormData correctly for multipart upload
      const formData = new FormData();
      formData.append('file', file);
      formData.append('demandeId', demandeId);
      formData.append('typeDocumentId', documentType.id);
      formData.append('fileName', file.name);

      // Log FormData contents for debugging
      console.log('📦 FormData contents:');
      for (let [key, value] of formData.entries()) {
        console.log(`  ${key}:`, value);
      }

      // Use uploadDocumentWithFile endpoint (multipart/form-data)
      const response = await demandeService.uploadDocumentWithFile(formData);
      
      console.log('✅ Upload response:', response);

      // Update uploaded documents state
      setUploadedDocuments(prev => ({
        ...prev,
        [documentType.id]: {
          fileName: file.name,
          fileSize: file.size,
          uploadedAt: new Date(),
          fileUrl: URL.createObjectURL(file), // Create preview URL
          file: file, // Store actual file for preview
          documentId: response.document?.idDocument || null // Store document ID from backend
        }
      }));

      // Clear uploading state
      setUploadingDocuments(prev => ({
        ...prev,
        [documentType.id]: false
      }));

      console.log('✅ Document uploaded successfully:', documentType.name);
      setError(''); // Clear any previous errors
      
      // Show success message
      const successMsg = isfr 
        ? `✓ ${documentType.name} uploadé avec succès` 
        : `✓ تم رفع ${documentType.name} بنجاح`;
      // You can add a toast notification here if you have one
      
      return true;
    } catch (err) {
      console.error('❌ Error uploading document:', err);
      
      // Clear uploading state
      setUploadingDocuments(prev => ({
        ...prev,
        [documentType.id]: false
      }));

      // Extract detailed error message from backend
      const errorMessage = err.response?.data?.message || 
        (isfr ? `Erreur lors du téléchargement de ${documentType.name}` : `خطأ أثناء رفع ${documentType.name}`);
      
      console.error('❌ Error details:', {
        status: err.response?.status,
        data: err.response?.data,
        message: errorMessage
      });
      
      setError(errorMessage);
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

    const missingDocs = allRequiredDocs.filter(doc => !uploadedDocuments[doc.id]);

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
    const missingDocs = requiredDocs.filter(doc => !uploadedDocuments[doc.id]);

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
    return requiredDocs.every(doc => uploadedDocuments[doc.id]);
  };

  // Check if all steps are complete
  const areAllStepsComplete = () => {
    const allRequiredDocs = documentTypes.flatMap(cat => 
      cat.documents.filter(doc => doc.required)
    );
    return allRequiredDocs.every(doc => uploadedDocuments[doc.id]);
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
                
                <div className="form-group">
                  <label>{isfr ? 'Statut professionnel *' : 'الوضع المهني *'}</label>
                  <select 
                    className="form-control" 
                    name="statutProfessionnel"
                    value={financingInfo.statutProfessionnel} 
                    onChange={handleFinancingChange}
                    required
                  >
                    <option value="">{isfr ? 'Sélectionnez...' : 'اختر...'}</option>
                    <option value="GERANT">{isfr ? 'Gérant' : 'مسير'}</option>
                    <option value="NON_GERANT">{isfr ? 'Non gérant' : 'غير مسير'}</option>
                  </select>
                </div>

                <div className="form-group">
                  <label>{isfr ? 'Secteur de travail *' : 'قطاع العمل *'}</label>
                  <select 
                    className="form-control" 
                    name="secteurTravail"
                    value={financingInfo.secteurTravail} 
                    onChange={handleFinancingChange}
                    required
                  >
                    <option value="">{isfr ? 'Sélectionnez...' : 'اختر...'}</option>
                    <option value="PRIVE">{isfr ? 'Privé' : 'خاص'}</option>
                    <option value="PUBLIC">{isfr ? 'Public' : 'عمومي'}</option>
                  </select>
                </div>
                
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
              
              {/* Animated Scoring Display */}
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

              {/* Action Buttons - Continue to Document Upload */}
              <div className="form-actions">
                <button className="btn-primary" onClick={handleSubmitDemande} disabled={loading}>
                  {loading 
                    ? (isfr ? 'Création en cours...' : 'جاري الإنشاء...') 
                    : (isfr ? 'Continuer →' : '← متابعة')}
                </button>
                <button className="btn-secondary" onClick={handleAnnuler}>
                  {isfr ? 'Annuler' : 'إلغاء'}
                </button>
              </div>
            </div>
          )}

          {simulationResult && demandeId && applicationPhase === 'documents' && (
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
                                  {doc.name === 'Demande de financement signée' && !uploadedDocuments[doc.id] && (
                                    <button 
                                      type="button"
                                      className="btn-print"
                                      onClick={handlePrintDocument}
                                      title={isfr ? 'Imprimer et signer le document' : 'طباعة وتوقيع الوثيقة'}
                                    >
                                      📄 {isfr ? 'Imprimer' : 'طباعة'}
                                    </button>
                                  )}
                                  
                                  {doc.template && !uploadedDocuments[doc.id] && (
                                    <button 
                                      type="button"
                                      className="btn-download"
                                      onClick={handleDownloadTemplate}
                                    >
                                      {isfr ? '📄 Télécharger le formulaire' : '📄 تحميل النموذج'}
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
                                        ? (isfr ? '⏳ Upload...' : '⏳ جاري الرفع...')
                                        : (isfr ? '📤 Uploader' : '📤 رفع')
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
                                          ? (isfr ? '⏳ Upload...' : '⏳ جاري الرفع...')
                                          : `✏️ ${isfr ? 'Modifier' : 'تعديل'}`
                                        }
                                      </label>
                                      <button 
                                        type="button"
                                        className="btn-delete"
                                        onClick={() => handleDocumentDelete(doc)}
                                        title={isfr ? 'Supprimer le document' : 'حذف الوثيقة'}
                                      >
                                        🗑️ {isfr ? 'Supprimer' : 'حذف'}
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
                                  disabled={!areAllStepsComplete() || loading}
                                  onClick={async () => {
                                    if (!areAllStepsComplete()) {
                                      validateAllDocumentsUploaded();
                                      return;
                                    }
                                    
                                    const confirmMessage = isfr 
                                      ? 'Êtes-vous sûr de vouloir soumettre votre demande? Cette action est irréversible.'
                                      : 'هل أنت متأكد من إرسال طلبك؟ هذا الإجراء لا رجعة فيه.';
                                    
                                    if (!window.confirm(confirmMessage)) {
                                      return;
                                    }

                                    console.log('✅ All documents uploaded, submitting demande...');
                                    setLoading(true);
                                    
                                    try {
                                      // Call backend to confirm and finalize submission
                                      await demandeService.confirmDemande(demandeId);
                                      
                                      // Clear localStorage after successful submission
                                      localStorage.removeItem('vehicleInfo');
                                      localStorage.removeItem('financingInfo');
                                      
                                      const successMessage = isfr 
                                        ? 'Demande soumise avec succès! Vous serez contacté prochainement.'
                                        : 'تم إرسال الطلب بنجاح! سيتم الاتصال بك قريبًا.';
                                      
                                      alert(successMessage);
                                      navigate('/dashboard-client');
                                    } catch (err) {
                                      console.error('❌ Error confirming demande:', err);
                                      setError(isfr 
                                        ? 'Erreur lors de la soumission de la demande' 
                                        : 'خطأ أثناء إرسال الطلب'
                                      );
                                    } finally {
                                      setLoading(false);
                                    }
                                  }}
                                >
                                  {loading 
                                    ? (isfr ? 'Soumission en cours...' : 'جاري الإرسال...') 
                                    : areAllStepsComplete() 
                                      ? (isfr ? '✓ Soumettre la demande' : '✓ إرسال الطلب')
                                      : (isfr ? 'Documents manquants' : 'وثائق مفقودة')
                                  }
                                </button>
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