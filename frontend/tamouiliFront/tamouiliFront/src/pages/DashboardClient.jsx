import React, { useState, useEffect } from 'react';
import { useNavigate } from 'react-router-dom';
import { useTranslation } from 'react-i18next';
import { useAuth } from '../context/AuthContext';
import demandeService from '../services/demandeService';
import Header from '../components/Header.jsx';
import Sidebar from '../components/Sidebar.jsx';
import Footer from '../components/Footer.jsx';
import BackButton from '../components/BackButton.jsx';
import './Dashboard.css';

const DashboardClient = () => {
  const navigate = useNavigate();
  const { t, i18n } = useTranslation();
  const { user, isAuthenticated } = useAuth();
  const isRTL = i18n.language === 'ar';
  const isFrench = i18n.language === 'fr';
  const [isSidebarOpen, setIsSidebarOpen] = useState(false);
  const [demandes, setDemandes] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  useEffect(() => {
    if (isAuthenticated && user) {
      fetchDemandes();
    }
  }, [isAuthenticated, user]);

  const fetchDemandes = async () => {
    try {
      setLoading(true);
      const response = await demandeService.getClientDemandes();
      setDemandes(response);
    } catch (err) {
      console.error('Error fetching demandes:', err);
      setError(isFrench ? 'Erreur lors du chargement des demandes' : 'خطأ أثناء تحميل الطلبات');
    } finally {
      setLoading(false);
    }
  };

  const getStatusColor = (statut) => {
    const colors = {
      'BROUILLON': '#ffc107',
      'EN_ATTENTE_DOCUMENTS': '#17a2b8',
      'EN_VERIFICATION': '#007bff',
      'ACCEPTEE': '#28a745',
      'REFUSEE': '#dc3545'
    };
    return colors[statut] || '#6c757d';
  };

  const getStatusLabel = (statut) => {
    const labels = {
      'BROUILLON': isFrench ? 'Brouillon' : 'مسودة',
      'EN_ATTENTE_DOCUMENTS': isFrench ? 'En attente de documents' : 'في انتظار الوثائق',
      'EN_VERIFICATION': isFrench ? 'En vérification' : 'قيد التحقق',
      'ACCEPTEE': isFrench ? 'Acceptée' : 'مقبول',
      'REFUSEE': isFrench ? 'Refusée' : 'مرفوض'
    };
    return labels[statut] || statut;
  };

  const handleContinueDemande = (demandeId) => {
    navigate(`/client/demandes/${demandeId}`);
  };

  const handleViewDemande = (demandeId) => {
    navigate(`/client/demandes/${demandeId}`);
  };

  const handleDeleteDemande = async (demandeId, statut) => {
    const confirmMessage = isFrench 
      ? 'Êtes-vous sûr de vouloir annuler cette demande ?'
      : 'هل أنت متأكد من إلغاء هذا الطلب؟';
    
    if (!window.confirm(confirmMessage)) {
      return;
    }

    try {
      await demandeService.deleteDemande(demandeId);
      
      // Remove from UI
      setDemandes(prev => prev.filter(d => d.idDemande !== demandeId));
      
      const successMessage = isFrench 
        ? 'Demande supprimée avec succès'
        : 'تم حذف الطلب بنجاح';
      
      alert(successMessage);
    } catch (err) {
      console.error('Error deleting demande:', err);
      const errorMessage = err.response?.data?.message || 
        (isFrench ? 'Erreur lors de la suppression' : 'خطأ أثناء الحذف');
      alert(errorMessage);
    }
  };

  const handleNewDemande = () => {
    navigate('/ajout-demande');
  };

  return (
    <div className={`dashboard-client-page ${isRTL ? 'rtl' : ''}`}>
      <Header 
        onMenuClick={() => setIsSidebarOpen(true)}
        isRTL={isRTL}
      />

      <Sidebar 
        isOpen={isSidebarOpen}
        onClose={() => setIsSidebarOpen(false)}
      />

      <main className="main-content">
        <div className="dashboard-container">
          {/* Back Button */}
          <BackButton />
          
          {/* Personalized Welcome */}
          <div className="welcome-section">
            <h1>
              {isFrench ? `Bienvenue Mr/Mme ${user?.prenom} ${user?.nom}` : `مرحبا ${user?.nom} ${user?.prenom}`} 👋
            </h1>
            <p className="welcome-subtitle">
              {isFrench 
                ? 'Votre espace personnel Banque Zitouna - Tamouili' 
                : 'مساحتك الشخصية في مصرف الزيتونة - تمويلى'}
            </p>
          </div>

          {/* Quick Actions */}
          <div className="quick-actions">
            <button className="action-btn primary" onClick={handleNewDemande}>
              <span className="action-icon">➕</span>
              <span>{isFrench ? 'Nouvelle demande' : 'طلب جديد'}</span>
            </button>
            <button className="action-btn secondary" onClick={() => navigate('/simulation')}>
              <span className="action-icon">🧮</span>
              <span>{isFrench ? 'Simulation' : 'محاكاة'}</span>
            </button>
          </div>

          {/* Demandes Section */}
          <div className="demandes-section">
            <h2>{isFrench ? 'Mes Demandes' : 'طلباتي'}</h2>

            {loading ? (
              <div className="loading-state">
                <div className="spinner"></div>
                <p>{isFrench ? 'Chargement...' : 'جاري التحميل...'}</p>
              </div>
            ) : error ? (
              <div className="error-state">
                <p>{error}</p>
              </div>
            ) : demandes.length === 0 ? (
              <div className="empty-state">
                <span className="empty-icon">📄</span>
                <h3>{isFrench ? 'Aucune demande' : 'لا توجد طلبات'}</h3>
                <p>{isFrench ? 'Commencez par créer une nouvelle demande' : 'ابدأ بإنشاء طلب جديد'}</p>
                <button className="btn-primary" onClick={handleNewDemande}>
                  {isFrench ? 'Créer une demande' : 'إنشاء طلب'}
                </button>
              </div>
            ) : (
              <div className="demandes-list">
                {demandes.map(demande => (
                  <div key={demande.idDemande} className="demande-card">
                    <div className="demande-header">
                      <div className="demande-id">
                        {isFrench ? 'Demande' : 'طلب'} #{demande.idDemande}
                      </div>
                      <span 
                        className="status-badge" 
                        style={{ backgroundColor: getStatusColor(demande.statut) }}
                      >
                        {getStatusLabel(demande.statut)}
                      </span>
                    </div>

                    <div className="demande-body">
                      <div className="demande-info">
                        <div className="info-row">
                          <span className="info-label">{isFrench ? 'Type' : 'النوع'}:</span>
                          <span className="info-value">
                            {demande.typeFinancement === 'VOITURE_NEUVE' 
                              ? (isFrench ? 'Voiture Neuve' : 'سيارة جديدة')
                              : (isFrench ? 'Voiture Occasion' : 'سيارة مستعملة')}
                          </span>
                        </div>
                        <div className="info-row">
                          <span className="info-label">{isFrench ? 'Date' : 'التاريخ'}:</span>
                          <span className="info-value">
                            {new Date(demande.dateCreation).toLocaleDateString(isFrench ? 'fr-FR' : 'ar-TN')}
                          </span>
                        </div>
                        <div className="info-row">
                          <span className="info-label">{isFrench ? 'Montant' : 'المبلغ'}:</span>
                          <span className="info-value">
                            {demande.montantFinance?.toFixed(2)} {isFrench ? 'DT' : 'د.ت'}
                          </span>
                        </div>
                      </div>
                    </div>

                    <div className="demande-actions">
                      <button 
                        className="btn-action view"
                        onClick={() => handleViewDemande(demande.idDemande)}
                        title={isFrench ? 'Voir détails' : 'عرض التفاصيل'}
                      >
                        👁️ {isFrench ? 'Voir' : 'عرض'}
                      </button>
                      
                      {demande.statut === 'BROUILLON' && (
                        <button 
                          className="btn-action continue"
                          onClick={() => handleContinueDemande(demande.idDemande)}
                        >
                          📤 {isFrench ? 'Continuer' : 'متابعة'}
                        </button>
                      )}
                      
                      {(demande.statut === 'BROUILLON' || demande.statut === 'EN_ATTENTE_DOCUMENTS') && (
                        <button 
                          className="btn-action delete"
                          onClick={() => handleDeleteDemande(demande.idDemande, demande.statut)}
                          title={isFrench ? 'Annuler la demande' : 'إلغاء الطلب'}
                        >
                          ❌ {isFrench ? 'Annuler' : 'إلغاء'}
                        </button>
                      )}
                    </div>
                  </div>
                ))}
              </div>
            )}
          </div>
        </div>
      </main>

      <Footer />
    </div>
  );
};

export default DashboardClient;
