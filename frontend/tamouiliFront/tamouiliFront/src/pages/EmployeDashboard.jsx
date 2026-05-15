import React, { useState, useEffect, useCallback } from 'react';
import { useNavigate } from 'react-router-dom';
import {
  LineChart, Line, PieChart, Pie, BarChart, Bar,
  XAxis, YAxis, CartesianGrid, Tooltip, Legend,
  ResponsiveContainer, Cell, LabelList
} from 'recharts';
import employeService from '../services/employeService';
import EmployeSidebar from '../components/EmployeSidebar';
import EmployeHeader from '../components/EmployeHeader';
import './EmployeDashboard.css';

// ─── Palette ────────────────────────────────────────────────────────────────
const GREEN      = '#2e7d32';
const GREEN_LIGHT= '#4caf50';
const GREEN_PALE = '#e8f5e9';
const PIE_COLORS = ['#4caf50', '#ef5350', '#ff9800', '#42a5f5', '#ab47bc'];

// ─── Helpers ─────────────────────────────────────────────────────────────────
const fmt = (n) =>
  new Intl.NumberFormat('fr-TN', { minimumFractionDigits: 0, maximumFractionDigits: 0 }).format(n ?? 0);

const fmtDT = (n) =>
  new Intl.NumberFormat('fr-TN', { minimumFractionDigits: 0, maximumFractionDigits: 0 }).format(n ?? 0) + ' DT';

const fmtDate = (d) => d ? new Date(d).toLocaleDateString('fr-FR') : '—';

const toISO = (d) => d?.toISOString().split('T')[0];

// Compute start/end from a preset key
const presetRange = (key) => {
  const now = new Date();
  const today = new Date(now.getFullYear(), now.getMonth(), now.getDate());
  switch (key) {
    case 'today':
      return { start: today, end: today };
    case '7d': {
      const s = new Date(today); s.setDate(s.getDate() - 6);
      return { start: s, end: today };
    }
    case '30d': {
      const s = new Date(today); s.setDate(s.getDate() - 29);
      return { start: s, end: today };
    }
    case 'month': {
      const s = new Date(now.getFullYear(), now.getMonth(), 1);
      return { start: s, end: today };
    }
    default:
      return { start: null, end: null }; // all time
  }
};

const labelForPreset = (key, customStart, customEnd) => {
  if (key === 'custom' && customStart && customEnd)
    return `${fmtDate(customStart)} – ${fmtDate(customEnd)}`;
  const map = { today: "Aujourd'hui", '7d': '7 derniers jours', '30d': '30 derniers jours', month: 'Ce mois', all: 'Toutes périodes' };
  return map[key] || '';
};

// ─── Status badge config ──────────────────────────────────────────────────────
const BADGE = {
  ACCEPTEE:              { label: 'Acceptée',         bg: '#e8f5e9', color: '#2e7d32' },
  REFUSEE:               { label: 'Refusée',          bg: '#ffebee', color: '#c62828' },
  EN_ATTENTE_DOCUMENTS:  { label: 'En attente',       bg: '#fff8e1', color: '#f57f17' },
  EN_ANALYSE:            { label: 'En analyse',       bg: '#e3f2fd', color: '#1565c0' },
  BROUILLON:             { label: 'Brouillon',        bg: '#f3e5f5', color: '#6a1b9a' },
  COMPLEMENT_DEMANDE:    { label: 'Complément',       bg: '#e0f7fa', color: '#00695c' },
};

const StatusBadge = ({ statut }) => {
  const cfg = BADGE[statut] || { label: statut, bg: '#f5f5f5', color: '#555' };
  return (
    <span style={{
      display: 'inline-block', padding: '3px 10px', borderRadius: 20,
      fontSize: 12, fontWeight: 600, background: cfg.bg, color: cfg.color
    }}>
      {cfg.label}
    </span>
  );
};

// ─── Skeleton card ────────────────────────────────────────────────────────────
const Skeleton = ({ h = 20, w = '100%', mb = 8 }) => (
  <div style={{ height: h, width: w, background: '#e0e0e0', borderRadius: 6, marginBottom: mb, animation: 'pulse 1.4s ease-in-out infinite' }} />
);

// ─── Custom Pie label ─────────────────────────────────────────────────────────
const renderPieLabel = ({ cx, cy, midAngle, innerRadius, outerRadius, percent, name, value }) => {
  if (percent < 0.05) return null;
  const RADIAN = Math.PI / 180;
  const radius = innerRadius + (outerRadius - innerRadius) * 0.55;
  const x = cx + radius * Math.cos(-midAngle * RADIAN);
  const y = cy + radius * Math.sin(-midAngle * RADIAN);
  return (
    <text x={x} y={y} fill="white" textAnchor="middle" dominantBaseline="central" fontSize={12} fontWeight={700}>
      {`${(percent * 100).toFixed(0)}%`}
    </text>
  );
};

