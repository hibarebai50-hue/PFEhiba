import React from 'react';
import { useAuth } from '../context/AuthContext';
import { useTranslation } from 'react-i18next';

const Dashboard = () => {
  const { user } = useAuth();
  const { t, i18n } = useTranslation();
  const isRTL = i18n.language === 'ar';

  return (
    <div style={{ 
      padding: '40px 20px', 
      textAlign: 'center',
      minHeight: '80vh',
      backgroundColor: '#f8f9fa',
      direction: isRTL ? 'rtl' : 'ltr'
    }}>
      <div style={{
        maxWidth: '800px',
        margin: '0 auto',
        backgroundColor: 'white',
        padding: '40px',
        borderRadius: '12px',
        boxShadow: '0 4px 6px rgba(0, 0, 0, 0.1)'
      }}>
        <h1 style={{ 
          color: '#558B2F', 
          fontSize: '2.5rem',
          marginBottom: '20px'
        }}>
          {isRTL ? `مرحبا ${user?.prenom} ${user?.nom}` : `Bienvenue Mr/Mme ${user?.prenom} ${user?.nom}`}
        </h1>
        <p style={{ 
          color: '#666', 
          fontSize: '1.2rem',
          marginBottom: '30px'
        }}>
          {isRTL ? 'مرحبا بك في مصرف الزيتونة - Tamouili' : 'Bienvenue chez Banque Zitouna - Tamouili'}
        </p>
        
        <div style={{
          display: 'grid',
          gridTemplateColumns: 'repeat(auto-fit, minmax(250px, 1fr))',
          gap: '20px',
          marginTop: '40px'
        }}>
          <div style={{
            padding: '30px',
            backgroundColor: '#A0D649',
            borderRadius: '8px',
            color: 'white'
          }}>
            <h3 style={{ marginBottom: '10px' }}>
              {isRTL ? 'طلباتي' : 'Mes Demandes'}
            </h3>
            <p>{isRTL ? 'قريبا' : 'En construction...'}</p>
          </div>
          
          <div style={{
            padding: '30px',
            backgroundColor: '#8BC34A',
            borderRadius: '8px',
            color: 'white'
          }}>
            <h3 style={{ marginBottom: '10px' }}>
              {isRTL ? 'محاكاة' : 'Simulation'}
            </h3>
            <p>{isRTL ? 'قريبا' : 'En construction...'}</p>
          </div>
          
          <div style={{
            padding: '30px',
            backgroundColor: '#558B2F',
            borderRadius: '8px',
            color: 'white'
          }}>
            <h3 style={{ marginBottom: '10px' }}>
              {isRTL ? 'الملف الشخصي' : 'Profil'}
            </h3>
            <p>{isRTL ? 'قريبا' : 'En construction...'}</p>
          </div>
        </div>
      </div>
    </div>
  );
};

export default Dashboard;