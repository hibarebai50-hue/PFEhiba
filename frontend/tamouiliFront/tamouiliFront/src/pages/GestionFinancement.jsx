import React, { useState, useEffect, useRef } from 'react';
import { useParams } from 'react-router-dom';
import EmployeSidebar from '../components/EmployeSidebar.jsx';
import EmployeHeader from '../components/EmployeHeader.jsx';
import financementService from '../services/financementService';
import './EmployeDashboard.css';

const PRIMARY = 'rgb(189, 219, 66)';

const BADGE_STYLES = {
  EN_ATTENTE: { background: '#e0e0e0', color: '#555' },
  EN_ATTENTE_VERIFICATION: { background: '#ff9800', color: '#fff' },
  PAYEE: { background: '#4caf50', color: '#fff' },
  EN_RETARD: { background: '#f44336', color: '#fff' },
};

const Badge = ({ status }) => {
  const style = BADGE_STYLES[status] || { background: '#ccc', color: '#333' };
  return (
    <span style={{ ...style, padding: '3px 10px', borderRadius: '12px', fontSize: '0.78rem', fontWeight: 600, display: 'inline-block' }}>
      {status?.replace(/_/g, ' ')}
    </span>
  );
};

const fmt = (val) =>
  val != null ? Number(val).toLocaleString('fr-TN', { minimumFractionDigits: 2, maximumFractionDigits: 2 }) + ' TND' : '-';

const MAX_FILE_SIZE = 5 * 1024 * 1024;
const ALLOWED_TYPES = ['application/pdf', 'image/jpeg', 'image/png'];

