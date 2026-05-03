import React, { useState, useEffect } from 'react';
import { useParams, useNavigate } from 'react-router-dom';
import EmployeSidebar from '../components/EmployeSidebar.jsx';
import EmployeHeader from '../components/EmployeHeader.jsx';
import financementService from '../services/financementService';
import employeService from '../services/employeService';

const PRIMARY = 'rgb(189, 219, 66)';

const InitFinancement = () => {
  const { demandeId } = useParams();
  const navigate = useNavigate();

  const [demande, setDemande] = useState(null);
  const [loading, setLoading] = useState(true);
  const [submitting, setSubmitting] = useState(false);
  const [error, setError] = useState(null);

  const [form, setForm] = useState({
    duree: '',
    taux: '',
  });

  useEffect(() => {
    employeService.getDemandeById(demandeId)
      .then(data => {
        setDemande(data);
        // Préremplir la durée depuis la simulation si disponible
        if (data?.simulation?.dureeAnnees) {
          setForm(prev => ({
            ...prev,
            duree: String(data.simulation.dureeAnnees * 12),
          }));
        }
      })
      .catch(() => setError('Impossible de charger la demande.'))
      .finally(() => setLoading(false));
  }, [demandeId]);

  const handleChange = (e) => {
    const { name, value } = e.target;
    setForm(prev => ({ ...prev, [name]: value }));
  };

  const handleSubmit = async (e) => {
    e.preventDefault();
    setError(null);

    const duree = parseInt(form.duree, 10);
    const taux = parseFloat(form.taux);

    if (!duree || duree <= 0) {
      setError('La durée doit être un entier positif (en mois).');
      return;
    }
    if (!taux || taux <= 0 || taux > 100) {
      setError('Le taux annuel doit être compris entre 0 et 100.');
      return;
    }

    setSubmitting(true);
    try {
      await financementService.initFinancement(demandeId, { duree, taux });
      navigate(`/employe/financements/${demandeId}`);
    } catch (err) {
      const msg = err.response?.data?.message || err.message || 'Erreur lors de la création du financement.';
      setError(msg);
    } finally {
      setSubmitting(false);
    }
  };

  const fmt = (val) =>
    val != null
      ? Number(val).toLocaleString('fr-TN', { minimumFractionDigits: 2, maximumFractionDigits: 2 }) + ' TND'
      : '-';

  return (
    <div className="employe-dashboard" style={{ display: 'flex', minHeight: '100vh' }}>
      <EmployeSidebar />
      <div className="main-content">
        <EmployeHeader />
        <div className="dashboard-content" style={{ maxWidth: 600, margin: '32px auto', padding: '0 16px' }}>

          <button
            onClick={() => navigate(`/employe/demandes/${demandeId}`)}
            style={{ background: 'none', border: 'none', cursor: 'pointer', color: '#555', marginBottom: 16, fontSize: '0.9rem' }}
          >
            ← Retour à la demande
          </button>

          <h2 style={{ color: '#333', marginBottom: 8 }}>
            Initialiser le financement — Demande #{demandeId}
          </h2>

          {loading && <p>Chargement...</p>}

          {!loading && demande && (
            <div style={{ background: '#f5f6fa', borderRadius: 8, padding: 16, marginBottom: 24, fontSize: '0.9rem' }}>
              <strong>Récapitulatif de la demande</strong>
              <div style={{ display: 'grid', gridTemplateColumns: '1fr 1fr', gap: 8, marginTop: 8 }}>
                <div><span style={{ color: '#888' }}>Client :</span> {demande.clientPrenom} {demande.clientNom}</div>
                <div><span style={{ color: '#888' }}>Montant financé :</span> {fmt(demande.montantFinance)}</div>
                <div><span style={{ color: '#888' }}>Mensualité estimée :</span> {fmt(demande.mensualiteEstimee)}</div>
                <div><span style={{ color: '#888' }}>Durée simulation :</span> {demande.simulation?.dureeAnnees ? `${demande.simulation.dureeAnnees} ans` : '-'}</div>
              </div>
            </div>
          )}

          {error && (
            <div style={{ background: '#ffebee', border: '1px solid #ef9a9a', borderRadius: 6, padding: '10px 16px', color: '#c62828', marginBottom: 16 }}>
              {error}
            </div>
          )}

          {!loading && (
            <form onSubmit={handleSubmit} style={{ background: '#fff', borderRadius: 8, padding: 24, boxShadow: '0 1px 4px rgba(0,0,0,0.08)' }}>
              <h3 style={{ marginTop: 0, borderBottom: `3px solid ${PRIMARY}`, paddingBottom: 8, marginBottom: 20 }}>
                Paramètres du financement
              </h3>

              <div style={{ marginBottom: 16 }}>
                <label style={{ display: 'block', fontWeight: 600, marginBottom: 6, color: '#444' }}>
                  Durée (en mois) *
                </label>
                <input
                  type="number"
                  name="duree"
                  value={form.duree}
                  onChange={handleChange}
                  min="1"
                  max="360"
                  placeholder="Ex: 60"
                  required
                  style={{ width: '100%', padding: '10px 12px', border: '1px solid #ddd', borderRadius: 6, fontSize: '1rem', boxSizing: 'border-box' }}
                />
                <small style={{ color: '#888' }}>Nombre de mensualités (ex: 60 pour 5 ans)</small>
              </div>

              <div style={{ marginBottom: 24 }}>
                <label style={{ display: 'block', fontWeight: 600, marginBottom: 6, color: '#444' }}>
                  Taux d'intérêt annuel (%) *
                </label>
                <input
                  type="number"
                  name="taux"
                  value={form.taux}
                  onChange={handleChange}
                  min="0.01"
                  max="100"
                  step="0.01"
                  placeholder="Ex: 7.5"
                  required
                  style={{ width: '100%', padding: '10px 12px', border: '1px solid #ddd', borderRadius: 6, fontSize: '1rem', boxSizing: 'border-box' }}
                />
                <small style={{ color: '#888' }}>Taux annuel en pourcentage (ex: 7.5 pour 7,5%)</small>
              </div>

              {/* Aperçu mensualité calculée */}
              {form.duree && form.taux && demande?.montantFinance && (() => {
                const P = Number(demande.montantFinance);
                const r = parseFloat(form.taux) / 100 / 12;
                const n = parseInt(form.duree, 10);
                if (P > 0 && r > 0 && n > 0) {
                  const M = P * (r * Math.pow(1 + r, n)) / (Math.pow(1 + r, n) - 1);
                  return (
                    <div style={{ background: '#f0f7e6', border: `1px solid ${PRIMARY}`, borderRadius: 6, padding: '10px 16px', marginBottom: 20 }}>
                      <strong>Mensualité calculée :</strong>{' '}
                      {M.toLocaleString('fr-TN', { minimumFractionDigits: 2, maximumFractionDigits: 2 })} TND
                    </div>
                  );
                }
                return null;
              })()}

              <div style={{ display: 'flex', gap: 12 }}>
                <button
                  type="submit"
                  disabled={submitting}
                  style={{
                    background: PRIMARY,
                    color: '#333',
                    border: 'none',
                    borderRadius: 6,
                    padding: '12px 28px',
                    fontWeight: 700,
                    fontSize: '1rem',
                    cursor: submitting ? 'not-allowed' : 'pointer',
                    opacity: submitting ? 0.7 : 1,
                  }}
                >
                  {submitting ? 'Création en cours...' : '✅ Créer le financement'}
                </button>
                <button
                  type="button"
                  onClick={() => navigate(`/employe/demandes/${demandeId}`)}
                  style={{
                    background: '#e0e0e0',
                    color: '#333',
                    border: 'none',
                    borderRadius: 6,
                    padding: '12px 20px',
                    fontWeight: 600,
                    cursor: 'pointer',
                  }}
                >
                  Annuler
                </button>
              </div>
            </form>
          )}
        </div>
      </div>
    </div>
  );
};

export default InitFinancement;
