import React, { useState, useEffect } from 'react';
import { useNavigate } from 'react-router-dom';
import Header from '../components/Header.jsx';
import Sidebar from '../components/Sidebar.jsx';
import Footer from '../components/Footer.jsx';
import financementService from '../services/financementService';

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
    <span style={{
      ...style,
      padding: '3px 10px',
      borderRadius: '12px',
      fontSize: '0.78rem',
      fontWeight: 600,
      display: 'inline-block',
    }}>
      {status?.replace(/_/g, ' ')}
    </span>
  );
};

const fmt = (val) =>
  val != null ? Number(val).toLocaleString('fr-TN', { minimumFractionDigits: 2, maximumFractionDigits: 2 }) + ' TND' : '-';

const SuiviFinancement = () => {
  const [financement, setFinancement] = useState(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState(null);
  const [actionMsg, setActionMsg] = useState(null);
  const [isSidebarOpen, setIsSidebarOpen] = useState(false);

  useEffect(() => {
    loadFinancement();
  }, []);

  const loadFinancement = async () => {
    setLoading(true);
    setError(null);
    try {
      const res = await financementService.getMyFinancement();
      setFinancement(res.data);
    } catch (err) {
      if (err.response?.status === 404) {
        setFinancement(null);
      } else {
        setError('Erreur lors du chargement du financement.');
      }
    } finally {
      setLoading(false);
    }
  };

  const handleDeclarer = async (echeanceId) => {
    try {
      await financementService.declarerPaiement(financement.idFinancement, echeanceId);
      setActionMsg('Paiement déclaré avec succès.');
      loadFinancement();
    } catch (err) {
      setActionMsg(err.response?.data?.message || 'Erreur lors de la déclaration.');
    }
  };

  const handleDemanderRecu = async (echeanceId) => {
    try {
      await financementService.demanderRecu(financement.idFinancement, echeanceId);
      setActionMsg('Demande de reçu envoyée.');
    } catch (err) {
      setActionMsg(err.response?.data?.message || 'Erreur lors de la demande.');
    }
  };

  const handleDownloadRecu = async (echeanceId) => {
    try {
      const res = await financementService.downloadRecuClient(financement.idFinancement, echeanceId);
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

  return (
    <div style={{ minHeight: '100vh', display: 'flex', flexDirection: 'column', background: '#f5f6fa' }}>
      <Header onMenuClick={() => setIsSidebarOpen(true)} />
      <Sidebar isOpen={isSidebarOpen} onClose={() => setIsSidebarOpen(false)} />

      <main style={{ flex: 1, maxWidth: 1100, margin: '32px auto', padding: '0 16px', width: '100%' }}>
        <h2 style={{ color: '#333', marginBottom: 24 }}>Suivi de mon financement</h2>

        {actionMsg && (
          <div style={{ background: '#e8f5e9', border: '1px solid #a5d6a7', borderRadius: 6, padding: '10px 16px', marginBottom: 16, color: '#2e7d32' }}>
            {actionMsg}
            <button onClick={() => setActionMsg(null)} style={{ float: 'right', background: 'none', border: 'none', cursor: 'pointer', fontWeight: 700 }}>×</button>
          </div>
        )}

        {loading && <p>Chargement...</p>}

        {!loading && !financement && !error && (
          <div style={{ background: '#fff', borderRadius: 8, padding: 32, textAlign: 'center', color: '#888', boxShadow: '0 1px 4px rgba(0,0,0,0.08)' }}>
            Vous n'avez actuellement aucun financement en cours.
          </div>
        )}

        {error && (
          <div style={{ background: '#ffebee', border: '1px solid #ef9a9a', borderRadius: 6, padding: '10px 16px', color: '#c62828' }}>
            {error}
          </div>
        )}

        {financement && (
          <>
            {/* Carte récapitulative */}
            <div style={{ background: '#fff', borderRadius: 8, padding: 24, marginBottom: 24, boxShadow: '0 1px 4px rgba(0,0,0,0.08)' }}>
              <h3 style={{ marginTop: 0, borderBottom: `3px solid ${PRIMARY}`, paddingBottom: 8 }}>Informations générales</h3>
              <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(200px, 1fr))', gap: 16 }}>
                <InfoItem label="N° Financement" value={`#${financement.idFinancement}`} />
                <InfoItem label="Date de début" value={financement.dateDebut ? new Date(financement.dateDebut).toLocaleDateString('fr-FR') : '-'} />
                <InfoItem label="Montant financé" value={fmt(financement.montant)} />
                <InfoItem label="Apport" value={fmt(financement.apport)} />
                <InfoItem label="Durée" value={financement.duree ? `${financement.duree} mois` : '-'} />
                <InfoItem label="Mensualité" value={fmt(financement.mensualite)} />
                <InfoItem label="Montant restant" value={fmt(financement.montantRestant)} highlight />
              </div>
            </div>

            {/* Tableau des tranches */}
            <div style={{ background: '#fff', borderRadius: 8, padding: 24, marginBottom: 24, boxShadow: '0 1px 4px rgba(0,0,0,0.08)' }}>
              <h3 style={{ marginTop: 0, borderBottom: `3px solid ${PRIMARY}`, paddingBottom: 8 }}>Tableau des tranches</h3>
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
                    {(financement.echeanciers || []).map((e) => (
                      <tr key={e.idEcheance} style={{ borderBottom: '1px solid #f0f0f0' }}>
                        <td style={{ padding: '10px 12px' }}>{e.numeroTranche}</td>
                        <td style={{ padding: '10px 12px' }}>{e.dateEcheance ? new Date(e.dateEcheance).toLocaleDateString('fr-FR') : '-'}</td>
                        <td style={{ padding: '10px 12px' }}>{fmt(e.montantEcheance)}</td>
                        <td style={{ padding: '10px 12px' }}>
                          <Badge status={e.etatPaiement} />
                          {e.etatPaiement === 'EN_RETARD' && e.commissionRetard != null && (
                            <div style={{ fontSize: '0.75rem', color: '#f44336', marginTop: 4 }}>
                              Commission retard : {fmt(e.commissionRetard)}
                            </div>
                          )}
                        </td>
                        <td style={{ padding: '10px 12px' }}>
                          {e.etatPaiement === 'EN_ATTENTE' && (
                            <button onClick={() => handleDeclarer(e.idEcheance)} style={btnStyle(PRIMARY)}>
                              Déclarer paiement
                            </button>
                          )}
                          {e.etatPaiement === 'EN_ATTENTE_VERIFICATION' && (
                            <button onClick={() => handleDemanderRecu(e.idEcheance)} style={btnStyle('#ff9800')}>
                              Demander le reçu
                            </button>
                          )}
                          {e.etatPaiement === 'PAYEE' && e.hasRecu && (
                            <button onClick={() => handleDownloadRecu(e.idEcheance)} style={btnStyle('#4caf50')}>
                              Télécharger reçu
                            </button>
                          )}
                        </td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
            </div>

            {/* Historique des paiements */}
            <div style={{ background: '#fff', borderRadius: 8, padding: 24, boxShadow: '0 1px 4px rgba(0,0,0,0.08)' }}>
              <h3 style={{ marginTop: 0, borderBottom: `3px solid ${PRIMARY}`, paddingBottom: 8 }}>Historique des paiements</h3>
              {(!financement.paiements || financement.paiements.length === 0) ? (
                <p style={{ color: '#888', textAlign: 'center' }}>Aucun paiement enregistré.</p>
              ) : (
                <div style={{ overflowX: 'auto' }}>
                  <table style={{ width: '100%', borderCollapse: 'collapse', fontSize: '0.9rem' }}>
                    <thead>
                      <tr style={{ background: '#f5f6fa' }}>
                        {['Date', 'Montant', 'Statut', 'Reçu'].map(h => (
                          <th key={h} style={{ padding: '10px 12px', textAlign: 'left', fontWeight: 600, color: '#555', borderBottom: '2px solid #e0e0e0' }}>{h}</th>
                        ))}
                      </tr>
                    </thead>
                    <tbody>
                      {financement.paiements.map((p) => (
                        <tr key={p.idPaiement} style={{ borderBottom: '1px solid #f0f0f0' }}>
                          <td style={{ padding: '10px 12px' }}>{p.datePaiement ? new Date(p.datePaiement).toLocaleDateString('fr-FR') : '-'}</td>
                          <td style={{ padding: '10px 12px' }}>{fmt(p.montantPaye)}</td>
                          <td style={{ padding: '10px 12px' }}><Badge status={p.statutPaiement} /></td>
                          <td style={{ padding: '10px 12px' }}>
                            {p.hasRecu ? <span style={{ color: '#4caf50' }}>Disponible</span> : <span style={{ color: '#aaa' }}>-</span>}
                          </td>
                        </tr>
                      ))}
                    </tbody>
                  </table>
                </div>
              )}
            </div>
          </>
        )}
      </main>

      <Footer />
    </div>
  );
};

const InfoItem = ({ label, value, highlight }) => (
  <div>
    <div style={{ fontSize: '0.78rem', color: '#888', marginBottom: 2 }}>{label}</div>
    <div style={{ fontWeight: 600, color: highlight ? 'rgb(189, 219, 66)' : '#333', fontSize: '1rem' }}>{value}</div>
  </div>
);

const btnStyle = (bg) => ({
  background: bg,
  color: bg === 'rgb(189, 219, 66)' ? '#333' : '#fff',
  border: 'none',
  borderRadius: 6,
  padding: '6px 14px',
  cursor: 'pointer',
  fontWeight: 600,
  fontSize: '0.82rem',
  whiteSpace: 'nowrap',
});

export default SuiviFinancement;
