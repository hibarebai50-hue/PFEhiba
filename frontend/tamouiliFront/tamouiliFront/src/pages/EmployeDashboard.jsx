import React, { useState, useEffect } from 'react';
import { useNavigate } from 'react-router-dom';
import { LineChart, Line, PieChart, Pie, BarChart, Bar, XAxis, YAxis, CartesianGrid, Tooltip, Legend, ResponsiveContainer, Cell } from 'recharts';
import employeService from '../services/employeService';
import EmployeSidebar from '../components/EmployeSidebar';
import EmployeHeader from '../components/EmployeHeader';
import './EmployeDashboard.css';

const COLORS = ['#34c247', '#ffc107', '#dc3545', '#17a2b8', '#6f42c1'];

const EmployeDashboard = () => {
  const navigate = useNavigate();
  const [stats, setStats] = useState(null);
  const [monthlyStats, setMonthlyStats] = useState([]);
  const [statusStats, setStatusStats] = useState({});
  const [recentDemandes, setRecentDemandes] = useState([]);
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    fetchDashboardData();
  }, []);

  const fetchDashboardData = async () => {
    try {
      console.log('🔍 Fetching dashboard data...');
      
      const [statsData, monthlyData, statusData, demandesData] = await Promise.all([
        employeService.getStatsSummary(),
        employeService.getMonthlyStats(),
        employeService.getStatsByStatus(),
        employeService.getAllDemandes()
      ]);

      console.log('📊 Stats Summary Response:', statsData);
      console.log('📈 Monthly Stats Response:', monthlyData);
      console.log('📋 Status Stats Response:', statusData);
      console.log('📄 Demandes Response:', demandesData);

      setStats(statsData);
      setMonthlyStats(monthlyData || []);
      setStatusStats(statusData);
      setRecentDemandes(demandesData?.slice(0, 5) || []);
    } catch (error) {
      console.error('❌ Error fetching dashboard data:', error);
      // Set default values on error
      setStats({
        totalDemandes: 0,
        acceptees: 0,
        refusees: 0,
        enAttente: 0,
        enAnalyse: 0,
        montantTotalFinance: 0
      });
      setMonthlyStats([]);
      setRecentDemandes([]);
    } finally {
      setLoading(false);
    }
  };

  const pieData = [
    { name: 'Acceptées', value: stats?.acceptees || 0 },
    { name: 'Refusées', value: stats?.refusees || 0 },
    { name: 'En attente', value: (stats?.enAttente || 0) + (stats?.enAnalyse || 0) }
  ].filter(item => item.value > 0);

  if (loading) {
    return <div className="loading">Chargement...</div>;
  }

  return (
    <div className="employe-dashboard">
      <EmployeSidebar />
      <div className="main-content">
        <EmployeHeader />
        
        <div className="dashboard-content">
          <h1>Tableau de Bord</h1>

          {/* Stats Cards */}
          <div className="stats-grid">
            <div className="stat-card stat-total">
              <div className="stat-info">
                <h3>Total Demandes</h3>
                <p className="stat-value">{stats?.totalDemandes ?? 0}</p>
              </div>
            </div>

            <div className="stat-card stat-accepted">
              <div className="stat-info">
                <h3>Acceptées</h3>
                <p className="stat-value">{stats?.acceptees ?? 0}</p>
              </div>
            </div>

            <div className="stat-card stat-refused">
              <div className="stat-info">
                <h3>Refusées</h3>
                <p className="stat-value">{stats?.refusees ?? 0}</p>
              </div>
            </div>

            <div className="stat-card stat-amount">
              <div className="stat-info">
                <h3>Montant Financé</h3>
                <p className="stat-value">
                  {new Intl.NumberFormat('fr-TN', { 
                    style: 'currency', 
                    currency: 'TND',
                    minimumFractionDigits: 0,
                    maximumFractionDigits: 0
                  }).format(stats?.montantTotalFinance ?? 0)}
                </p>
              </div>
            </div>
          </div>

          {/* Charts */}
          <div className="charts-grid">
            <div className="chart-card">
              <h2>Demandes par Mois</h2>
              <ResponsiveContainer width="100%" height={300}>
                <LineChart data={monthlyStats}>
                  <CartesianGrid strokeDasharray="3 3" />
                  <XAxis dataKey="mois" />
                  <YAxis />
                  <Tooltip />
                  <Legend />
                  <Line type="monotone" dataKey="nombreDemandes" stroke="#558B2F" strokeWidth={2} />
                </LineChart>
              </ResponsiveContainer>
            </div>

            <div className="chart-card">
              <h2>Répartition par Statut</h2>
              <ResponsiveContainer width="100%" height={300}>
                <PieChart>
                  <Pie
                    data={pieData}
                    cx="50%"
                    cy="50%"
                    labelLine={false}
                    label={({ name, percent }) => `${name}: ${(percent * 100).toFixed(0)}%`}
                    outerRadius={80}
                    fill="#8884d8"
                    dataKey="value"
                  >
                    {pieData.map((entry, index) => (
                      <Cell key={`cell-${index}`} fill={COLORS[index % COLORS.length]} />
                    ))}
                  </Pie>
                  <Tooltip />
                </PieChart>
              </ResponsiveContainer>
            </div>

            <div className="chart-card full-width">
              <h2>Montant Financé par Mois</h2>
              <ResponsiveContainer width="100%" height={300}>
                <BarChart data={monthlyStats}>
                  <CartesianGrid strokeDasharray="3 3" />
                  <XAxis dataKey="mois" />
                  <YAxis />
                  <Tooltip />
                  <Legend />
                  <Bar dataKey="montantFinance" fill="#34c247" />
                </BarChart>
              </ResponsiveContainer>
            </div>
          </div>

          {/* Recent Demandes */}
          <div className="recent-demandes">
            <h2>Demandes Récentes</h2>
            <table className="demandes-table">
              <thead>
                <tr>
                  <th>ID</th>
                  <th>Client</th>
                  <th>Montant</th>
                  <th>Statut</th>
                  <th>Date</th>
                  <th>Actions</th>
                </tr>
              </thead>
              <tbody>
                {recentDemandes.map(d => (
                  <tr key={d.idDemande}>
                    <td>#{d.idDemande}</td>
                    <td>{d.clientNom} {d.clientPrenom}</td>
                    <td>{new Intl.NumberFormat('fr-TN', { style: 'currency', currency: 'TND' }).format(d.montantFinance || 0)}</td>
                    <td>
                      <span className={`badge badge-${d.statut?.toLowerCase().replace('_', '-')}`}>
                        {d.statut}
                      </span>
                    </td>
                    <td>{new Date(d.dateCreation).toLocaleDateString('fr-FR')}</td>
                    <td>
                      <button className="btn-view" onClick={() => navigate(`/employe/demandes/${d.idDemande}`)}>
                        Voir détails
                      </button>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        </div>
      </div>
    </div>
  );
};

export default EmployeDashboard;