const GestionFinancement = () => {
  const { demandeId } = useParams();
  const [financement, setFinancement] = useState(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState(null);
  const [actionMsg, setActionMsg] = useState(null);
  const [fileErrors, setFileErrors] = useState({});
  const fileInputRefs = useRef({});

  useEffect(() => {
    loadFinancement();
  }, [demandeId]);

  const loadFinancement = async () => {
    setLoading(true);
    setError(null);
    try {
      const res = await financementService.getFinancementEmploye(demandeId);
      setFinancement(res.data);
    } catch (err) {
      setError('Financement non trouvé pour cette demande.');
    } finally {
      setLoading(false);
    }
  };

  const handleConfirmer = async (echeanceId) => {
    try {
      await financementService.confirmerPaiement(financement.idFinancement, echeanceId);
      setActionMsg('Paiement confirmé avec succès.');
      loadFinancement();
    } catch (err) {
      setActionMsg(err.response?.data?.message || 'Erreur lors de la confirmation.');
    }
  };

  const handleFileChange = (echeanceId, file) => {
    const errors = {};
    if (!file) return;
    if (!ALLOWED_TYPES.includes(file.type)) {
      errors[echeanceId] = 'Type non accepté. Formats : PDF, JPEG, PNG.';
    } else if (file.size > MAX_FILE_SIZE) {
      errors[echeanceId] = 'Fichier trop volumineux (max 5 Mo).';
    }
    setFileErrors(prev => ({ ...prev, [echeanceId]: errors[echeanceId] || null }));
  };

  const handleUploadRecu = async (echeanceId) => {
    const input = fileInputRefs.current[echeanceId];
    if (!input || !input.files[0]) return;
    const file = input.files[0];

    if (!ALLOWED_TYPES.includes(file.type)) {
      setFileErrors(prev => ({ ...prev, [echeanceId]: 'Type non accepté. Formats : PDF, JPEG, PNG.' }));
      return;
    }
    if (file.size > MAX_FILE_SIZE) {
      setFileErrors(prev => ({ ...prev, [echeanceId]: 'Fichier trop volumineux (max 5 Mo).' }));
      return;
    }

    const formData = new FormData();
    formData.append('file', file);
    try {
      await financementService.uploadRecu(financement.idFinancement, echeanceId, formData);
      setActionMsg('Reçu uploadé avec succès.');
      setFileErrors(prev => ({ ...prev, [echeanceId]: null }));
      loadFinancement();
    } catch (err) {
      setActionMsg(err.response?.data?.message || 'Erreur lors de l\'upload.');
    }
  };

  const handleDownloadRecu = async (echeanceId) => {
    try {
      const res = await financementService.downloadRecuEmploye(financement.idFinancement, echeanceId);
      const url = window.URL.createObjectURL(new Blob([res.data]));
      const a = document.createElement('a');
      a.href = url;
      a.download = `recu_tranche_${echeanceId}.pdf`;
      a.click();
      window.URL.revokeObjectURL(url);
    } catch {
      setActionMsg('Reçu non disponible.');
    }
  };

  // Calcul statut global côté frontend
  const statutGlobal = financement?.echeanciers?.length > 0
    ? (financement.echeanciers.every(e => e.etatPaiement === 'PAYEE') ? 'SOLDE' : 'EN_COURS')
    : null;

  return (
    <div className="employe-dashboard">
      <EmployeSidebar />
      <div className="main-content">
        <EmployeHeader />
        <div className="dashboard-content">
          <h2 style={{ color: '#333', marginBottom: 24 }}>Gestion du financement — Demande #{demandeId}</h2>

          {actionMsg && (
            <div style={{ background: '#e8f5e9', border: '1px solid #a5d6a7', borderRadius: 6, padding: '10px 16px', marginBottom: 16, color: '#2e7d32' }}>
              {actionMsg}
              <button onClick={() => setActionMsg(null)} style={{ float: 'right', background: 'none', border: 'none', cursor: 'pointer', fontWeight: 700 }}>×</button>
            </div>
          )}

          {loading && <p>Chargement...</p>}
          {error && <div style={{ background: '#ffebee', border: '1px solid #ef9a9a', borderRadius: 6, padding: '10px 16px', color: '#c62828' }}>{error}</div>}

          {financement && (
            <>
              {/* Carte récapitulative */}
              <div style={{ background: '#fff', borderRadius: 8, padding: 24, marginBottom: 24, boxShadow: '0 1px 4px rgba(0,0,0,0.08)' }}>
                <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', borderBottom: `3px solid ${PRIMARY}`, paddingBottom: 8, marginBottom: 16 }}>
                  <h3 style={{ margin: 0 }}>Informations générales</h3>
                  {statutGlobal && (
                    <span style={{
                      background: statutGlobal === 'SOLDE' ? '#4caf50' : '#2196f3',
                      color: '#fff', padding: '4px 14px', borderRadius: 12, fontWeight: 700, fontSize: '0.85rem'
                    }}>
                      {statutGlobal}
                    </span>
                  )}
                </div>
                <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(200px, 1fr))', gap: 16 }}>
                  <InfoItem label="N° Financement" value={`#${financement.idFinancement}`} />
                  <InfoItem label="Client" value={`${financement.clientNom || ''} ${financement.clientPrenom || ''}`} />
                  <InfoItem label="Date de début" value={financement.dateDebut ? new Date(financement.dateDebut).toLocaleDateString('fr-FR') : '-'} />
                  <InfoItem label="Montant financé" value={fmt(financement.montant)} />
                  <InfoItem label="Durée" value={financement.duree ? `${financement.duree} mois` : '-'} />
                  <InfoItem label="Mensualité" value={fmt(financement.mensualite)} />
                </div>
              </div>

              {/* Tableau des tranches */}
              <div style={{ background: '#fff', borderRadius: 8, padding: 24, boxShadow: '0 1px 4px rgba(0,0,0,0.08)' }}>
                <h3 style={{ marginTop: 0, borderBottom: `3px solid ${PRIMARY}`, paddingBottom: 8 }}>Tranches de remboursement</h3>
                <div style={{ overflowX: 'auto' }}>
                  <table style={{ width: '100%', borderCollapse: 'collapse', fontSize: '0.9rem' }}>
                    <thead>
                      <tr style={{ background: '#f5f6fa' }}>
                        {['N°', 'Date échéance', 'Montant', 'Statut', 'Actions'].map(h => (
                          <th key={h} style={{ padding: '10px 12px', textAlign: 'left', fontWeight: 600, color: '#555', borderBottom: '2px solid #e0e0e0' }}>{h}</th>
                        ))}
                      </tr>
                    </thead>
                    <tbody>
                      {(financement.echeanciers || []).map((e, idx) => (
                        <tr key={e.idEcheance} style={{ borderBottom: '1px solid #f0f0f0' }}>
                          <td style={{ padding: '10px 12px' }}>{idx + 1}</td>
                          <td style={{ padding: '10px 12px' }}>{e.dateEcheance ? new Date(e.dateEcheance).toLocaleDateString('fr-FR') : '-'}</td>
                          <td style={{ padding: '10px 12px' }}>{fmt(e.montantEcheance)}</td>
                          <td style={{ padding: '10px 12px' }}>
                            <Badge status={e.etatPaiement} />
                            {e.etatPaiement === 'EN_RETARD' && (
                              <div style={{ fontSize: '0.75rem', color: '#f44336', marginTop: 4 }}>
                                Retard détecté
                              </div>
                            )}
                          </td>
                          <td style={{ padding: '10px 12px' }}>
                            {e.etatPaiement === 'EN_ATTENTE_VERIFICATION' && (
                              <button onClick={() => handleConfirmer(e.idEcheance)} style={btnStyle(PRIMARY)}>
                                Confirmer paiement
                              </button>
                            )}
                            {e.etatPaiement === 'PAYEE' && (
                              <div style={{ display: 'flex', flexDirection: 'column', gap: 6 }}>
                                <div style={{ display: 'flex', alignItems: 'center', gap: 8 }}>
                                  <input
                                    type="file"
                                    accept=".pdf,.jpg,.jpeg,.png"
                                    ref={el => fileInputRefs.current[e.idEcheance] = el}
                                    onChange={ev => handleFileChange(e.idEcheance, ev.target.files[0])}
                                    style={{ fontSize: '0.8rem' }}
                                  />
                                  <button onClick={() => handleUploadRecu(e.idEcheance)} style={btnStyle('#2196f3')}>
                                    Uploader reçu
                                  </button>
                                </div>
                                {fileErrors[e.idEcheance] && (
                                  <span style={{ color: '#f44336', fontSize: '0.75rem' }}>{fileErrors[e.idEcheance]}</span>
                                )}
                                <button onClick={() => handleDownloadRecu(e.idEcheance)} style={{ ...btnStyle('#4caf50'), marginTop: 2 }}>
                                  Télécharger reçu
                                </button>
                              </div>
                            )}
                          </td>
                        </tr>
                      ))}
                    </tbody>
                  </table>
                </div>
              </div>
            </>
          )}
        </div>
      </div>
    </div>
  );
};

const InfoItem = ({ label, value }) => (
  <div>
    <div style={{ fontSize: '0.78rem', color: '#888', marginBottom: 2 }}>{label}</div>
    <div style={{ fontWeight: 600, color: '#333', fontSize: '1rem' }}>{value}</div>
  </div>
);

const btnStyle = (bg) => ({
  background: bg,
  color: bg === PRIMARY ? '#333' : '#fff',
  border: 'none',
  borderRadius: 6,
  padding: '6px 14px',
  cursor: 'pointer',
  fontWeight: 600,
  fontSize: '0.82rem',
  whiteSpace: 'nowrap',
});

export default GestionFinancement;
