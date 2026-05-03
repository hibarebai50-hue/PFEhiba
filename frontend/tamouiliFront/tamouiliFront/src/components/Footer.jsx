import React from 'react';
import { useTranslation } from 'react-i18next';
import logoZitouna from '../assets/images/logo-zitouna.png';
import './Footer.css';

// Icônes SVG inline — aucune dépendance externe requise
const IconFacebook = () => (
  <svg xmlns="http://www.w3.org/2000/svg" width="22" height="22" viewBox="0 0 24 24" fill="currentColor" aria-hidden="true">
    <path d="M18 2h-3a5 5 0 0 0-5 5v3H7v4h3v8h4v-8h3l1-4h-4V7a1 1 0 0 1 1-1h3z"/>
  </svg>
);

const IconInstagram = () => (
  <svg xmlns="http://www.w3.org/2000/svg" width="22" height="22" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2" strokeLinecap="round" strokeLinejoin="round" aria-hidden="true">
    <rect x="2" y="2" width="20" height="20" rx="5" ry="5"/>
    <circle cx="12" cy="12" r="4"/>
    <circle cx="17.5" cy="6.5" r="1" fill="currentColor" stroke="none"/>
  </svg>
);

const IconLinkedIn = () => (
  <svg xmlns="http://www.w3.org/2000/svg" width="22" height="22" viewBox="0 0 24 24" fill="currentColor" aria-hidden="true">
    <path d="M16 8a6 6 0 0 1 6 6v7h-4v-7a2 2 0 0 0-2-2 2 2 0 0 0-2 2v7h-4v-7a6 6 0 0 1 6-6z"/>
    <rect x="2" y="9" width="4" height="12"/>
    <circle cx="4" cy="4" r="2"/>
  </svg>
);

const Footer = () => {
  const { t } = useTranslation();

  return (
    <footer className="footer">
      <div className="footer-container">
        {/* Top Section */}
        <div className="footer-top">
          {/* Logo & Info */}
          <div className="footer-section">
            <img
              src={logoZitouna}
              alt="Banque Zitouna"
              className="footer-logo"
            />
            <p className="footer-desc">
              Banque Zitouna - Votre partenaire de confiance
            </p>
          </div>

          {/* Contact Info */}
          <div className="footer-section">
            <h3>{t('footer.contact')}</h3>
            <div className="contact-info">
              <p>{t('footer.phone')}</p>
              <p>{t('footer.email')}</p>
            </div>
          </div>

          {/* Social Media */}
          <div className="footer-section">
            <h3>{t('footer.follow')}</h3>
            <div className="social-links">
              <a
                href="https://www.facebook.com/BanqueZitouna/"
                className="social-link"
                title="Facebook"
                target="_blank"
                rel="noopener noreferrer"
                aria-label="Facebook Banque Zitouna"
              >
                <IconFacebook />
              </a>
              <a
                href="https://www.instagram.com/banquezitouna/"
                className="social-link"
                title="Instagram"
                target="_blank"
                rel="noopener noreferrer"
                aria-label="Instagram Banque Zitouna"
              >
                <IconInstagram />
              </a>
              <a
                href="https://www.linkedin.com/company/zitouna-bank"
                className="social-link"
                title="LinkedIn"
                target="_blank"
                rel="noopener noreferrer"
                aria-label="LinkedIn Banque Zitouna"
              >
                <IconLinkedIn />
              </a>
            </div>
          </div>
        </div>

        {/* Bottom Section */}
        <div className="footer-bottom">
          <p>&copy; 2026 Banque Zitouna. Tous droits réservés.</p>
        </div>
      </div>
    </footer>
  );
};

export default Footer;
