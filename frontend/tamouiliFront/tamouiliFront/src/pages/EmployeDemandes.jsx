import React, { useState, useEffect } from 'react';
import { useNavigate } from 'react-router-dom';
import employeService from '../services/employeService';
import EmployeSidebar from '../components/EmployeSidebar';
import EmployeHeader from '../components/EmployeHeader';
import './EmployeDemandes.css';

const EmployeDemandes = () => {
  const navigate = useNavigate();
  const user = JSON.parse(localStorage.getItem('user') || '{}');
  const currentEmployeeId = user.id;

  const [demandes, setDemandes] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState(null);
  const [successMessage, setSuccessMessage] = useState(null);

  // Filters
  const [filters, setFilters] = useState({
    statut: '',
    dateFrom: '',
    dateTo: '',
    montantMin: '',
    montantMax: '',
    telephone: ''
  });

  // Filtre local par ID (côté frontend)
  const [searchId, setSearchId] = useState('');

  // Confirmation modal state
  const [showConfirmModal, setShowConfirmModal] = useState(false);
  const [selectedAction, setSelectedAction] = useState(null);
  const [selectedDemande, setSelectedDemande] = useState(null);
  const [refusalComment, setRefusalComment] = useState('');
  const [refusalCommentError, setRefusalCommentError] = useState('');
  const [documentComment, setDocumentComment] = useState('');
  const [documentCommentError, setDocumentCommentError] = useState('');

  useEffect(() => {
    fetchDemandes();
  }, []);

  const fetchDemandes = async () => {
    try {
      setLoading(true);
      setError(null);
      
      // Build filters object (remove empty values)
      const activeFilters = {};
      if (filters.statut) activeFilters.statut = filters.statut;
      if (filters.dateFrom) activeFilters.dateFrom = filters.dateFrom;
      if (filters.dateTo) activeFilters.dateTo = filters.dateTo;
      if (filters.montantMin) activeFilters.montantMin = filters.montantMin;
      if (filters.montantMax) activeFilters.montantMax = filters.montantMax;
      if (filters.telephone) activeFilters.telephone = filters.telephone;
      
      const data = await employeService.getDemandes(activeFilters);
      setDemandes(data || []);
    } catch (err) {
      console.error('Error fetching demandes:', err);
      setError('Erreur lors du chargement des demandes');
    } finally {
      setLoading(false);
    }
  };

  const handleFilterChange = (e) => {
    const { name, value } = e.target;
    setFilters(prev => ({ ...prev, [name]: value }));
  };

  const applyFilters = (e) => {
    e.preventDefault();
    fetchDemandes();
  };

  const resetFilters = () => {
    setFilters({
      statut: '',
      dateFrom: '',
      dateTo: '',
      montantMin: '',
      montantMax: '',
      telephone: ''
    });
    setSearchId('');
    fetchDemandes();
  };

  const showConfirmation = (demande, action) => {
    console.log('🔍 Action clicked:', action, 'for demande:', demande);
    console.log('👤 Current employee ID:', currentEmployeeId);
    
    setSelectedDemande(demande);
    setSelectedAction(action);
    setRefusalComment('');
    setRefusalCommentError('');
    setDocumentComment('');
    setDocumentCommentError('');
    setShowConfirmModal(true);
  };

  const handleConfirmAction = async () => {
    console.log('🔍 handleConfirmAction called');
    console.log('  selectedAction:', selectedAction);
    console.log('  selectedDemande:', selectedDemande);
    console.log('  currentEmployeeId:', currentEmployeeId);
    
    // Validate refusal comment
    if (selectedAction === 'refuse' && (!refusalComment || refusalComment.trim() === '')) {
      setRefusalCommentError('Le commentaire est obligatoire pour un refus');
      return;
    }

    // Validate document comment
    if (selectedAction === 'request-documents' && (!documentComment || documentComment.trim() === '')) {
      setDocumentCommentError('Veuillez spécifier les documents manquants');
      return;
    }

    setShowConfirmModal(false);
    
    if (!selectedDemande || !selectedAction) return;

    try {
      setError(null);
      setSuccessMessage(null);

      if (selectedAction === 'start-analysis') {
        console.log('🚀 Calling startAnalysis with ID:', selectedDemande.idDemande);
        await employeService.startAnalysis(selectedDemande.idDemande);
        // Redirection directe vers la demande après mise en analyse
        navigate(`/employe/demandes/${selectedDemande.idDemande}`);
        return;
      } else if (selectedAction === 'refuse') {
        await employeService.takeDecision(selectedDemande.idDemande, 'REFUSEE', refusalComment.trim());
        setSuccessMessage('Demande refusée avec succès');
      } else if (selectedAction === 'request-documents') {
        await employeService.takeDecision(selectedDemande.idDemande, 'EN_ATTENTE_DOCUMENTS', documentComment.trim());
        setSuccessMessage('Documents supplémentaires demandés');
      }

      // Refresh list
      fetchDemandes();
    } catch (err) {
      console.error('Error performing action:', err);
      const errorMsg = err.response?.data?.message || 'Une erreur est survenue';
      setError(errorMsg);
    }
  };

  const formatMontant = (montant) => {
    if (!montant) return '-';
    return new Intl.NumberFormat('fr-TN', {
      style: 'currency',
      currency: 'TND',
    }).format(montant);
  };

  const formatDate = (dateString) => {
    if (!dateString) return '-';
    return new Date(dateString).toLocaleDateString('fr-FR');
  };

  const getStatusBadgeClass = (statut) => {
    const classes = {
      BROUILLON: 'status-brouillon',
      EN_ANALYSE: 'status-analyse',
      EN_ATTENTE_DOCUMENTS: 'status-documents',
      CLIENT_CONFIRME: 'status-client-confirme',
      ACCEPTEE: 'status-acceptee',
      REFUSEE: 'status-refusee',
    };
    return classes[statut] || '';
  };

  const getStatusText = (statut) => {
    const texts = {
      BROUILLON: 'Brouillon',
      EN_ANALYSE: 'En analyse',
      EN_ATTENTE_DOCUMENTS: 'En attente documents',
      CLIENT_CONFIRME: 'Confirmée par client',
      ACCEPTEE: 'Acceptée',
      REFUSEE: 'Refusée',
    };
    return texts[statut] || statut;
  };

  const isOwner = (demande) => {
    return demande.employeId === currentEmployeeId;
  };

  if (loading) {
    return (
      <div className="employe-demandes">
        <EmployeSidebar />
        <div className="main-content">
          <EmployeHeader />
          <div className="loading-container">
            <div className="spinner"></div>
            <p>Chargement des demandes...</p>
          </div>
        </div>
      </div>
    );
  }

  return (
    <div className="employe-demandes">
      <EmployeSidebar />
      <div className="main-content">
        <EmployeHeader />
        
        <div className="demandes-content">
          <div className="page-header">
            <h1>Gestion des Demandes</h1>
            <p className="page-subtitle">Gérez et suivez toutes les demandes de financement</p>
          </div>

          {error && (
            <div className="alert alert-error">
              {error}
              <button onClick={() => setError(null)} className="close-alert">x</button>
            </div>
          )}

          {successMessage && (
            <div className="alert alert-success">
              {successMessage}
              <button onClick={() => setSuccessMessage(null)} className="close-alert">x</button>
            </div>
          )}

          {/* Filters Section */}
          <div className="filters-section">
            <form onSubmit={applyFilters} className="filters-form">
              <div className="filters-grid">
                <div className="filter-group">
                  <label>ID Demande</label>
                  <input
                    type="number"
                    value={searchId}
                    onChange={(e) => setSearchId(e.target.value)}
                    placeholder="Ex: 25"
                  />
                </div>

                <div className="filter-group">
                  <label>Statut</label>
                  <select name="statut" value={filters.statut} onChange={handleFilterChange}>
                    <option value="">Tous</option>
                    <option value="BROUILLON">Brouillon</option>
                    <option value="EN_ANALYSE">En analyse</option>
                    <option value="EN_ATTENTE_DOCUMENTS">En attente documents</option>
                    <option value="CLIENT_CONFIRME">Confirmée par client</option>
                    <option value="ACCEPTEE">Acceptée</option>
                    <option value="REFUSEE">Refusée</option>
                  </select>
                </div>

                <div className="filter-group">
                  <label>Téléphone</label>
                  <input
                    type="text"
                    name="telephone"
                    value={filters.telephone}
                    onChange={handleFilterChange}
                    placeholder="Rechercher par téléphone"
                  />
                </div>

                <div className="filter-group">
                  <label>Date début</label>
                  <input
                    type="date"
                    name="dateFrom"
                    value={filters.dateFrom}
                    onChange={handleFilterChange}
                  />
                </div>

                <div className="filter-group">
                  <label>Date fin</label>
                  <input
                    type="date"
                    name="dateTo"
                    value={filters.dateTo}
                    onChange={handleFilterChange}
                  />
                </div>

                <div className="filter-group">
                  <label>Montant min</label>
                  <input
                    type="number"
                    name="montantMin"
                    value={filters.montantMin}
                    onChange={handleFilterChange}
                    placeholder="0"
                  />
                </div>

                <div className="filter-group">
                  <label>Montant max</label>
                  <input
                    type="number"
                    name="montantMax"
                    value={filters.montantMax}
                    onChange={handleFilterChange}
                    placeholder="∞"
                  />
                </div>
              </div>

              <div className="filters-actions">
                <button type="submit" className="btn btn-primary">
                  Filtrer
                </button>
                <button type="button" className="btn btn-secondary" onClick={resetFilters}>
                  Reinitialiser
                </button>
              </div>
            </form>
          </div>

          <div className="demandes-table-container">
            <table className="demandes-table">
              <thead>
                <tr>
                  <th>ID</th>
                  <th>Client</th>
                  <th>Téléphone</th>
                  <th>Montant</th>
                  <th>Date</th>
                  <th>Statut</th>
                  <th>Actions</th>
                </tr>
              </thead>
              <tbody>
                {demandes.length === 0 ? (
                  <tr>
                    <td colSpan="6" className="no-data">
                      Aucune demande trouvée
                    </td>
                  </tr>
                ) : (
                  demandes
                    .filter(d => !searchId || String(d.idDemande) === searchId.trim())
                    .map((demande) => (
                    <tr key={demande.idDemande}>
                      <td>#{demande.idDemande}</td>
                      <td>
                        <div className="client-info">
                          <span className="client-name">
                            {demande.clientNom} {demande.clientPrenom}
                          </span>
                        </div>
                      </td>
                      <td>{demande.clientTelephone || '-'}</td>
                      <td className="montant-cell">
                        {formatMontant(demande.montantFinance || demande.prixVehicule)}
                      </td>
                      <td>{formatDate(demande.dateCreation)}</td>
                      <td>
                        <span className={`status-badge ${getStatusBadgeClass(demande.statut)}`}>
                          {getStatusText(demande.statut)}
                        </span>
                      </td>
                      <td className="actions-cell">
                        {/* CASE 1: BROUILLON - Show "Mettre en analyse" button */}
                        {demande.statut === 'BROUILLON' && (
                          <button
                            className="btn btn-primary btn-sm"
                            onClick={() => showConfirmation(demande, 'start-analysis')}
                          >
                            Mettre en analyse
                          </button>
                        )}

                        {/* CASE 2: EN_ANALYSE - Check ownership */}
                        {demande.statut === 'EN_ANALYSE' && (
                          <>
                            {isOwner(demande) ? (
                              <div className="action-buttons">
                                <button
                                  className="btn btn-success btn-sm"
                                  onClick={() => navigate(`/employe/demandes/${demande.idDemande}?action=accept`)}
                                >
                                  Accepter
                                </button>
                                <button
                                  className="btn btn-danger btn-sm"
                                  onClick={() => showConfirmation(demande, 'refuse')}
                                >
                                  Refuser
                                </button>
                              </div>
                            ) : (
                              <div className="not-owner-message">
                                <span>
                                  Prise en charge par {demande.employePrenom} {demande.employeNom}
                                </span>
                              </div>
                            )}
                          </>
                        )}

                        {/* CASE 3: EN_ATTENTE_DOCUMENTS - Owner can still act */}
                        {demande.statut === 'EN_ATTENTE_DOCUMENTS' && (
                          <>
                            {isOwner(demande) ? (
                              <div className="action-buttons">
                                <button
                                  className="btn btn-success btn-sm"
                                  onClick={() => navigate(`/employe/demandes/${demande.idDemande}?action=accept`)}
                                >
                                  Accepter
                                </button>
                                <button
                                  className="btn btn-danger btn-sm"
                                  onClick={() => showConfirmation(demande, 'refuse')}
                                >
                                  Refuser
                                </button>
                              </div>
                            ) : (
                              <div className="not-owner-message">
                                <span>
                                  Prise en charge par {demande.employePrenom} {demande.employeNom}
                                </span>
                              </div>
                            )}
                          </>
                        )}

                        {/* CASE 4: CLIENT_CONFIRME - Accepter (ouvre formulaire ajustement) + Refuser */}
                        {demande.statut === 'CLIENT_CONFIRME' && (
                          <div className="action-buttons">
                            <button
                              className="btn btn-success btn-sm"
                              onClick={() => navigate(`/employe/demandes/${demande.idDemande}?action=accept`)}
                            >
                              Accepter
                            </button>
                            <button
                              className="btn btn-danger btn-sm"
                              onClick={() => showConfirmation(demande, 'refuse')}
                            >
                              Refuser
                            </button>
                          </div>
                        )}

                        {/* CASE 5: ACCEPTEE or REFUSEE - Only view details */}
                        {(demande.statut === 'ACCEPTEE' || demande.statut === 'REFUSEE') && (
                          <button
                            className="btn btn-secondary btn-sm"
                            onClick={() => navigate(`/employe/demandes/${demande.idDemande}`)}
                          >
                            Voir details
                          </button>
                        )}

                        {/* Always allow viewing details for non-final states */}
                        {demande.statut !== 'ACCEPTEE' && demande.statut !== 'REFUSEE' && (
                          <button
                            className="btn btn-link btn-sm"
                            onClick={() => navigate(`/employe/demandes/${demande.idDemande}`)}
                          >
                            Details
                          </button>
                        )}
                      </td>
                    </tr>
                  ))
                )}
              </tbody>
            </table>
          </div>
        </div>
      </div>

      {/* Confirmation Modal */}
      {showConfirmModal && (
        <div className="modal-overlay">
          <div className="modal-content">
            <h3>Confirmation</h3>
            <p>
              {selectedAction === 'start-analysis' && 'Mettre cette demande en analyse ?'}
              {selectedAction === 'refuse' && 'Refuser cette demande ?'}
              {selectedAction === 'request-documents' && 'Demander des documents supplémentaires ?'}
            </p>

            {/* Refusal Comment Field */}
            {selectedAction === 'refuse' && (
              <div className="form-group">
                <label htmlFor="refusal-comment">Commentaire <span className="required">*</span></label>
                <textarea
                  id="refusal-comment"
                  className={`form-control ${refusalCommentError ? 'error' : ''}`}
                  value={refusalComment}
                  onChange={(e) => {
                    setRefusalComment(e.target.value);
                    if (refusalCommentError) setRefusalCommentError('');
                  }}
                  placeholder="Veuillez saisir la raison du refus..."
                  rows="4"
                  autoFocus
                />
                {refusalCommentError && (
                  <span className="error-message">{refusalCommentError}</span>
                )}
              </div>
            )}

            {/* Document Request Comment Field */}
            {selectedAction === 'request-documents' && (
              <div className="form-group">
                <label htmlFor="document-comment">Documents manquants <span className="required">*</span></label>
                <textarea
                  id="document-comment"
                  className={`form-control ${documentCommentError ? 'error' : ''}`}
                  value={documentComment}
                  onChange={(e) => {
                    setDocumentComment(e.target.value);
                    if (documentCommentError) setDocumentCommentError('');
                  }}
                  placeholder="Veuillez lister les documents manquants (ex: CIN, Bulletin de paie, etc.)..."
                  rows="4"
                  autoFocus
                />
                {documentCommentError && (
                  <span className="error-message">{documentCommentError}</span>
                )}
              </div>
            )}

            <div className="modal-actions">
              <button
                className="btn btn-secondary"
                onClick={() => setShowConfirmModal(false)}
              >
                Annuler
              </button>
              <button
                className={`btn ${selectedAction === 'refuse' ? 'btn-danger' : selectedAction === 'request-documents' ? 'btn-warning' : 'btn-primary'}`}
                onClick={handleConfirmAction}
              >
                Confirmer
              </button>
            </div>
          </div>
        </div>
      )}
    </div>
  );
};

export default EmployeDemandes;