// ─── Custom Tooltip ───────────────────────────────────────────────────────────
const CustomTooltipLine = ({ active, payload, label }) => {
  if (!active || !payload?.length) return null;
  return (
    <div style={{ background: '#fff', border: '1px solid #e0e0e0', borderRadius: 8, padding: '10px 14px', boxShadow: '0 4px 12px rgba(0,0,0,0.1)' }}>
      <p style={{ margin: 0, fontWeight: 700, color: '#333', marginBottom: 4 }}>{label}</p>
      {payload.map((p, i) => (
        <p key={i} style={{ margin: 0, color: p.color, fontSize: 13 }}>{p.name} : <strong>{fmt(p.value)}</strong></p>
      ))}
    </div>
  );
};

const CustomTooltipBar = ({ active, payload, label }) => {
  if (!active || !payload?.length) return null;
  return (
    <div style={{ background: '#fff', border: '1px solid #e0e0e0', borderRadius: 8, padding: '10px 14px', boxShadow: '0 4px 12px rgba(0,0,0,0.1)' }}>
      <p style={{ margin: 0, fontWeight: 700, color: '#333', marginBottom: 4 }}>{label}</p>
      {payload.map((p, i) => (
        <p key={i} style={{ margin: 0, color: p.color, fontSize: 13 }}>{p.name} : <strong>{fmtDT(p.value)}</strong></p>
      ))}
    </div>
  );
};

// ─── KPI Card ─────────────────────────────────────────────────────────────────
const KpiCard = ({ icon, title, value, sub, accent, loading }) => (
  <div className="kpi-card" style={{ borderTop: `4px solid ${accent}` }}>
    <div className="kpi-icon" style={{ background: accent + '22', color: accent }}>{icon}</div>
    <div className="kpi-body">
      {loading ? (
        <><Skeleton h={32} w="60%" mb={8} /><Skeleton h={14} w="80%" /></>
      ) : (
        <>
          <div className="kpi-value">{value}</div>
          <div className="kpi-title">{title}</div>
          <div className="kpi-sub">{sub}</div>
        </>
      )}
    </div>
  </div>
);

