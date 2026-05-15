import React, { useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { useTranslation } from 'react-i18next';
import { motion } from 'framer-motion';
import { useAuth } from '../context/AuthContext';
import Header from '../components/Header.jsx';
import Sidebar from '../components/Sidebar.jsx';
import Footer from '../components/Footer.jsx';
import logoSmall from '../assets/images/logo-small.png';
import voiture1 from '../assets/images/voiture1.png';
import voiture2 from '../assets/images/voiture2.png';
// CSS is loaded globally via index.css in App.jsx

const Home = () => {
  const navigate = useNavigate();
  const { t, i18n } = useTranslation();
  const { isAuthenticated, user, loading } = useAuth();
  const [isSidebarOpen, setIsSidebarOpen] = useState(false);
  const [isRTL, setIsRTL] = useState(i18n.language === 'ar');

  // Debug logging
  console.log('🏠 Home page rendering:', {
    loading,
    isAuthenticated,
    user: user ? `${user.prenom} ${user.nom}` : null
  });

  const toggleLanguage = () => {
    const newLang = isRTL ? 'fr' : 'ar';
    i18n.changeLanguage(newLang);
    setIsRTL(!isRTL);
    
    // Update body direction
    if (!isRTL) {
      document.body.classList.add('rtl');
    } else {
      document.body.classList.remove('rtl');
    }
  };

  const handleSimulationClick = (mode) => {
    navigate(`/simulation?mode=${mode}`);
  };

  const handleAjoutDemandeClick = () => {
    if (!isAuthenticated) {
      // Redirect to login, then after login redirect to ajout-demande
      navigate('/login', { state: { from: '/ajout-demande' } });
    } else {
      navigate('/ajout-demande');
    }
  };

  // Show loading spinner while checking auth state
  if (loading) {
    return (
      <div style={{
        display: 'flex',
        justifyContent: 'center',
        alignItems: 'center',
        height: '100vh',
        backgroundColor: '#f8f9fa'
      }}>
        <div style={{
          textAlign: 'center',
          fontSize: '1.5rem',
          color: '#558B2F'
        }}>
          <div style={{ marginBottom: '1rem' }}>⏳</div>
          <div>{isRTL ? 'جاري التحميل...' : 'Chargement...'}</div>
        </div>
      </div>
    );
  }

  return (
    <div className="home-page">
    
      {/* Header */}
      <Header 
        onMenuClick={() => setIsSidebarOpen(true)}
        isRTL={isRTL}
        toggleLanguage={toggleLanguage}
      />

      {/* Sidebar */}
      <Sidebar 
        isOpen={isSidebarOpen}
        onClose={() => setIsSidebarOpen(false)}
      />

      {/* Main Content */}
      <main className="main-content">
        {/* Hero Section */}
        <div className="hero-section">
          {/* Dégradé vagues SVG en arrière-plan */}
          <div className="hero-wave-bg" aria-hidden="true">
            <svg viewBox="0 0 1440 560" preserveAspectRatio="xMidYMid slice" xmlns="http://www.w3.org/2000/svg">
              <defs>
                <linearGradient id="waveGrad1" x1="0%" y1="0%" x2="100%" y2="100%">
                  <stop offset="0%" stopColor="#c8e6c9" stopOpacity="0.7"/>
                  <stop offset="100%" stopColor="#a5d6a7" stopOpacity="0.4"/>
                </linearGradient>
                <linearGradient id="waveGrad2" x1="0%" y1="0%" x2="100%" y2="100%">
                  <stop offset="0%" stopColor="#81c784" stopOpacity="0.35"/>
                  <stop offset="100%" stopColor="#6dbd71ff" stopOpacity="0.2"/>
                </linearGradient>
              </defs>
              <path d="M0,200 C200,120 400,280 720,200 C1040,120 1240,280 1440,200 L1440,560 L0,560 Z" fill="url(#waveGrad1)"/>
              <path d="M0,320 C300,240 600,400 900,320 C1100,260 1300,360 1440,300 L1440,560 L0,560 Z" fill="url(#waveGrad2)"/>
            </svg>
          </div>

          {/* Image voiture gauche */}
          <img src={voiture2} alt="" className="hero-car hero-car-left" aria-hidden="true" />

          {/* Image voiture droite */}
          <img src={voiture1} alt="" className="hero-car hero-car-right" aria-hidden="true" />

          <div className="hero-container">
            {/* Welcome Titles */}
            <motion.div 
              className="welcome-texts"
              initial={{ opacity: 0, y: 30 }}
              animate={{ opacity: 1, y: 0 }}
              transition={{ duration: 0.8 }}
            >
              {isAuthenticated && user ? (
                <>
                  <h1 className="welcome-title primary" style={{ fontSize: '2.5rem' }}>
                    {isRTL ? `مرحبا ${user.prenom} ${user.nom}` : `Bienvenue Mr/Mme ${user.prenom} ${user.nom}`}
                  </h1>
                  <p className="welcome-subtitle">
                    {isRTL ? 'مرحبا بك في مصرف الزيتونة - Tamouili' : 'Bienvenue chez Banque Zitouna - Tamouili'}
                  </p>
                </>
              ) : (
                <>
                  <h1 className="welcome-title primary">{t('hero.welcome1')}</h1>
                  <h1 className="welcome-title secondary">{t('hero.welcome2')}</h1>
                  <h1 className="welcome-title tertiary">{t('hero.welcome3')}</h1>
                  <p className="welcome-subtitle">{t('hero.subtitle')}</p>
                </>
              )}
            </motion.div>

            {/* CTA Button */}
            <motion.div
              className="cta-container"
              style={{ display: 'flex', flexDirection: 'column', gap: '1rem', alignItems: 'center' }}
              initial={{ opacity: 0, scale: 0.8 }}
              animate={{ opacity: 1, scale: 1 }}
              transition={{ duration: 0.6, delay: 0.4 }}
            >
              <button 
                className="cta-button pulse"
                onClick={() => handleSimulationClick('prix')}
                style={{ width: '100%', maxWidth: '400px', fontSize: '1.1rem' }}
              >
                {isRTL ? 'عندي فكرة على سعر السيارة' : 'J’ai une idée sur le prix du bien'}
              </button>

              <button 
                className="cta-button pulse"
                onClick={() => handleSimulationClick('capacite')}
                style={{ width: '100%', maxWidth: '400px', fontSize: '1.1rem', backgroundColor: '#64a24bff' }}
              >
                {isRTL ? 'نحب نعرف حسب قدرتي على الخلاص' : 'Je souhaite avoir une idée selon ma capacité de remboursement'}
              </button>

              <button 
                className="cta-button pulse"
                onClick={handleAjoutDemandeClick}
                style={{ width: '100%', maxWidth: '400px', fontSize: '1.1rem', backgroundColor: '#A0D649' }}
              >
                {isRTL ? 'إضافة طلب' : 'Ajouter une demande'}
              </button>
            </motion.div>
          </div>
        </div>
      </main>

      {/* Floating Logo */}
      <div className="floating-logo">
        <img 
          src={logoSmall} 
          alt="Banque Zitouna"
        />
      </div>

      {/* Footer */}
      <Footer />
    </div>
  );
};

export default Home;
