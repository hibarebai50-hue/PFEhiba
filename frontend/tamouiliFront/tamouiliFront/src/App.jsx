import React from 'react';
import { BrowserRouter as Router, Routes, Route, Navigate } from 'react-router-dom';
import { AuthProvider } from './context/AuthContext';
import ProtectedRoute from './components/ProtectedRoute';
import './i18n';
import './index.css';
import Home from './pages/Home.jsx';
import Simulation from './pages/Simulation.jsx';
import DashboardClient from './pages/DashboardClient.jsx';
import Login from './pages/Login.jsx';
import Register from './pages/Register.jsx';
import OTPVerification from './pages/OTPVerification.jsx';
import ForgotPassword from './pages/ForgotPassword.jsx';
import ResetPassword from './pages/ResetPassword.jsx';
import AjoutDemande from './pages/AjoutDemande.jsx';
import EmployeDashboard from './pages/EmployeDashboard.jsx';
import EmployeDemandes from './pages/EmployeDemandes.jsx';
import DemandeDetails from './pages/DemandeDetails.jsx';
import AdminLogin from './pages/AdminLogin.jsx';
import AdminDashboard from './pages/AdminDashboard.jsx';
import AccessDenied from './pages/AccessDenied.jsx';
import SuiviFinancement from './pages/SuiviFinancement.jsx';
import ClientProfile from './pages/ClientProfile.jsx';
import GestionFinancement from './pages/GestionFinancement.jsx';
import EmployeFinancementsList from './pages/EmployeFinancementsList.jsx';
import InitFinancement from './pages/InitFinancement.jsx';
import './App.css';

function App() {
  return (
    <AuthProvider>
      <Router>
        <Routes>
          {/* Public routes */}
          <Route path="/" element={<Home />} />
          <Route path="/simulation" element={<Simulation />} />
          <Route path="/login" element={<Login />} />
          <Route path="/register" element={<Register />} />
          <Route path="/otp" element={<OTPVerification />} />
          <Route path="/forgot-password" element={<ForgotPassword />} />
          <Route path="/reset-password" element={<ResetPassword />} />
          
          {/* Protected client routes */}
          <Route path="/dashboard-client" element={
            <ProtectedRoute>
              <DashboardClient />
            </ProtectedRoute>
          } />
          <Route path="/ajout-demande" element={
            <ProtectedRoute>
              <AjoutDemande />
            </ProtectedRoute>
          } />
          <Route path="/client/demandes/:id" element={
            <ProtectedRoute>
              <DemandeDetails />
            </ProtectedRoute>
          } />
          <Route path="/client/financement" element={
            <ProtectedRoute>
              <SuiviFinancement />
            </ProtectedRoute>
          } />
          <Route path="/client/profile" element={
            <ProtectedRoute>
              <ClientProfile />
            </ProtectedRoute>
          } />
          
          {/* Employee routes - protected */}
          <Route path="/employe/dashboard" element={
            <ProtectedRoute>
              <EmployeDashboard />
            </ProtectedRoute>
          } />
          <Route path="/employe/demandes" element={
            <ProtectedRoute>
              <EmployeDemandes />
            </ProtectedRoute>
          } />
          <Route path="/employe/demandes/:id" element={
            <ProtectedRoute>
              <DemandeDetails />
            </ProtectedRoute>
          } />
          {/* Route init financement — DOIT être avant /:demandeId pour éviter le conflit */}
          <Route path="/employe/financements/init/:demandeId" element={
            <ProtectedRoute>
              <InitFinancement />
            </ProtectedRoute>
          } />
          <Route path="/employe/financements/:demandeId" element={
            <ProtectedRoute>
              <GestionFinancement />
            </ProtectedRoute>
          } />
          <Route path="/employe/financements" element={
            <ProtectedRoute>
              <EmployeFinancementsList />
            </ProtectedRoute>
          } />
          
          {/* Old dashboard routes - redirect to new client dashboard */}
          <Route path="/dashboard-employe" element={<Navigate to="/dashboard-client" replace />} />
          
          {/* Admin routes */}
          <Route path="/admin/login" element={<AdminLogin />} />
          <Route path="/admin/dashboard" element={
            <ProtectedRoute requiredRole="ROLE_ADMIN">
              <AdminDashboard />
            </ProtectedRoute>
          } />
          <Route path="/access-denied" element={<AccessDenied />} />
        </Routes>
      </Router>
    </AuthProvider>
  );
}

export default App;
