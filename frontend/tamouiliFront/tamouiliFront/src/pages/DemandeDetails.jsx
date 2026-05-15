import React, { useState, useEffect } from 'react';
import { useParams, useNavigate, useLocation } from 'react-router-dom';
import axios from 'axios';
import { API_BASE_URL } from '../utils/constants';
import { useAuth } from '../context/AuthContext';
import employeService from '../services/employeService';
import demandeService from '../services/demandeService';
import typeDocumentService from '../services/typeDocumentService';
import EmployeSidebar from '../components/EmployeSidebar';
import EmployeHeader from '../components/EmployeHeader';
import Header from '../components/Header.jsx';
import Sidebar from '../components/Sidebar.jsx';
import Footer from '../components/Footer.jsx';
import './DemandeDetails.css';

const DemandeDetails = () => {
  const { id } = useParams();
  const navigate = useNavigate();
  const location = useLocation();
  const { user } = useAuth();
  const [demande, setDemande] = useState(null);
  const [documents, setDocuments] = useState([]);
  const [typeDocuments, setTypeDocuments] = useState([]);
  const [selectedCategory, setSelectedCategory] = useState('');
  const [loading, setLoading] = useState(true);
  const [uploadLoading, setUploadLoading] = useState(false);
  const [error, setError] = useState(null);
  const [commentaire, setCommentaire] = useState('');
  const [showUploadModal, setShowUploadModal] = useState(false);
  const [uploadFile, setUploadFile] = useState(null);
  const [uploadComment, setUploadComment] = useState('');
  const [isSidebarOpen, setIsSidebarOpen] = useState(false);
  
  // Financial adjustment state
  const [showFinancialForm, setShowFinancialForm] = useState(false);
  const [adjustmentAccepted, setAdjustmentAccepted] = useState(false);

  // Refusal modal state (DemandeDetails)
  const [showRefusalModal, setShowRefusalModal] = useState(false);
  const [refusalMotif, setRefusalMotif] = useState('');
  const [refusalMotifError, setRefusalMotifError] = useState('');
  const [financialData, setFinancialData] = useState({
    // PARTIE A - DEMANDE
    prixVehicule: '',
    coutTotalIndicatif: '',
    montantFinance: '',
    mensualiteEstimee: '',
    tauxEndettement: '',
    // PARTIE B - SIMULATION
    apportPropre: '',
    fraisDossier: '',
    totalPrixAcquisition: '',
    montantFinanceSimulation: '',
    mensualite: '',
    mensualiteAutres: '',
    revenuMensuel: '',
    tauxEndettementSimulation: '',
    commentaire: ''
  });
  const [adjustmentLoading, setAdjustmentLoading] = useState(false);
  const [adjustmentError, setAdjustmentError] = useState(null);
  
  // Detect if this is a client or employee view based on route
  const isClientView = window.location.pathname.startsWith('/client/');
  const isFrench = !isClientView || true; // Default to French for now

  // Vérifie si l'employé connecté est bien le responsable de cette demande
  const isEmployeeOwner = () => {
    if (isClientView || !demande) return false;
    const storedUser = JSON.parse(localStorage.getItem('user') || '{}');
    // Comparaison robuste : Number() pour éviter les écarts string/number depuis localStorage
    return demande.employeId != null && Number(demande.employeId) === Number(storedUser.id);
  };

  useEffect(() => {
    const fetchData = async () => {
      await fetchDemandeDetails();
      await fetchTypeDocuments();
      // Don't call fetchDocuments here - it will be triggered by the watcher below
    };
    fetchData();
  }, [id]);

  // Watcher: Call fetchDocuments when demande and typeDocuments are both loaded
  useEffect(() => {
    if (demande && typeDocuments.length > 0) {
      console.log('✅ Demande and typeDocuments loaded, fetching documents...');
      fetchDocuments();
    }
  }, [demande, typeDocuments]);

  // Watcher: Populate financial form when demande is loaded
  useEffect(() => {
    if (demande && demande.simulation) {
      setFinancialData({
        // PARTIE A - DEMANDE
        prixVehicule: demande.prixVehicule || '',
        coutTotalIndicatif: demande.coutTotalIndicatif || '',
        montantFinance: demande.montantFinance || '',
        mensualiteEstimee: demande.mensualiteEstimee || '',
        tauxEndettement: demande.tauxEndettement || '',
        // PARTIE B - SIMULATION
        apportPropre: demande.simulation.apportPropre || '',
        fraisDossier: demande.simulation.fraisDossier || '',
        totalPrixAcquisition: demande.simulation.totalPrixAcquisition || '',
        montantFinanceSimulation: demande.simulation.montantFinance || '',
        mensualite: demande.simulation.mensualite || '',
        mensualiteAutres: demande.simulation.mensualiteAutres || '',
        revenuMensuel: demande.simulation.revenuMensuel || '',
        tauxEndettementSimulation: demande.simulation.tauxEndettement || '',
        commentaire: demande.commentaireInterne || ''
      });
    }
  }, [demande]);

  // Watcher: Auto-open financial form if navigated with ?action=accept
  useEffect(() => {
    if (demande && !isClientView) {
      const params = new URLSearchParams(location.search);
      if (params.get('action') === 'accept') {
        setShowFinancialForm(true);
        setAdjustmentError(null);
      }
    }
  }, [demande, location.search, isClientView]);

  const fetchDemandeDetails = async () => {
    try {
      let rawData;
      
      if (isClientView) {
        // Client view - use client endpoint
        const response = await axios.get(`${API_BASE_URL}/demandes/${id}`, getAuthHeaders());
        rawData = response.data;
        console.log('🔍 Backend response:', rawData);
      } else {
        // Employee view - use employee endpoint
        rawData = await employeService.getDemandeById(id);
      }
      
      // Extract client and simulation from response
      const client = rawData.client || {
        nom: rawData.clientNom || '-',
        prenom: rawData.clientPrenom || '-',
        email: rawData.clientEmail || '-',
        telephone: rawData.clientTelephone || '-',
        cin: rawData.clientCin || '-'
      };
      
      const simulation = rawData.simulation || {};
      
      const normalizedData = {
        ...rawData,
        client: client,
        simulation: simulation
      };
      
      console.log('✅ Normalized data:', normalizedData);
      setDemande(normalizedData);
      setCommentaire(normalizedData.commentaireInterne || '');
    } catch (err) {
      console.error('Error fetching demande details:', err);
      setError('Erreur lors du chargement des détails');
    } finally {
      setLoading(false);
    }
  };

  const enrichDocuments = (docs, typeDocs) => {
    const categoryMap = (typeDocs || []).reduce((map, typeDoc) => {
      if (typeDoc.nomDocument) {
        map[typeDoc.nomDocument] = typeDoc.categorie;
      }
      return map;
    }, {});

    return (docs || []).map((doc) => ({
      ...doc,
      category: categoryMap[doc.typeDocument] || 'AUTRES'
    }));
  };

  const fetchTypeDocuments = async () => {
    try {
      const typeDocs = await typeDocumentService.getTypeDocuments();
      setTypeDocuments(typeDocs || []);
      setDocuments((currentDocs) => enrichDocuments(currentDocs, typeDocs));
    } catch (err) {
      console.error('Error fetching document types:', err);
    }
  };

  const fetchDocuments = async () => {
    try {
      console.log('📥 Fetching documents for demande ID:', id);
      
      // CRITICAL: Wait for demande and typeDocuments to be loaded
      if (!demande || !demande.simulation) {
        console.warn('⚠️ Demande or simulation not loaded yet, retrying in 500ms...');
        setTimeout(() => fetchDocuments(), 500);
        return;
      }
      
      // Step 1: Fetch uploaded documents (endpoint selon le rôle)
      let uploadedDocs = [];
      try {
        const endpoint = isClientView
          ? `${API_BASE_URL}/documents/demande/${id}`
          : `${API_BASE_URL}/employe/documents/${id}`;
        const response = await axios.get(endpoint, getAuthHeaders());
        // Normaliser les champs selon l'endpoint
        uploadedDocs = (response.data || []).map(doc => ({
          ...doc,
          // /documents/demande retourne typeDocumentNom et typeDocumentId
          // /employe/documents retourne typeDocument (nom) et typeDocumentId
          typeDocument: doc.typeDocument || doc.typeDocumentNom || '',
          typeDocumentId: doc.typeDocumentId || null,
          fichierUrl: doc.fichierUrl || doc.nomDocument || doc.cheminFichier || null,
          statut: doc.statut || 'UPLOADE',
          commentaire: doc.commentaire || null
        }));
        console.log('📄 Uploaded documents:', uploadedDocs.length, uploadedDocs);
      } catch (uploadErr) {
        console.warn('⚠️ Could not fetch uploaded documents:', uploadErr.message);
        uploadedDocs = [];
      }
      
      // Step 2: Fetch required documents based on demande profile
      let requiredDocs = [];
      try {
        requiredDocs = await fetchRequiredDocuments();
        console.log('📋 Required documents from backend:', requiredDocs.length, requiredDocs);
      } catch (reqErr) {
        console.error('❌ Error fetching required documents:', reqErr);
        requiredDocs = [];
      }
      
      // Step 3: FALLBACK - If no required docs from backend, generate from typeDocuments
      if (requiredDocs.length === 0) {
        console.warn('⚠️ No required docs from backend, generating fallback from typeDocuments');
        const vehicleType = demande.typeFinancement || 'VOITURE_NEUVE';
        requiredDocs = typeDocuments
          .filter(doc => {
            // Filter based on vehicle type
            if (doc.categorie === 'VEHICULE_NEUF') return vehicleType === 'VOITURE_NEUVE';
            if (doc.categorie === 'VEHICULE_OCCASION') return vehicleType === 'VOITURE_OCCASION';
            return true; // Show all other categories
          })
          .map(doc => ({
            idTypeDoc: doc.idTypeDoc,
            nomDocument: doc.nomDocument,
            categorie: doc.categorie,
            obligatoire: doc.obligatoire,
            remarque: doc.remarque,
            codeDocument: doc.codeDocument
          }));
        console.log('🔄 Fallback required docs generated:', requiredDocs.length);
      }
      
      // Step 4: Merge required + uploaded documents
      const mergedDocs = requiredDocs.map(reqDoc => {
        // Try to find matching uploaded document
        const uploaded = uploadedDocs.find(
          up => {
            // Match by typeDocumentId OR typeDocument name
            const matchById = up.typeDocumentId === reqDoc.idTypeDoc;
            const matchByName = up.typeDocument === reqDoc.nomDocument;
            return matchById || matchByName;
          }
        );
        
        if (uploaded) {
          // Document exists - use uploaded data with required doc metadata
          return {
            ...uploaded,
            category: reqDoc.categorie || uploaded.category,
            obligatoire: reqDoc.obligatoire !== undefined ? reqDoc.obligatoire : uploaded.obligatoire,
            remarque: reqDoc.remarque || uploaded.remarque
          };
        } else {
          // Document not uploaded - create virtual document with NON_UPLOADE status
          return {
            idDocument: null,
            typeDocument: reqDoc.nomDocument,
            typeDocumentId: reqDoc.idTypeDoc,
            statut: 'NON_UPLOADE',
            category: reqDoc.categorie,
            obligatoire: reqDoc.obligatoire,
            remarque: reqDoc.remarque,
            dateUpload: null,
            fichierUrl: null,
            cheminFichier: null
          };
        }
      });
      
      console.log('✅ Final merged documents:', mergedDocs.length, mergedDocs);
      
      // Step 5: Enrich and set
      const enrichedDocs = enrichDocuments(mergedDocs, typeDocuments);
      console.log('✅ Enriched documents:', enrichedDocs.length);
      setDocuments(enrichedDocs);
      
    } catch (err) {
      console.error('❌ Critical error in fetchDocuments:', err);
      // LAST RESORT: Show at least typeDocuments as fallback
      if (typeDocuments.length > 0) {
        console.warn('⚠️ Using typeDocuments as last resort fallback');
        const vehicleType = demande?.typeFinancement || 'VOITURE_NEUVE';
        const fallbackDocs = typeDocuments
          .filter(doc => {
            if (doc.categorie === 'VEHICULE_NEUF') return vehicleType === 'VOITURE_NEUVE';
            if (doc.categorie === 'VEHICULE_OCCASION') return vehicleType === 'VOITURE_OCCASION';
            return true;
          })
          .map(doc => ({
            idDocument: null,
            typeDocument: doc.nomDocument,
            typeDocumentId: doc.idTypeDoc,
            statut: 'NON_UPLOADE',
            category: doc.categorie,
            obligatoire: doc.obligatoire,
            remarque: doc.remarque,
            dateUpload: null,
            fichierUrl: null
          }));
        setDocuments(enrichDocuments(fallbackDocs, typeDocuments));
      }
    }
  };

  const fetchRequiredDocuments = async () => {
    try {
      // Wait for demande to be loaded
      if (!demande) {
        console.log('⚠️ Demande not loaded yet, returning empty array');
        return [];
      }
      
      console.log('🔍 Fetching required documents for demande:', demande);
      console.log('📊 Simulation data:', demande.simulation);
      
      // Get profile info from SIMULATION (not from demande directly)
      // Simulation has: statutProfessionnel, secteurTravail, mensualiteAutres
      const isGerant = demande.simulation?.statutProfessionnel === 'GERANT';
      const secteur = demande.simulation?.secteurTravail || 'PRIVE';
      const typeVehicule = demande.typeFinancement || 'VOITURE_NEUVE';
      const mensualiteAutres = demande.simulation?.mensualiteAutres || 0;

      console.log('📋 Document profile params:', {
        isGerant,
        secteur,
        typeVehicule,
        mensualiteAutres
      });

      const response = await axios.get(
        `${API_BASE_URL}/documents/type-documents/required`,
        {
          params: { 
            isGerant, 
            secteur, 
            typeVehicule, 
            mensualiteAutresFinancements: mensualiteAutres 
          },
          ...getAuthHeaders()
        }
      );
      
      console.log('✅ Required documents fetched:', response.data?.length || 0, 'documents');
      return response.data;
    } catch (err) {
      console.error('❌ Error fetching required documents:', err);
      console.error('Error details:', err.response?.data || err.message);
      return [];
    }
  };

  const getAuthHeaders = () => {
    const token = localStorage.getItem('token');
    return {
      headers: {
        Authorization: token ? `Bearer ${token}` : ''
      }
    };
  };

  const getCategoryOptions = () => {
    const categories = Array.from(
      new Set(typeDocuments.map((typeDoc) => typeDoc.categorie).filter(Boolean))
    );
    return categories;
  };

  const handleCategoryChange = (event) => {
    setSelectedCategory(event.target.value);
  };

  const handleValidateDocument = async (documentId) => {
    try {
      await axios.put(
        `${API_BASE_URL}/documents/${documentId}/validate`,
        null,
        getAuthHeaders()
      );
      alert('Document validé');
      fetchDocuments();
    } catch (err) {
      console.error('Error validating document:', err);
      alert('Erreur lors de la validation du document');
    }
  };

  const handleRejectDocument = async (documentId) => {
    const commentaire = prompt('Motif du refus:');
    if (!commentaire) return;

    try {
      await axios.put(
        `${API_BASE_URL}/documents/${documentId}/reject?commentaire=${encodeURIComponent(commentaire)}`,
        null,
        getAuthHeaders()
      );
      alert('Document refusé');
      fetchDocuments();
    } catch (err) {
      console.error('Error rejecting document:', err);
      alert('Erreur lors du refus du document');
    }
  };

  const handleDownloadDocument = async (doc) => {
    if (!doc.fichierUrl) {
      alert('Aucun fichier disponible pour téléchargement');
      return;
    }
  
    const token = localStorage.getItem('token');
    const downloadUrl = doc.fichierUrl.startsWith('http')
      ? doc.fichierUrl
      : doc.fichierUrl.startsWith('/')
        ? `${API_BASE_URL}${doc.fichierUrl}`
        : `${API_BASE_URL}/${doc.fichierUrl}`;
  
    try {
      const response = await fetch(downloadUrl, {
        headers: {
          Authorization: token ? `Bearer ${token}` : ''
        }
      });
  
      if (!response.ok) {
        throw new Error(`Download failed with status ${response.status}`);
      }
  
      const blob = await response.blob();
      const url = window.URL.createObjectURL(blob);
      const a = document.createElement('a');
      a.href = url;
      a.download = doc.fichierUrl.split('/').pop() || doc.typeDocument || 'document';
      document.body.appendChild(a);
      a.click();
      window.URL.revokeObjectURL(url);
      document.body.removeChild(a);
    } catch (err) {
      console.error('Error downloading document:', err);
      alert('Erreur lors du téléchargement. Le fichier n\'est peut-être pas encore disponible sur le serveur.');
    }
  };
  
  // Employee: Mark document as missing
  const handleMarkAsMissing = async (typeDocumentId, nomDocument) => {
    if (!window.confirm(`Signaler "${nomDocument || 'ce document'}" comme manquant ? Le client sera notifié.`)) {
      return;
    }

    try {
      await axios.post(
        `${API_BASE_URL}/employe/demandes/${id}/signal-document-manquant`,
        {
          nomDocument: nomDocument || 'Document',
          typeDocumentId: typeDocumentId   // ← transmis pour mettre le statut en MANQUANT
        },
        getAuthHeaders()
      );

      alert(`Document "${nomDocument}" signalé comme manquant. Le client a été notifié.`);
      await fetchDocuments();
    } catch (err) {
      console.error('Error signaling missing document:', err);
      alert('Erreur lors du signalement du document manquant : ' + (err.response?.data?.message || err.message));
    }
  };

  const handleSaveCommentaire = async () => {
    if (!commentaire.trim()) {
      alert('Le commentaire ne peut pas être vide');
      return;
    }
    try {
      const token = localStorage.getItem('token');
      await axios.put(
        `${API_BASE_URL}/employe/demandes/${id}/commentaire`,
        { commentaire },
        { headers: { Authorization: `Bearer ${token}` } }
      );
      alert('Commentaire enregistré avec succès');
    } catch (err) {
      console.error('Error saving comment:', err);
      alert('Erreur lors de la sauvegarde du commentaire');
    }
  };

  // Client: voir simulation finale
  const handleViewFinalSimulation = () => {
    const token = localStorage.getItem('token');
    const url = `${API_BASE_URL}/client/demandes/${id}/final-simulation`;
    // Open in new tab with auth header via fetch + blob
    fetch(url, { headers: { Authorization: `Bearer ${token}` } })
      .then(res => res.blob())
      .then(blob => {
        const blobUrl = window.URL.createObjectURL(blob);
        window.open(blobUrl, '_blank');
      })
      .catch(() => alert('Erreur lors de l\'ouverture de la simulation finale'));
  };

  // Client: confirmer la demande
  const handleConfirmerDemande = async () => {
    if (!window.confirm('Confirmer la simulation finale et valider votre demande ?')) return;
    try {
      const token = localStorage.getItem('token');
      const res = await axios.post(
        `${API_BASE_URL}/client/demandes/${id}/confirmer`,
        null,
        { headers: { Authorization: `Bearer ${token}` } }
      );
      if (res.data.success) {
        alert('Demande confirmée. L\'employé a été notifié.');
        fetchDemandeDetails();
      } else {
        alert(res.data.message);
      }
    } catch (err) {
      alert(err.response?.data?.message || 'Erreur lors de la confirmation');
    }
  };

  // Client: annuler la demande
  const handleAnnulerDemande = async () => {
    if (!window.confirm('Annuler définitivement votre demande ? Cette action est irréversible.')) return;
    try {
      const token = localStorage.getItem('token');
      const res = await axios.post(
        `${API_BASE_URL}/client/demandes/${id}/annuler`,
        null,
        { headers: { Authorization: `Bearer ${token}` } }
      );
      if (res.data.success) {
        alert('Demande annulée. L\'employé a été notifié.');
        fetchDemandeDetails();
      } else {
        alert(res.data.message);
      }
    } catch (err) {
      alert(err.response?.data?.message || 'Erreur lors de l\'annulation');
    }
  };

  const handleAcceptDemande = () => {
    // TOUJOURS afficher le formulaire d'ajustement — jamais d'acceptation directe
    setShowFinancialForm(true);
    setAdjustmentError(null);
  };

  const handleFinancialInputChange = (e) => {
    const { name, value } = e.target;
    setFinancialData(prev => ({
      ...prev,
      [name]: value
    }));
  };

  const handleValidateAndAccept = async () => {
    setAdjustmentLoading(true);
    setAdjustmentError(null);

    try {
      const user = JSON.parse(localStorage.getItem('user') || '{}');
      const employeeId = user.id;

      if (!employeeId) {
        throw new Error('Employee ID not found');
      }

      console.log('💰 Submitting financial adjustment for demande:', id);

      const response = await axios.put(
        `${API_BASE_URL}/employe/demandes/${id}/ajustement-et-acceptation?employeeId=${employeeId}`,
        {
          // PARTIE A - DEMANDE
          prixVehicule: financialData.prixVehicule || null,
          coutTotalIndicatif: financialData.coutTotalIndicatif || null,
          montantFinance: financialData.montantFinance || null,
          mensualiteEstimee: financialData.mensualiteEstimee || null,
          tauxEndettement: financialData.tauxEndettement || null,
          // PARTIE B - SIMULATION
          apportPropre: financialData.apportPropre || null,
          fraisDossier: financialData.fraisDossier || null,
          totalPrixAcquisition: financialData.totalPrixAcquisition || null,
          montantFinanceSimulation: financialData.montantFinanceSimulation || null,
          mensualite: financialData.mensualite || null,
          mensualiteAutres: financialData.mensualiteAutres || null,
          revenuMensuel: financialData.revenuMensuel || null,
          tauxEndettementSimulation: financialData.tauxEndettementSimulation || null,
          commentaire: financialData.commentaire || ''
        },
        getAuthHeaders()
      );

      if (response.data.success) {
        console.log('✅ Financial adjustment successful');
        setAdjustmentAccepted(true);
        alert('Données financières ajustées et demande acceptée avec succès');
        fetchDemandeDetails();
      } else {
        setAdjustmentError(response.data.message || 'Erreur lors de l\'ajustement');
      }
    } catch (err) {
      console.error('❌ Error adjusting financial data:', err);
      const message = err.response?.data?.message || 'Erreur lors de l\'ajustement';
      setAdjustmentError(message);
    } finally {
      setAdjustmentLoading(false);
    }
  };

  const handleRefuseDemande = async () => {
    // Ouvrir la modale de refus au lieu d'un window.prompt
    setRefusalMotif('');
    setRefusalMotifError('');
    setShowRefusalModal(true);
  };

  const handleConfirmRefusal = async () => {
    if (!refusalMotif || refusalMotif.trim() === '') {
      setRefusalMotifError('Le motif de refus est obligatoire');
      return;
    }
    setShowRefusalModal(false);
    try {
      console.log('🔴 DemandeDetails - Refusing demande:', { id, decision: 'REFUSEE', commentaire: refusalMotif.trim() });
      await employeService.takeDecision(id, 'REFUSEE', refusalMotif.trim());
      alert('Demande refusée');
      fetchDemandeDetails();
    } catch (err) {
      console.error('Error refusing demande:', err);
      const message = err.response?.data?.message || 'Erreur lors du refus';
      alert(message);
    }
  };

  const handleUploadSimulation = async () => {
    if (!uploadFile) {
      alert('Veuillez sélectionner un fichier');
      return;
    }

    try {
      setUploadLoading(true);
      const token = localStorage.getItem('token');
      const formData = new FormData();
      formData.append('file', uploadFile);

      const response = await axios.post(
        `${API_BASE_URL}/employe/demandes/${id}/final-simulation`,
        formData,
        { headers: { Authorization: `Bearer ${token}` } }
      );

      if (response.data.success) {
        alert('Simulation finale uploadée avec succès. Le client a été notifié.');
        setShowUploadModal(false);
        setUploadFile(null);
        setUploadComment('');
        fetchDemandeDetails();
      } else {
        alert(response.data.message || 'Erreur lors de l\'upload');
      }
    } catch (err) {
      console.error('Error uploading simulation:', err);
      alert('Erreur lors de l\'upload: ' + (err.response?.data?.message || err.message));
    } finally {
      setUploadLoading(false);
    }
  };

  const formatMontant = (montant) => {
    if (!montant) return '0,000 TND';
    return new Intl.NumberFormat('fr-TN', {
      style: 'currency',
      currency: 'TND',
      minimumFractionDigits: 0,
      maximumFractionDigits: 0
    }).format(montant);
  };

  const formatDate = (dateString) => {
    if (!dateString) return '-';
    return new Date(dateString).toLocaleDateString('fr-FR', {
      year: 'numeric',
      month: 'long',
      day: 'numeric'
    });
  };

  // Helper to check if document can be edited/deleted by client
  const canEditDocument = (docStatut, demandeStatut) => {
    // Demande terminée — aucune modification
    if (demandeStatut === 'ACCEPTEE' || demandeStatut === 'REFUSEE' || demandeStatut === 'ANNULEE_PAR_CLIENT') {
      return false;
    }

    // Le statut du document prime :
    // MANQUANT, REFUSE ou EXPIRE → toujours autorisé à re-uploader (même en EN_ANALYSE)
    if (docStatut === 'MANQUANT' || docStatut === 'REFUSE' || docStatut === 'EXPIRE') {
      return true;
    }

    // NON_UPLOADE ou UPLOADE → autorisé si demande active
    if (docStatut === 'NON_UPLOADE' || docStatut === 'UPLOADE') {
      return (
        demandeStatut === 'BROUILLON' ||
        demandeStatut === 'EN_ATTENTE_DOCUMENTS' ||
        demandeStatut === 'EN_ANALYSE'
      );
    }

    // VALIDE ou EN_VERIFICATION → lecture seule
    return false;
  };

  // Helper — le client peut uploader (demande active)
  const canModifyDemande = () => {
    if (!demande) return false;
    return (
      demande.statut === 'BROUILLON' ||
      demande.statut === 'EN_ATTENTE_DOCUMENTS' ||
      demande.statut === 'EN_ANALYSE'
    );
  };

  // Client document handlers
  const handleModifyDocument = async (doc) => {
    if (!isClientView) return;
    
    const allowed = canEditDocument(doc.statut, demande.statut);
    if (!allowed) {
      alert('Modification non autorisée pour ce document');
      return;
    }

    // Trigger file upload
    const fileInput = document.createElement('input');
    fileInput.type = 'file';
    fileInput.accept = '.pdf,.jpg,.jpeg,.png';
    
    fileInput.onchange = async (e) => {
      const file = e.target.files[0];
      if (!file) return;

      // Validate file size
      if (file.size > 5 * 1024 * 1024) {
        alert('Le fichier ne doit pas dépasser 5MB');
        return;
      }

      try {
        setUploadLoading(true);
        
        const formData = new FormData();
        formData.append('file', file);
        formData.append('demandeId', demande.idDemande);
        formData.append('typeDocumentId', doc.typeDocumentId);
        formData.append('fileName', file.name);

        await axios.post(
          `${API_BASE_URL}/documents/upload-file`,
          formData,
          {
            headers: {
              ...getAuthHeaders().headers
              // Ne pas définir Content-Type — axios le gère pour multipart
            }
          }
        );

        alert('Document modifié avec succès');
        await fetchDocuments();
      } catch (error) {
        console.error('Error modifying document:', error);
        const msg = error.response?.data?.message || 'Erreur lors de la modification du document';
        alert(msg);
      } finally {
        setUploadLoading(false);
      }
    };

    fileInput.click();
  };

  const handleDeleteDocument = async (documentId) => {
    if (!isClientView) return;

    const doc = documents.find(d => d.idDocument === documentId);
    if (!doc) return;

    const allowed = canEditDocument(doc.statut, demande.statut);
    if (!allowed) {
      alert('Suppression non autorisée pour ce document');
      return;
    }

    if (!window.confirm('Êtes-vous sûr de vouloir supprimer ce document ?')) {
      return;
    }

    try {
      await axios.delete(
        `${API_BASE_URL}/documents/${documentId}`,
        getAuthHeaders()
      );

      alert('Document supprimé avec succès');
      fetchDemandeDetails();
    } catch (error) {
      console.error('Error deleting document:', error);
      alert('Erreur lors de la suppression du document');
    }
  };

  // Upload missing document
  const handleUploadMissingDocument = async (doc, file) => {
    if (!demande) return;

    // Validation fichier
    if (file.size > 5 * 1024 * 1024) {
      alert('Le fichier ne doit pas dépasser 5MB');
      return;
    }

    const typeDocId = doc.typeDocumentId;
    if (!typeDocId) {
      alert('Erreur : type de document non identifié. Veuillez rafraîchir la page.');
      return;
    }

    try {
      setUploadLoading(true);

      const formData = new FormData();
      formData.append('file', file);
      formData.append('demandeId', demande.idDemande);
      formData.append('typeDocumentId', typeDocId);
      formData.append('fileName', file.name);

      await axios.post(
        `${API_BASE_URL}/documents/upload-file`,
        formData,
        { headers: { ...getAuthHeaders().headers } }
      );

      await fetchDocuments();
    } catch (error) {
      console.error('Error uploading document:', error);
      alert('Erreur lors de l\'upload: ' + (error.response?.data?.message || error.message));
    } finally {
      setUploadLoading(false);
    }
  };

  const getStatusBadgeClass = (statut) => {
    const statusMap = {
      'ACCEPTEE': 'badge-accepted',
      'REFUSEE': 'badge-refused',
      'EN_ATTENTE_DOCUMENTS': 'badge-pending',
      'EN_ANALYSE': 'badge-analysis',
      'BROUILLON': 'badge-draft',
      'CLIENT_CONFIRME': 'badge-confirmed',
      'ANNULEE_PAR_CLIENT': 'badge-cancelled'
    };
    return statusMap[statut] || 'badge-default';
  };

  const getDocumentStatusClass = (statut) => {
    const statusMap = {
      'VALIDE': 'doc-valid',
      'REFUSE': 'doc-rejected',
      'MANQUANT': 'doc-rejected',
      'EXPIRE': 'doc-expired',
      'EN_VERIFICATION': 'doc-pending',
      'UPLOADE': 'doc-uploaded',
      'NON_UPLOADE': 'doc-missing'
    };
    return statusMap[statut] || 'doc-pending';
  };

  if (loading) {
    return (
      <div className={`demande-details${isClientView ? ' client-view' : ''}`}>
        {isClientView ? (
          <>
            <Header onMenuClick={() => setIsSidebarOpen(true)} />
            <Sidebar isOpen={isSidebarOpen} onClose={() => setIsSidebarOpen(false)} />
          </>
        ) : (
          <>
            <EmployeSidebar />
            <EmployeHeader />
          </>
        )}
        <div className="main-content">
          <div className="loading-state">Chargement des détails...</div>
        </div>
      </div>
    );
  }

  if (error || !demande) {
    return (
      <div className={`demande-details${isClientView ? ' client-view' : ''}`}>
        {isClientView ? (
          <>
            <Header onMenuClick={() => setIsSidebarOpen(true)} />
            <Sidebar isOpen={isSidebarOpen} onClose={() => setIsSidebarOpen(false)} />
          </>
        ) : (
          <>
            <EmployeSidebar />
            <EmployeHeader />
          </>
        )}
        <div className="main-content">
          <div className="error-state">{error || 'Demande non trouvée'}</div>
        </div>
      </div>
    );
  }

  return (
    <div className={`demande-details${isClientView ? ' client-view' : ''}`}>
      {isClientView ? (
        <>
          <Header onMenuClick={() => setIsSidebarOpen(true)} />
          <Sidebar isOpen={isSidebarOpen} onClose={() => setIsSidebarOpen(false)} />
        </>
      ) : (
        <EmployeSidebar />
      )}
      <div className="main-content">
        {!isClientView && <EmployeHeader />}
        
        <div className="details-content">
          {/* Header */}
          <div className="details-header">
            <div className="header-left">
              <button className="btn-back" onClick={() => navigate(isClientView ? '/dashboard-client' : '/employe/demandes')}>
                ← Retour
              </button>
              <h1>Demande </h1>
              <span className={`status-badge ${getStatusBadgeClass(demande.statut)}`}>
                {demande.statut?.replace('_', ' ')}
              </span>
            </div>
            <div className="header-actions">
              {/* Bouton Initialiser le financement — uniquement après acceptation définitive */}
              {!isClientView && demande.statut === 'ACCEPTEE' && (
                <button
                  className="btn-accept"
                  onClick={() => navigate(`/employe/financements/init/${demande.idDemande}`)}
                  style={{ background: 'rgb(189, 219, 66)', color: '#333', border: 'none', borderRadius: 6, padding: '8px 18px', fontWeight: 700, cursor: 'pointer' }}
                >
                   Initialiser le financement
                </button>
              )}
              {/* Boutons Confirmer/Refuser — pour toutes les demandes actives non terminées */}
              {!isClientView
                && demande.statut !== 'ACCEPTEE'
                && demande.statut !== 'REFUSEE'
                && demande.statut !== 'ANNULEE_PAR_CLIENT'
                && isEmployeeOwner()
                && !showFinancialForm && (
                <>
                  <button className="btn-accept" onClick={handleAcceptDemande}>
                    {demande.statut === 'CLIENT_CONFIRME' ? 'Confirmer demande' : 'Accepter'}
                  </button>
                  <button className="btn-refuse" onClick={handleRefuseDemande}>
                    Refuser
                  </button>
                </>
              )}
              {/* Bandeau lecture seule — si demande prise en charge par un autre employé */}
              {!isClientView
                && demande.statut !== 'ACCEPTEE'
                && demande.statut !== 'REFUSEE'
                && demande.statut !== 'ANNULEE_PAR_CLIENT'
                && demande.employeId
                && !isEmployeeOwner() && (
                <div style={{
                  background: '#fff3e0',
                  border: '1px solid #ff9800',
                  borderRadius: 6,
                  padding: '8px 14px',
                  fontSize: '0.875rem',
                  color: '#e65100',
                  fontWeight: 600
                }}>
                   Consultation uniquement — prise en charge par {demande.employePrenom} {demande.employeNom}
                </div>
              )}
            </div>
          </div>

          {/* Financial Adjustment Form - Employee Only */}
          {!isClientView && showFinancialForm && (
            <div className="financial-adjustment-form" style={{ 
              border: '2px solid #ccc', 
              padding: '20px', 
              marginBottom: '20px',
              background: '#f9f9f9'
            }}>
              <h2 style={{ marginBottom: '20px' }}>Ajustement des informations financières</h2>
              
              {adjustmentError && (
                <div style={{ 
                  background: '#ffebee', 
                  color: '#c62828', 
                  padding: '10px', 
                  marginBottom: '15px',
                  borderRadius: '4px'
                }}>
                  {adjustmentError}
                </div>
              )}

              {/* PARTIE A - DEMANDE */}
              <div style={{ marginBottom: '20px' }}>
                <h3 style={{ marginBottom: '10px' }}>PARTIE A - Informations Demande</h3>
                <div style={{ display: 'grid', gridTemplateColumns: '1fr 1fr', gap: '10px' }}>
                  <div>
                    <label>Prix Véhicule:</label>
                    <input
                      type="number"
                      name="prixVehicule"
                      value={financialData.prixVehicule}
                      onChange={handleFinancialInputChange}
                      style={{ width: '100%', padding: '8px' }}
                    />
                  </div>
                  <div>
                    <label>Coût Total Indicatif:</label>
                    <input
                      type="number"
                      name="coutTotalIndicatif"
                      value={financialData.coutTotalIndicatif}
                      onChange={handleFinancialInputChange}
                      style={{ width: '100%', padding: '8px' }}
                    />
                  </div>
                  <div>
                    <label>Montant Financé:</label>
                    <input
                      type="number"
                      name="montantFinance"
                      value={financialData.montantFinance}
                      onChange={handleFinancialInputChange}
                      style={{ width: '100%', padding: '8px' }}
                    />
                  </div>
                  <div>
                    <label>Mensualité Estimée:</label>
                    <input
                      type="number"
                      name="mensualiteEstimee"
                      value={financialData.mensualiteEstimee}
                      onChange={handleFinancialInputChange}
                      style={{ width: '100%', padding: '8px' }}
                    />
                  </div>
                  <div>
                    <label>Taux d'Endettement (%):</label>
                    <input
                      type="number"
                      name="tauxEndettement"
                      value={financialData.tauxEndettement}
                      onChange={handleFinancialInputChange}
                      style={{ width: '100%', padding: '8px' }}
                    />
                  </div>
                </div>
              </div>

              {/* PARTIE B - SIMULATION */}
              <div style={{ marginBottom: '20px' }}>
                <h3 style={{ marginBottom: '10px' }}>PARTIE B - Informations Simulation</h3>
                <div style={{ display: 'grid', gridTemplateColumns: '1fr 1fr', gap: '10px' }}>
                  <div>
                    <label>Apport Propre:</label>
                    <input
                      type="number"
                      name="apportPropre"
                      value={financialData.apportPropre}
                      onChange={handleFinancialInputChange}
                      style={{ width: '100%', padding: '8px' }}
                    />
                  </div>
                  <div>
                    <label>Frais de Dossier:</label>
                    <input
                      type="number"
                      name="fraisDossier"
                      value={financialData.fraisDossier}
                      onChange={handleFinancialInputChange}
                      style={{ width: '100%', padding: '8px' }}
                    />
                  </div>
                  <div>
                    <label>Total Prix Acquisition:</label>
                    <input
                      type="number"
                      name="totalPrixAcquisition"
                      value={financialData.totalPrixAcquisition}
                      onChange={handleFinancialInputChange}
                      style={{ width: '100%', padding: '8px' }}
                    />
                  </div>
                  <div>
                    <label>Montant Financé (Simulation):</label>
                    <input
                      type="number"
                      name="montantFinanceSimulation"
                      value={financialData.montantFinanceSimulation}
                      onChange={handleFinancialInputChange}
                      style={{ width: '100%', padding: '8px' }}
                    />
                  </div>
                  <div>
                    <label>Mensualité:</label>
                    <input
                      type="number"
                      name="mensualite"
                      value={financialData.mensualite}
                      onChange={handleFinancialInputChange}
                      style={{ width: '100%', padding: '8px' }}
                    />
                  </div>
                  <div>
                    <label>Mensualités Autres:</label>
                    <input
                      type="number"
                      name="mensualiteAutres"
                      value={financialData.mensualiteAutres}
                      onChange={handleFinancialInputChange}
                      style={{ width: '100%', padding: '8px' }}
                    />
                  </div>
                  <div>
                    <label>Revenu Mensuel:</label>
                    <input
                      type="number"
                      name="revenuMensuel"
                      value={financialData.revenuMensuel}
                      onChange={handleFinancialInputChange}
                      style={{ width: '100%', padding: '8px' }}
                    />
                  </div>
                  <div>
                    <label>Taux d'Endettement (Simulation) (%):</label>
                    <input
                      type="number"
                      name="tauxEndettementSimulation"
                      value={financialData.tauxEndettementSimulation}
                      onChange={handleFinancialInputChange}
                      style={{ width: '100%', padding: '8px' }}
                    />
                  </div>
                </div>
              </div>

              {/* Comment */}
              <div style={{ marginBottom: '20px' }}>
                <label>Commentaire interne:</label>
                <textarea
                  name="commentaire"
                  value={financialData.commentaire}
                  onChange={handleFinancialInputChange}
                  rows="3"
                  style={{ width: '100%', padding: '8px' }}
                />
              </div>

              {/* Action Buttons */}
              <div style={{ display: 'flex', gap: '10px', flexWrap: 'wrap', alignItems: 'center' }}>
                {/* Bouton submit — visible et actif uniquement si pas encore accepté */}
                {!adjustmentAccepted && (
                  <button
                    className="btn-accept"
                    onClick={handleValidateAndAccept}
                    disabled={adjustmentLoading}
                    style={{
                      background: '#4caf50',
                      color: 'white',
                      border: 'none',
                      padding: '12px 24px',
                      borderRadius: '4px',
                      cursor: adjustmentLoading ? 'not-allowed' : 'pointer',
                      fontWeight: 'bold',
                      opacity: adjustmentLoading ? 0.7 : 1
                    }}
                  >
                    {adjustmentLoading ? 'Validation en cours...' : ' Valider les informations et accepter la demande'}
                  </button>
                )}

                {/* Bouton Annuler — visible uniquement si pas encore accepté */}
                {!adjustmentAccepted && (
                  <button
                    onClick={() => {
                      setShowFinancialForm(false);
                      setAdjustmentError(null);
                    }}
                    disabled={adjustmentLoading}
                    style={{
                      background: '#9e9e9e',
                      color: 'white',
                      border: 'none',
                      padding: '12px 24px',
                      borderRadius: '4px',
                      cursor: adjustmentLoading ? 'not-allowed' : 'pointer'
                    }}
                  >
                    Annuler
                  </button>
                )}

                {/* Bouton Initialiser le financement — toujours visible, actif uniquement après succès */}
                <button
                  onClick={() => navigate(`/employe/financements/init/${id}`)}
                  disabled={!adjustmentAccepted}
                  style={{
                    background: adjustmentAccepted ? 'rgb(189, 219, 66)' : '#e0e0e0',
                    color: adjustmentAccepted ? '#333' : '#aaa',
                    border: 'none',
                    padding: '12px 24px',
                    borderRadius: '4px',
                    cursor: adjustmentAccepted ? 'pointer' : 'not-allowed',
                    fontWeight: 'bold',
                    transition: 'all 0.2s'
                  }}
                >
                   Initialiser le financement
                </button>
              </div>

              {/* Message de succès inline */}
              {adjustmentAccepted && (
                <div style={{
                  background: '#e8f5e9',
                  color: '#2e7d32',
                  padding: '12px 16px',
                  marginTop: '16px',
                  borderRadius: '4px',
                  border: '1px solid #a5d6a7',
                  fontWeight: 500
                }}>
                   Demande acceptée avec succès. Cliquez sur "Initialiser le financement" pour continuer.
                </div>
              )}
            </div>
          )}

          {/* Success message after adjustment */}
          {!isClientView && adjustmentAccepted && demande.statut === 'ACCEPTEE' && (
            <div style={{
              background: '#e8f5e9',
              color: '#2e7d32',
              padding: '15px',
              marginBottom: '20px',
              borderRadius: '4px',
              border: '2px solid #4caf50'
            }}>
              <strong> Demande acceptée définitivement!</strong>
              <p style={{ margin: '10px 0' }}>Les données financières ont été ajustées et la demande est maintenant acceptée.</p>
            </div>
          )}

          <div className="details-grid">
            {/* Simulation Finale — Client uniquement, si disponible */}
            {isClientView && demande.finalSimulationUploaded && (
              <div className="detail-card final-simulation-card">
                <h2>Simulation Finale</h2>
                <p className="card-description">
                  Votre simulation finale est disponible. Consultez-la puis confirmez ou annulez votre demande.
                </p>
                <button className="btn-download" onClick={handleViewFinalSimulation}>
                  Voir la simulation finale
                </button>

                {/* Boutons confirmer/annuler — seulement si EN_ANALYSE + EN_ATTENTE */}
                {demande.statut === 'EN_ANALYSE' && demande.clientDecision === 'EN_ATTENTE' && (
                  <div className="final-sim-actions">
                    <button className="btn-accept" onClick={handleConfirmerDemande}>
                      Confirmer la demande
                    </button>
                    <button className="btn-refuse" onClick={handleAnnulerDemande}>
                      Annuler la demande
                    </button>
                  </div>
                )}

                {/* Décision déjà prise */}
                {demande.clientDecision === 'CONFIRMEE' && (
                  <p className="decision-badge decision-confirmed">Vous avez confirmé cette demande.</p>
                )}
                {demande.clientDecision === 'ANNULEE' && (
                  <p className="decision-badge decision-cancelled">Vous avez annulé cette demande.</p>
                )}
              </div>
            )}

            {/* Client Information */}
            <div className="detail-card">
              <h2>Informations Client</h2>
              <div className="info-grid">
                <div className="info-item">
                  <label>Nom</label>
                  <p>{demande.client?.nom || '-'}</p>
                </div>
                <div className="info-item">
                  <label>Prénom</label>
                  <p>{demande.client?.prenom || '-'}</p>
                </div>
                <div className="info-item">
                  <label>Email</label>
                  <p>{demande.client?.email || '-'}</p>
                </div>
                <div className="info-item">
                  <label>Téléphone</label>
                  <p>{demande.client?.telephone || '-'}</p>
                </div>
                <div className="info-item">
                  <label>CIN</label>
                  <p>{demande.client?.cin || 'N/A'}</p>
                </div>
              </div>
            </div>

            {/* Simulation Details */}
            <div className="detail-card">
              <h2>Simulation</h2>
              <div className="info-grid">
                <div className="info-item">
                  <label>Total Prix d’Acquisition</label>
                  <p className="montant">{formatMontant(demande.simulation?.totalPrixAcquisition)}</p>
                </div>
                <div className="info-item">
                  <label>Apport Propre</label>
                  <p className="montant">{formatMontant(demande.simulation?.apportPropre)}</p>
                </div>
                <div className="info-item">
                  <label>Revenu brut mensuel</label>
                  <p className="montant">{formatMontant(demande.simulation?.revenuMensuel)}</p>
                </div>
                <div className="info-item">
                  <label>Mensualité</label>
                  <p className="montant primary">{formatMontant(demande.simulation?.mensualite)}</p>
                </div>
                <div className="info-item">
                  <label>Mensualité autres financements</label>
                  <p className="montant">{formatMontant(demande.simulation?.mensualiteAutres)}</p>
                </div>
                <div className="info-item">
                  <label>Durée (années)</label>
                  <p>{demande.simulation?.dureeAnnees ?? '-'}</p>
                </div>
                <div className="info-item">
                  <label>Taux d'endettement</label>
                  <p>{demande.simulation?.tauxEndettement ? `${demande.simulation.tauxEndettement}%` : '-'}</p>
                </div>
                <div className="info-item">
                  <label>Type de Financement</label>
                  <p>{demande.typeFinancement || '-'}</p>
                </div>
              </div>
            </div>

            {/* Internal Comment - Employee Only */}
            {!isClientView && isEmployeeOwner() && (
              <div className="detail-card">
                <h2>Commentaire Interne</h2>
                <textarea
                  className="commentaire-input"
                  value={commentaire}
                  onChange={(e) => setCommentaire(e.target.value)}
                  placeholder="Ajouter un commentaire interne..."
                  rows="4"
                />
                <button className="btn-primary" onClick={handleSaveCommentaire}>
                  Enregistrer
                </button>
              </div>
            )}

            {/* Final Simulation Upload - Employee Only */}
            {!isClientView && isEmployeeOwner() && (
              <div className="detail-card">
                <h2>Simulation Finale (Interne)</h2>
                <p className="card-description">
                  Uploadez le résultat de la simulation finale validée
                </p>

                {/* Garde : upload uniquement si demande EN_ANALYSE */}
                {demande.statut !== 'EN_ANALYSE' ? (
                  <div style={{
                    background: '#fff3e0',
                    border: '1px solid #ff9800',
                    borderRadius: 6,
                    padding: '10px 14px',
                    fontSize: '0.88rem',
                    color: '#e65100'
                  }}>
                     La simulation finale ne peut être envoyée que lorsque la demande est
                    en cours d'analyse (<strong>EN_ANALYSE</strong>).
                    Statut actuel : <strong>{demande.statut}</strong>.
                    {demande.statut === 'BROUILLON' && (
                      <span> Veuillez d'abord cliquer sur <strong>"Mettre en analyse"</strong>.</span>
                    )}
                  </div>
                ) : demande.finalSimulationUploaded ? (
                  <div>
                    <p className="success-info">Simulation finale déjà uploadée.</p>
                    {demande.clientDecision === 'CONFIRMEE' && (
                      <p className="decision-badge decision-confirmed">Le client a confirmé la demande.</p>
                    )}
                    {demande.clientDecision === 'ANNULEE' && (
                      <p className="decision-badge decision-cancelled">Le client a annulé la demande.</p>
                    )}
                    {demande.clientDecision === 'EN_ATTENTE' && (
                      <p className="decision-badge decision-pending">En attente de la décision du client.</p>
                    )}
                    <button
                      className="btn-upload"
                      onClick={() => setShowUploadModal(true)}
                    >
                      Remplacer la simulation
                    </button>
                  </div>
                ) : (
                  <button
                    className="btn-upload"
                    onClick={() => setShowUploadModal(true)}
                  >
                    Uploader une simulation
                  </button>
                )}
              </div>
            )}
          </div>

          {/* Documents Section */}
          <div className="documents-section">
            <div className="documents-section-header">
              <h2>Documents</h2>
              <div className="document-filters">
                <label htmlFor="category-filter">Catégorie</label>
                <select
                  id="category-filter"
                  value={selectedCategory}
                  onChange={handleCategoryChange}
                >
                  <option value="">Toutes catégories</option>
                  {getCategoryOptions().map((category) => (
                    <option key={category} value={category}>
                      {typeDocumentService.getCategoryLabel(category, true)}
                    </option>
                  ))}
                </select>
              </div>
            </div>

            {documents.length === 0 ? (
              <div className="empty-state">
                <p>Aucun document a afficher</p>
                <p className="empty-state-hint">
                  {demande?.statut === 'BROUILLON' || demande?.statut === 'EN_ATTENTE_DOCUMENTS'
                    ? 'Les documents seront affichés ici. Veuillez rafraîchir la page.'
                    : 'Aucun document n\'a été uploadé pour cette demande.'}
                </p>
              </div>
            ) : (() => {
              const filteredDocuments = selectedCategory
                ? documents.filter((doc) => doc.category === selectedCategory)
                : documents;

              if (filteredDocuments.length === 0) {
                return <div className="empty-state">Aucun document dans cette catégorie</div>;
              }

              const groupedDocuments = filteredDocuments.reduce((groups, doc) => {
                const category = doc.category || 'AUTRES';
                if (!groups[category]) {
                  groups[category] = [];
                }
                groups[category].push(doc);
                return groups;
              }, {});

              return Object.entries(groupedDocuments).map(([category, docs]) => (
                <div key={category} className="document-category-group">
                  <h3 className="document-category-title">
                    {typeDocumentService.getCategoryLabel(category, true) || category}
                  </h3>
                  <div className="documents-grid">
                    {docs.map((doc) => (
                      <div key={doc.idDocument || doc.typeDocument} className={`document-card ${!doc.idDocument ? 'document-missing' : ''}`}>
                        <div className="document-header">
                          <h3>{doc.typeDocument || doc.nomDocument}</h3>
                          {doc.obligatoire && <span className="badge-obligatoire">Obligatoire</span>}
                          <span className={`doc-status ${getDocumentStatusClass(doc.statut)}`}>
                            {doc.statut === 'NON_UPLOADE' ? 'Non uploadé'
                              : doc.statut === 'MANQUANT' ? ' Manquant'
                              : doc.statut === 'REFUSE' ? ' Refusé'
                              : doc.statut === 'EXPIRE' ? ' Expiré'
                              : doc.statut === 'VALIDE' ? ' Validé'
                              : doc.statut === 'EN_VERIFICATION' ? ' En vérification'
                              : doc.statut === 'UPLOADE' ? ' Uploadé'
                              : doc.statut}
                          </span>
                        </div>
                        
                        {/* Document Info */}
                        <div className="document-info">
                          {doc.remarque && <p className="doc-remark">{doc.remarque}</p>}
                          {doc.dateUpload && (
                            <p className="doc-date">Uploadé le {formatDate(doc.dateUpload)}</p>
                          )}
                          {doc.commentaire && doc.statut === 'REFUSE' && (
                            <p className="doc-comment">Motif refus: {doc.commentaire}</p>
                          )}
                        </div>
                        
                        {/* Actions based on status and view */}
                        <div className="document-actions">
                          {/* Employee Only: Download/Validate/Reject/Mark Missing */}
                          {!isClientView && (
                            <>
                              {/* Download - toujours disponible pour consultation */}
                              {doc.idDocument && doc.fichierUrl && (
                                <button
                                  className="btn-download"
                                  onClick={() => handleDownloadDocument(doc)}
                                >
                                  Telecharger
                                </button>
                              )}

                              {/* Actions réservées au responsable de la demande */}
                              {isEmployeeOwner() && (
                                <>
                                  {/* Signal document manquant - only if NOT uploaded or MANQUANT */}
                                  {(!doc.idDocument || doc.statut === 'NON_UPLOADE') && (
                                    <button
                                      className="btn-mark-missing"
                                      onClick={() => handleMarkAsMissing(doc.typeDocumentId, doc.typeDocument || doc.nomDocument)}
                                    >
                                      Signal manquant
                                    </button>
                                  )}

                                  {/* Validate - uniquement si client a confirmé */}
                                  {doc.idDocument && doc.statut !== 'VALIDE' && doc.statut !== 'NON_UPLOADE'
                                    && demande.clientDecision === 'CONFIRMEE' && (
                                    <button className="btn-validate" onClick={() => handleValidateDocument(doc.idDocument)}>
                                      Valider
                                    </button>
                                  )}

                                  {/* Reject - uniquement si client a confirmé */}
                                  {doc.idDocument && doc.statut !== 'VALIDE' && doc.statut !== 'NON_UPLOADE'
                                    && doc.statut !== 'REFUSE' && demande.clientDecision === 'CONFIRMEE' && (
                                    <button className="btn-reject" onClick={() => handleRejectDocument(doc.idDocument)}>
                                      Refuser
                                    </button>
                                  )}

                                  {/* Message lecture seule — avant confirmation client */}
                                  {doc.idDocument && doc.statut !== 'NON_UPLOADE'
                                    && demande.clientDecision !== 'CONFIRMEE' && (
                                    <span style={{
                                      fontSize: '0.75rem',
                                      color: '#888',
                                      fontStyle: 'italic',
                                      display: 'block',
                                      marginTop: 4
                                    }}>
                                       En attente de confirmation client
                                    </span>
                                  )}
                                </>
                              )}

                              {/* Lecture seule — employé non responsable */}
                              {!isEmployeeOwner() && demande.employeId && (
                                <span style={{
                                  fontSize: '0.75rem',
                                  color: '#e65100',
                                  fontStyle: 'italic',
                                  display: 'block',
                                  marginTop: 4
                                }}>
                                   Consultation uniquement
                                </span>
                              )}
                            </>
                          )}

                          {/* Client Only: Upload/Re-upload */}
                          {isClientView && (
                            <>
                              {/* Télécharger si fichier disponible et non manquant */}
                              {doc.idDocument && doc.fichierUrl && doc.statut !== 'MANQUANT' && (
                                <button
                                  className="btn-download"
                                  onClick={() => handleDownloadDocument(doc)}
                                >
                                  Voir
                                </button>
                              )}

                              {/* Document NON_UPLOADE — upload initial */}
                              {doc.statut === 'NON_UPLOADE' && canModifyDemande() && (
                                <>
                                  {(demande.statut === 'EN_ANALYSE' || demande.statut === 'EN_ATTENTE_DOCUMENTS') && (
                                    <div style={{
                                      background: '#fff3e0',
                                      border: '1px solid #ff9800',
                                      borderRadius: 4,
                                      padding: '4px 8px',
                                      fontSize: '0.78rem',
                                      color: '#e65100',
                                      marginBottom: 6,
                                      fontWeight: 600
                                    }}>
                                       Document requis
                                    </div>
                                  )}
                                  <input
                                    type="file"
                                    accept=".pdf,.jpg,.jpeg,.png"
                                    style={{ display: 'none' }}
                                    id={`upload-${doc.typeDocumentId}`}
                                    onChange={(e) => {
                                      if (e.target.files[0]) {
                                        handleUploadMissingDocument(doc, e.target.files[0]);
                                      }
                                    }}
                                  />
                                  <button
                                    className="btn-upload-missing"
                                    style={{ background: '#ff9800', color: '#fff', fontWeight: 700 }}
                                    onClick={() => document.getElementById(`upload-${doc.typeDocumentId}`).click()}
                                  >
                                     Ajouter ce document
                                  </button>
                                </>
                              )}

                              {/* Document MANQUANT — signalé par l'employé, upload obligatoire */}
                              {doc.statut === 'MANQUANT' && (
                                <>
                                  <div style={{
                                    background: '#fce4ec',
                                    border: '1px solid #f48fb1',
                                    borderRadius: 4,
                                    padding: '4px 8px',
                                    fontSize: '0.78rem',
                                    color: '#880e4f',
                                    marginBottom: 6,
                                    fontWeight: 600
                                  }}>
                                     Document signalé manquant par l'employé
                                  </div>
                                  <input
                                    type="file"
                                    accept=".pdf,.jpg,.jpeg,.png"
                                    style={{ display: 'none' }}
                                    id={`manquant-${doc.typeDocumentId || doc.idDocument}`}
                                    onChange={(e) => {
                                      if (e.target.files[0]) {
                                        handleUploadMissingDocument(doc, e.target.files[0]);
                                      }
                                    }}
                                  />
                                  <button
                                    className="btn-upload-missing"
                                    style={{ background: '#e91e63', color: '#fff', fontWeight: 700 }}
                                    onClick={() => document.getElementById(`manquant-${doc.typeDocumentId || doc.idDocument}`).click()}
                                  >
                                     Uploader ce document
                                  </button>
                                </>
                              )}

                              {/* Document REFUSE — remplacement */}
                              {doc.idDocument && doc.statut === 'REFUSE' && (
                                <>
                                  <div style={{
                                    background: '#ffebee',
                                    border: '1px solid #ef9a9a',
                                    borderRadius: 4,
                                    padding: '4px 8px',
                                    fontSize: '0.78rem',
                                    color: '#c62828',
                                    marginBottom: 6,
                                    fontWeight: 600
                                  }}>
                                     Document refusé — remplacement requis
                                    {doc.commentaire && <span style={{ display: 'block', fontWeight: 400 }}>Motif : {doc.commentaire}</span>}
                                  </div>
                                  <input
                                    type="file"
                                    accept=".pdf,.jpg,.jpeg,.png"
                                    style={{ display: 'none' }}
                                    id={`replace-${doc.idDocument}`}
                                    onChange={(e) => {
                                      if (e.target.files[0]) {
                                        handleUploadMissingDocument(doc, e.target.files[0]);
                                      }
                                    }}
                                  />
                                  <button
                                    className="btn-modify"
                                    onClick={() => document.getElementById(`replace-${doc.idDocument}`).click()}
                                  >
                                     Remplacer
                                  </button>
                                </>
                              )}

                              {/* Document EXPIRE — re-upload */}
                              {doc.idDocument && doc.statut === 'EXPIRE' && (
                                <>
                                  <div style={{
                                    background: '#fff8e1',
                                    border: '1px solid #ffe082',
                                    borderRadius: 4,
                                    padding: '4px 8px',
                                    fontSize: '0.78rem',
                                    color: '#f57f17',
                                    marginBottom: 6,
                                    fontWeight: 600
                                  }}>
                                     Document expiré — nouvelle version requise
                                  </div>
                                  <input
                                    type="file"
                                    accept=".pdf,.jpg,.jpeg,.png"
                                    style={{ display: 'none' }}
                                    id={`expire-${doc.idDocument}`}
                                    onChange={(e) => {
                                      if (e.target.files[0]) {
                                        handleUploadMissingDocument(doc, e.target.files[0]);
                                      }
                                    }}
                                  />
                                  <button
                                    className="btn-modify"
                                    onClick={() => document.getElementById(`expire-${doc.idDocument}`).click()}
                                  >
                                     Mettre à jour
                                  </button>
                                </>
                              )}

                              {/* Document UPLOADE — modifier/supprimer (BROUILLON uniquement) */}
                              {doc.idDocument && doc.statut === 'UPLOADE' && demande.statut === 'BROUILLON' && (
                                <>
                                  <button
                                    className="btn-modify"
                                    onClick={() => handleModifyDocument(doc)}
                                  >
                                    Modifier
                                  </button>
                                  <button
                                    className="btn-delete"
                                    onClick={() => handleDeleteDocument(doc.idDocument)}
                                  >
                                    Supprimer
                                  </button>
                                </>
                              )}
                            </>
                          )}
                        </div>
                      </div>
                    ))}
                  </div>
                </div>
              ));
            })()}
          </div>
        </div>
      </div>

      {/* Upload Modal */}
      {showUploadModal && (
        <div className="modal-overlay" onClick={() => setShowUploadModal(false)}>
          <div className="modal-content" onClick={(e) => e.stopPropagation()}>
            <div className="modal-header">
              <h3>Uploader la Simulation Finale</h3>
              <button className="modal-close" onClick={() => setShowUploadModal(false)}>
                ×
              </button>
            </div>
            
            <div className="modal-body">
              <div className="upload-area">
                <input
                  type="file"
                  id="file-upload"
                  accept=".pdf,.jpg,.jpeg,.png"
                  onChange={(e) => setUploadFile(e.target.files[0])}
                  className="file-input"
                />
                <label htmlFor="file-upload" className="file-label">
                  {uploadFile ? uploadFile.name : 'Sélectionner un fichier (PDF ou image)'}
                </label>
              </div>
              
              <div className="form-group">
                <label>Commentaire (optionnel)</label>
                <textarea
                  className="comment-input"
                  value={uploadComment}
                  onChange={(e) => setUploadComment(e.target.value)}
                  placeholder="Ajouter une note..."
                  rows="3"
                />
              </div>
            </div>

            <div className="modal-footer">
              <button
                className="btn-secondary"
                onClick={() => setShowUploadModal(false)}
              >
                Annuler
              </button>
              <button
                className="btn-primary"
                onClick={handleUploadSimulation}
                disabled={!uploadFile}
              >
                Uploader
              </button>
            </div>
          </div>
        </div>
      )}

      {/* Refusal Modal - Employee Only */}
      {showRefusalModal && (
        <div className="modal-overlay">
          <div className="modal-content">
            <h3>Refuser la demande</h3>
            <p>Veuillez saisir le motif du refus. Ce commentaire sera transmis au client.</p>
            <div className="form-group">
              <label htmlFor="refusal-motif-details">
                Motif du refus <span className="required" style={{ color: '#eb5757' }}>*</span>
              </label>
              <textarea
                id="refusal-motif-details"
                className={`form-control${refusalMotifError ? ' error' : ''}`}
                style={{
                  width: '100%',
                  padding: '0.75rem',
                  border: `1px solid ${refusalMotifError ? '#eb5757' : '#e0e0e0'}`,
                  borderRadius: 6,
                  fontSize: '0.875rem',
                  fontFamily: 'inherit',
                  resize: 'vertical',
                  marginTop: '0.5rem'
                }}
                value={refusalMotif}
                onChange={(e) => {
                  setRefusalMotif(e.target.value);
                  if (refusalMotifError) setRefusalMotifError('');
                }}
                placeholder="Ex : Taux d'endettement trop élevé, documents insuffisants..."
                rows={4}
                autoFocus
              />
              {refusalMotifError && (
                <span style={{ display: 'block', marginTop: '0.4rem', fontSize: '0.8125rem', color: '#eb5757', fontWeight: 500 }}>
                  {refusalMotifError}
                </span>
              )}
            </div>
            <div className="modal-actions" style={{ display: 'flex', gap: '1rem', justifyContent: 'flex-end', marginTop: '1.5rem' }}>
              <button
                className="btn btn-secondary"
                onClick={() => setShowRefusalModal(false)}
              >
                Annuler
              </button>
              <button
                className="btn btn-danger"
                style={{ background: '#eb5757', color: '#fff', border: 'none', padding: '0.625rem 1.25rem', borderRadius: 6, fontWeight: 500, cursor: 'pointer' }}
                onClick={handleConfirmRefusal}
              >
                Confirmer le refus
              </button>
            </div>
          </div>
        </div>
      )}
    </div>
  );
};

export default DemandeDetails;
