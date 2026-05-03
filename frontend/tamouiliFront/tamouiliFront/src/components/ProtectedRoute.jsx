import React from 'react';
import { Navigate, useLocation } from 'react-router-dom';
import { useAuth } from '../context/AuthContext';

const ProtectedRoute = ({ children, requiredRole }) => {
  const { isAuthenticated, loading } = useAuth();
  const location = useLocation();

  // Show loading spinner while checking auth
  if (loading) {
    return (
      <div style={{ 
        display: 'flex', 
        justifyContent: 'center', 
        alignItems: 'center', 
        height: '100vh' 
      }}>
        <div>Chargement...</div>
      </div>
    );
  }

  const token = localStorage.getItem('token');
  const userRole = localStorage.getItem('userRole');

  // Admin session: token + userRole stored by AdminLogin (no 'user' key)
  const isAdminSession = !!(token && userRole === 'ROLE_ADMIN');

  // Standard client/employee session via AuthContext
  const isValidSession = isAuthenticated || isAdminSession;

  // Redirect to login if not authenticated at all
  if (!isValidSession) {
    return <Navigate to="/login" state={{ from: location.pathname }} replace />;
  }

  // Check role if requiredRole is specified
  if (requiredRole) {
    if (userRole !== requiredRole) {
      return <Navigate to="/access-denied" replace />;
    }
  }

  // Render children if authenticated
  return children;
};

export default ProtectedRoute;
