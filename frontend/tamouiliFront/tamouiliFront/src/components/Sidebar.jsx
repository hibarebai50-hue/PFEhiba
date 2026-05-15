import React from 'react';
import { useNavigate, useLocation } from 'react-router-dom';
import { useTranslation } from 'react-i18next';
import { useAuth } from '../context/AuthContext';
import './Sidebar.css';

const Sidebar = ({ isOpen, onClose }) => {
  const navigate = useNavigate();
  const location = useLocation();
  const { t, i18n } = useTranslation();
  const { isAuthenticated, user, logout } = useAuth();
  const isFrench = i18n.language === 'fr';

  const isClient = isAuthenticated && user?.role === 'CLIENT';
  const isVisitor = !isAuthenticated;

  const handleNavigation = (path) => {
    navigate(path);
    onClose();
  };

  const handleLogout = () => {
    onClose();
    logout();
  };

  // Scroll vers le footer (section À Propos)
  const handleScrollToFooter = () => {
    onClose();
    const footer = document.querySelector('footer');
    if (footer) {
      footer.scrollIntoView({ behavior: 'smooth' });
    } else {
      navigate('/');
    }
  };

  // ── Liens CLIENT connecté ──────────────────────────────────────────────────
  const clientMenuItems = [
    {
      path: '/',
      label: isFrench ? 'Accueil' : 'الرئيسية',
      active: location.pathname === '/'
    },
    {
      path: '/dashboard-client',
      label: isFrench ? 'Mes Demandes' : 'طلباتي',
      active: location.pathname === '/dashboard-client'
    },
    {
      path: '/simulation',
      label: isFrench ? 'Simulation' : 'محاكاة',
      active: location.pathname === '/simulation'
    },
    {
      path: '/ajout-demande',
      label: isFrench ? 'Nouvelle Demande' : 'طلب جديد',
      active: location.pathname === '/ajout-demande'
    },
    {
      path: '/client/financement',
      label: isFrench ? 'Suivi financement' : 'متابعة التمويل',
      active: location.pathname === '/client/financement'
    },
    {
      path: '/client/profile',
      label: isFrench ? 'Mon Profil' : 'ملفي الشخصي',
      active: location.pathname === '/client/profile'
    },
  ];

  // ── Liens VISITEUR non connecté ────────────────────────────────────────────
  const visitorMenuItems = [
    {
      path: '/',
      label: isFrench ? 'Accueil' : 'الرئيسية',
      active: location.pathname === '/'
    },
    {
      path: '/simulation',
      label: isFrench ? 'Simulation' : 'محاكاة',
      active: location.pathname === '/simulation'
    },
    {
      path: '/admin/login',
      label: isFrench ? 'Administration' : 'الإدارة',
      active: location.pathname.startsWith('/admin')
    },
  ];

  const menuItems = isClient ? clientMenuItems : visitorMenuItems;

  return (
    <>
      {/* Overlay */}
      <div
        className={`sidebar-overlay ${isOpen ? 'open' : ''}`}
        onClick={onClose}
      />

      {/* Sidebar */}
      <div className={`sidebar ${isOpen ? 'open' : ''}`}>
        <div className="sidebar-header">
          <h2>{isFrench ? 'Menu' : 'القائمة'}</h2>
          <button className="close-btn" onClick={onClose}>
            ✕
          </button>
        </div>

        <nav className="sidebar-nav">
          {menuItems.map((item, index) => (
            <div
              key={index}
              className={`nav-item ${item.active ? 'active' : ''}`}
              onClick={() => handleNavigation(item.path)}
            >
              <span className="nav-label">{item.label}</span>
            </div>
          ))}

          {/* Lien À Propos — visiteur uniquement */}
          {isVisitor && (
            <div
              className="nav-item"
              onClick={handleScrollToFooter}
            >
              <span className="nav-label">{isFrench ? 'À Propos' : 'حول'}</span>
            </div>
          )}

          <div className="nav-divider"></div>

          {/* Déconnexion — client connecté uniquement */}
          {isClient && (
            <div className="nav-item logout-item" onClick={handleLogout}>
              <span className="nav-label">{isFrench ? 'Déconnexion' : 'تسجيل الخروج'}</span>
            </div>
          )}

          {/* Connexion — visiteur uniquement */}
          {isVisitor && (
            <div
              className="nav-item"
              onClick={() => handleNavigation('/login')}
            >
              <span className="nav-label">{isFrench ? 'Connexion' : 'تسجيل الدخول'}</span>
            </div>
          )}
        </nav>
      </div>
    </>
  );
};

export default Sidebar;
