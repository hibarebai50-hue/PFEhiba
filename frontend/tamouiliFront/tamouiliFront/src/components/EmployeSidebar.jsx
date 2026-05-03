import React from 'react';
import { useNavigate, useLocation } from 'react-router-dom';
import { useAuth } from '../context/AuthContext';
import './EmployeSidebar.css';

const EmployeSidebar = () => {
  const navigate = useNavigate();
  const location = useLocation();
  const { user, logout } = useAuth();

  const menuItems = [
    { 
      path: '/employe/dashboard', 
      label: 'Dashboard',
      active: location.pathname === '/employe/dashboard'
    },
    { 
      path: '/employe/demandes', 
      label: 'Demandes',
      active: location.pathname.startsWith('/employe/demandes')
    },
    { 
      path: '/employe/financements', 
      label: 'Financements',
      active: location.pathname.startsWith('/employe/financements')
    },
    { 
      path: '/employe/paiements', 
      label: 'Paiements',
      active: location.pathname === '/employe/paiements'
    },
    { 
      path: '/employe/stats', 
      label: 'Statistiques',
      active: location.pathname === '/employe/stats'
    },
  ];

  const handleNavigation = (path) => {
    navigate(path);
  };

  const handleLogout = () => {
    logout();
  };

  return (
    <div className="employe-sidebar">
      <div className="sidebar-header">
        <h2>Espace Employé</h2>
        {user && (
          <p className="user-name">{user.prenom} {user.nom}</p>
        )}
      </div>

      <nav className="sidebar-nav">
        {menuItems.map((item, index) => (
          <button
            key={index}
            className={`nav-item ${item.active ? 'active' : ''}`}
            onClick={() => handleNavigation(item.path)}
          >
            {item.label}
          </button>
        ))}
      </nav>

      <div className="sidebar-footer">
        <button className="logout-btn" onClick={handleLogout}>
          Déconnexion
        </button>
      </div>
    </div>
  );
};

export default EmployeSidebar;
