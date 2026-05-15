import React, { useState, useEffect } from 'react';
import { useNavigate } from 'react-router-dom';
import EmployeSidebar from '../components/EmployeSidebar.jsx';
import EmployeHeader from '../components/EmployeHeader.jsx';
import employeService from '../services/employeService';
import './EmployeDashboard.css';

const PRIMARY = 'rgb(189, 219, 66)';

const EmployeFinancementsList = () => {
  const navigate = useNavigate();
  const [demandes, setDemandes] = useState([]);
  const [loading, setLoading] = useState(true);
  const [cinFilter, setCinFilter] = useState('');

  useEffect(() => {
    employeService.getDemandes({ statut: 'ACCEPTEE' })
      .then(data => setDemandes(data || []))
      .catch(() => setDemandes([]))
      .finally(() => setLoading(false));
  }, []);

  // Filtre CIN côté frontend
  const filtered = cinFilter.trim()
    ? demandes.filter(d => (d.cin || '').toLowerCase().includes(cinFilter.trim().toLowerCase()))
    : demandes;

  return (
    <div className="employe-dashboard">
      <EmployeSidebar />
      <div className="main-content">
        <EmployeHeader />
        <div className="dashboard-content">
          <h2 style={{ color: '#333', marginBottom: 20 }}>Gestion des financements</h2>

          {/* Filtre CIN */}
          <div style={{ marginBottom: 20 }}>
            <input
              type="text"
              value={cinFilter}
              onChange={e => setCinFilter(e.target.value)}
              placeholder="Rechercher par CIN client..."
              maxLength={8}
              style={{
                padding: '9px 14px',
                border: '1px solid #ddd',
                borderRadius: 8,
                fontSize: '0.9rem',
                width: 280,
                outline: 'none',
                boxShadow: '0 1px 3px rgba(0,0,0,0.06)',
              }}
            />
            {cinFilter && (
              <button
                onClick={() => setCinFilter('')}
                style={{ marginLeft: 8, background: 'none', border: 'none', cursor: 'pointer', color: '#888', fontSize: '0.85rem' }}
              >
                ✕ Effacer
              </button>
            )}
          </div>

          {loading && <p>Chargement...</p>}

          {!loading && filtered.length === 0 && (
            <div style={{ background: '#fff', borderRadius: 8, padding: 32, textAlign: 'center', color: '#888', boxShadow: '0 1px 4px rgba(0,0,0,0.08)' }}>
              {cinFilter ? `Aucun résultat pour le CIN "${cinFilter}".` : 'Aucune demande acceptée pour le moment.'}
            </div>
          )}

          {!loading && filtered.length > 0 && (
            <div style={{ background: '#fff', borderRadius: 8, boxShadow: '0 1px 4px rgba(0,0,0,0.08)', overflow: 'hidden' }}>
              <table style={{ width: '100%', borderCollapse: 'collapse', fontSize: '0.9rem' }}>
                <thead>
                  <tr style={{ background: '#f5f6fa' }}>
                    {['Client', 'CIN Client', 'Montant', 'Date', 'Action'].map(h => (
                      <th key={h} style={{ padding: '12px 16px', textAlign: 'left', fontWeight: 600, color: '#555', borderBottom: '2px solid #e0e0e0' }}>
                        {h}
                      </th>
                    ))}
                  </tr>
                </thead>
                <tbody>
                  {filtered.map(d => (
                    <tr key={d.idDemande} style={{ borderBottom: '1px solid #f0f0f0' }}>
                      <td style={{ padding: '12px 16px', fontWeight: 500 }}>
                        {d.clientPrenom || d.client?.prenom || ''} {d.clientNom || d.client?.nom || ''}
                      </td>
                      <td style={{ padding: '12px 16px', color: '#555' }}>
                        {d.cin || '—'}
                      </td>
                      <td style={{ padding: '12px 16px', fontWeight: 600, color: '#2e7d32' }}>
                        {d.montantFinance != null
                          ? Number(d.montantFinance).toLocaleString('fr-TN', { minimumFractionDigits: 2 }) + ' TND'
                          : '-'}
                      </td>
                      <td style={{ padding: '12px 16px', color: '#888' }}>
                        {d.dateCreation ? new Date(d.dateCreation).toLocaleDateString('fr-FR') : '-'}
                      </td>
                      <td style={{ padding: '12px 16px' }}>
                        <button
                          onClick={() => navigate(`/employe/financements/${d.idDemande}`)}
                          style={{
                            background: PRIMARY,
                            color: '#333',
                            border: 'none',
                            borderRadius: 6,
                            padding: '7px 16px',
                            fontWeight: 700,
                            cursor: 'pointer',
                            fontSize: '0.85rem',
                          }}
                        >
                          Gérer le financement
                        </button>
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          )}
        </div>
      </div>
    </div>
  );
};

export default EmployeFinancementsList;