// ─── Main Component ───────────────────────────────────────────────────────────
const EmployeDashboard = () => {
  const navigate = useNavigate();

  // Period state
  const [preset, setPreset]           = useState('30d');
  const [customStart, setCustomStart] = useState('');
  const [customEnd, setCustomEnd]     = useState('');

  // Data state
  const [stats, setStats]               = useState(null);
  const [monthlyStats, setMonthlyStats] = useState([]);
  const [recentDemandes, setRecentDemandes] = useState([]);
  const [loading, setLoading]           = useState(true);
  const [chartsLoading, setChartsLoading] = useState(false);

  // Derive actual date range
  const getRange = useCallback(() => {
    if (preset === 'custom') {
      return { start: customStart || null, end: customEnd || null };
    }
    if (preset === 'all') return { start: null, end: null };
    const { start, end } = presetRange(preset);
    return { start: toISO(start), end: toISO(end) };
  }, [preset, customStart, customEnd]);

  const fetchAll = useCallback(async () => {
    const { start, end } = getRange();
    setChartsLoading(true);
    try {
      const [statsData, monthlyData, recentData] = await Promise.all([
        employeService.getStatsSummary(start, end),
        employeService.getMonthlyStats(start, end),
        employeService.getRecentDemandes(),
      ]);
      setStats(statsData);
      setMonthlyStats(monthlyData || []);
      setRecentDemandes(recentData || []);
    } catch (e) {
      console.error(e);
    } finally {
      setLoading(false);
      setChartsLoading(false);
    }
  }, [getRange]);

  useEffect(() => { fetchAll(); }, [fetchAll]);

  // Pie data
  const pieData = [
    { name: 'Acceptées',  value: stats?.acceptees  || 0 },
    { name: 'Refusées',   value: stats?.refusees   || 0 },
    { name: 'En attente', value: (stats?.enAttente || 0) + (stats?.enAnalyse || 0) },
  ].filter(d => d.value > 0);

  const totalPie = pieData.reduce((s, d) => s + d.value, 0);

  const periodLabel = labelForPreset(preset, customStart, customEnd);

  // ─── Render ────────────────────────────────────────────────────────────────
  return (
    <div className="employe-dashboard">
      <EmployeSidebar />
      <div className="main-content">
        <EmployeHeader />

        <div className="dashboard-content">

          {/* ── Header ── */}
          <div className="db-header">
            <div>
              <h1 className="db-title">Tableau de Bord</h1>
              <p className="db-subtitle">Vue d'ensemble des activités de financement</p>
            </div>

            {/* ── Period Filter ── */}
            <div className="period-filter">
              {['today', '7d', '30d', 'month', 'all', 'custom'].map(k => (
                <button
                  key={k}
                  className={`period-btn ${preset === k ? 'active' : ''}`}
                  onClick={() => setPreset(k)}
                >
                  {{ today: "Auj.", '7d': '7j', '30d': '30j', month: 'Ce mois', all: 'Tout', custom: 'Perso.' }[k]}
                </button>
              ))}
            </div>
          </div>

          {/* ── Custom date picker ── */}
          {preset === 'custom' && (
            <div className="custom-range">
              <label>Du
                <input type="date" value={customStart} onChange={e => setCustomStart(e.target.value)} />
              </label>
              <label>Au
                <input type="date" value={customEnd} onChange={e => setCustomEnd(e.target.value)} />
              </label>
              <button className="apply-btn" onClick={fetchAll}>Appliquer</button>
            </div>
          )}

          {/* ── KPI Cards ── */}
          <div className="kpi-grid">
            <KpiCard
              loading={loading}
              icon={<svg width="22" height="22" fill="none" viewBox="0 0 24 24" stroke="currentColor"><path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2} d="M9 12h6m-6 4h6m2 5H7a2 2 0 01-2-2V5a2 2 0 012-2h5.586a1 1 0 01.707.293l5.414 5.414a1 1 0 01.293.707V19a2 2 0 01-2 2z" /></svg>}
              title="Total Demandes"
              value={fmt(stats?.totalDemandes)}
              sub={periodLabel}
              accent="#1565c0"
            />
            <KpiCard
              loading={loading}
              icon={<svg width="22" height="22" fill="none" viewBox="0 0 24 24" stroke="currentColor"><path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2} d="M9 12l2 2 4-4m6 2a9 9 0 11-18 0 9 9 0 0118 0z" /></svg>}
              title="Acceptées"
              value={fmt(stats?.acceptees)}
              sub={`Taux : ${stats?.tauxAcceptation ?? 0}%`}
              accent={GREEN}
            />
            <KpiCard
              loading={loading}
              icon={<svg width="22" height="22" fill="none" viewBox="0 0 24 24" stroke="currentColor"><path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2} d="M10 14l2-2m0 0l2-2m-2 2l-2-2m2 2l2 2m7-2a9 9 0 11-18 0 9 9 0 0118 0z" /></svg>}
              title="Refusées"
              value={fmt(stats?.refusees)}
              sub="Demandes rejetées"
              accent="#c62828"
            />
            <KpiCard
              loading={loading}
              icon={<svg width="22" height="22" fill="none" viewBox="0 0 24 24" stroke="currentColor"><path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2} d="M12 8c-1.657 0-3 .895-3 2s1.343 2 3 2 3 .895 3 2-1.343 2-3 2m0-8c1.11 0 2.08.402 2.599 1M12 8V7m0 1v8m0 0v1m0-1c-1.11 0-2.08-.402-2.599-1M21 12a9 9 0 11-18 0 9 9 0 0118 0z" /></svg>}
              title="Montant Financé"
              value={fmtDT(stats?.montantTotalFinance)}
              sub="Financements validés"
              accent="#e65100"
            />
          </div>

          {/* ── Charts row ── */}
          <div className="charts-row">

            {/* Line chart */}
            <div className="chart-card">
              <div className="chart-header">
                <h3>Demandes par période</h3>
                <span className="chart-badge">{periodLabel}</span>
              </div>
              {chartsLoading ? (
                <div className="chart-skeleton"><Skeleton h={220} /></div>
              ) : monthlyStats.length === 0 ? (
                <div className="no-data">Aucune donnée pour cette période</div>
              ) : (
                <ResponsiveContainer width="100%" height={240}>
                  <LineChart data={monthlyStats} margin={{ top: 10, right: 20, left: 0, bottom: 0 }}>
                    <CartesianGrid strokeDasharray="3 3" stroke="#f0f0f0" />
                    <XAxis dataKey="mois" tick={{ fontSize: 12, fill: '#888' }} />
                    <YAxis tick={{ fontSize: 12, fill: '#888' }} allowDecimals={false} />
                    <Tooltip content={<CustomTooltipLine />} />
                    <Line
                      type="monotone" dataKey="nombreDemandes" name="Demandes"
                      stroke={GREEN_LIGHT} strokeWidth={2.5} dot={{ r: 4, fill: GREEN_LIGHT }}
                      activeDot={{ r: 6 }}
                    />
                  </LineChart>
                </ResponsiveContainer>
              )}
            </div>

            {/* Pie chart */}
            <div className="chart-card">
              <div className="chart-header">
                <h3>Répartition par statut</h3>
                <span className="chart-badge">{periodLabel}</span>
              </div>
              {chartsLoading ? (
                <div className="chart-skeleton"><Skeleton h={220} /></div>
              ) : pieData.length === 0 ? (
                <div className="no-data">Aucune donnée pour cette période</div>
              ) : (
                <div style={{ display: 'flex', alignItems: 'center', gap: 16 }}>
                  <ResponsiveContainer width="55%" height={220}>
                    <PieChart>
                      <Pie data={pieData} cx="50%" cy="50%" outerRadius={90}
                        dataKey="value" labelLine={false} label={renderPieLabel}>
                        {pieData.map((_, i) => <Cell key={i} fill={PIE_COLORS[i % PIE_COLORS.length]} />)}
                      </Pie>
                      <Tooltip formatter={(v, n) => [`${v} (${totalPie ? ((v/totalPie)*100).toFixed(0) : 0}%)`, n]} />
                    </PieChart>
                  </ResponsiveContainer>
                  <div className="pie-legend">
                    {pieData.map((d, i) => (
                      <div key={i} className="pie-legend-item">
                        <span className="pie-dot" style={{ background: PIE_COLORS[i % PIE_COLORS.length] }} />
                        <span className="pie-name">{d.name}</span>
                        <span className="pie-count">{d.value} ({totalPie ? ((d.value/totalPie)*100).toFixed(0) : 0}%)</span>
                      </div>
                    ))}
                  </div>
                </div>
              )}
            </div>
          </div>

          {/* ── Bar chart full width ── */}
          <div className="chart-card chart-full">
            <div className="chart-header">
              <h3>Montant financé par période <span style={{ fontSize: 13, color: '#888', fontWeight: 400 }}>(DT)</span></h3>
              <span className="chart-badge">{periodLabel}</span>
            </div>
            {chartsLoading ? (
              <div className="chart-skeleton"><Skeleton h={240} /></div>
            ) : monthlyStats.length === 0 ? (
              <div className="no-data">Aucune donnée pour cette période</div>
            ) : (
              <ResponsiveContainer width="100%" height={260}>
                <BarChart data={monthlyStats} margin={{ top: 10, right: 20, left: 10, bottom: 0 }}>
                  <CartesianGrid strokeDasharray="3 3" stroke="#f0f0f0" />
                  <XAxis dataKey="mois" tick={{ fontSize: 12, fill: '#888' }} />
                  <YAxis tick={{ fontSize: 12, fill: '#888' }} tickFormatter={v => v >= 1000 ? `${(v/1000).toFixed(0)}k` : v} />
                  <Tooltip content={<CustomTooltipBar />} />
                  <Bar dataKey="montantFinance" name="Montant (DT)" fill={GREEN_LIGHT} radius={[4, 4, 0, 0]}>
                    <LabelList dataKey="montantFinance" position="top" formatter={v => v > 0 ? `${(v/1000).toFixed(0)}k` : ''} style={{ fontSize: 11, fill: '#555' }} />
                  </Bar>
                </BarChart>
              </ResponsiveContainer>
            )}
          </div>

          {/* ── Recent Demandes ── */}
          <div className="recent-card">
            <div className="chart-header" style={{ marginBottom: 16 }}>
              <h3>Demandes Récentes</h3>
              <button className="see-all-btn" onClick={() => navigate('/employe/demandes')}>Voir tout →</button>
            </div>

            {loading ? (
              [1,2,3,4,5].map(i => <Skeleton key={i} h={44} mb={8} />)
            ) : recentDemandes.length === 0 ? (
              <div className="no-data">Aucune demande enregistrée</div>
            ) : (
              <table className="recent-table">
                <thead>
                  <tr>
                    <th>Client</th>
                    <th>CIN</th>
                    <th>Montant</th>
                    <th>Statut</th>
                    <th>Date</th>
                    <th></th>
                  </tr>
                </thead>
                <tbody>
                  {recentDemandes.map(d => (
                    <tr key={d.idDemande}>
                      <td><span className="client-name">{d.clientPrenom} {d.clientNom}</span></td>
                      <td className="date-cell">{d.cin || '—'}</td>
                      <td className="amount-cell">{fmtDT(d.montantFinance)}</td>
                      <td><StatusBadge statut={d.statut} /></td>
                      <td className="date-cell">{fmtDate(d.dateCreation)}</td>
                      <td>
                        <button className="detail-btn" onClick={() => navigate(`/employe/demandes/${d.idDemande}`)}>
                          Détails
                        </button>
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            )}
          </div>

        </div>
      </div>
    </div>
  );
};

export default EmployeDashboard;
