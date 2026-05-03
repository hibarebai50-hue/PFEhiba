import React from 'react';
import { useNavigate } from 'react-router-dom';
import { useTranslation } from 'react-i18next';
import './BackButton.css';

const BackButton = ({ onClick }) => {
  const navigate = useNavigate();
  const { i18n } = useTranslation();
  const isFrench = i18n.language === 'fr';

  const handleBack = () => {
    if (onClick) {
      onClick();
    } else {
      navigate(-1);
    }
  };

  return (
    <button className="back-button" onClick={handleBack}>
      <span className="back-icon">←</span>
      <span className="back-text">
        {isFrench ? 'Retour' : 'رجوع'}
      </span>
    </button>
  );
};

export default BackButton;
