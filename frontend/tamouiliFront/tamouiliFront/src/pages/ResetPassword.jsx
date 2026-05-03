import React, { useState } from 'react';
import { useNavigate, useLocation } from 'react-router-dom';
import { useTranslation } from 'react-i18next';
import { motion } from 'framer-motion';
import { API_BASE_URL } from '../utils/constants';
import './ResetPassword.css';

const ResetPassword = () => {
  const navigate = useNavigate();
  const location = useLocation();
  const { t, i18n } = useTranslation();
  const [formData, setFormData] = useState({
    newPassword: '',
    confirmPassword: ''
  });
  const [isLoading, setIsLoading] = useState(false);
  const [error, setError] = useState('');
  const [isRTL, setIsRTL] = useState(i18n.language === 'ar');

  const email = location.state?.email;
  const token = location.state?.token;

  if (!email || !token) {
    navigate('/forgot-password');
    return null;
  }

  const toggleLanguage = () => {
    const newLang = isRTL ? 'fr' : 'ar';
    i18n.changeLanguage(newLang);
    setIsRTL(!isRTL);
    
    if (!isRTL) {
      document.body.classList.add('rtl');
    } else {
      document.body.classList.remove('rtl');
    }
  };

  const handleChange = (e) => {
    const { name, value } = e.target;
    setFormData(prev => ({
      ...prev,
      [name]: value
    }));
    setError('');
  };

  const handleSubmit = async (e) => {
    e.preventDefault();
    setError('');

    // Validation
    if (formData.newPassword.length < 6) {
      setError(isRTL 
        ? 'كلمة المرور يجب أن تكون 6 أحرف على الأقل' 
        : 'Le mot de passe doit contenir au moins 6 caractères');
      return;
    }

    if (formData.newPassword !== formData.confirmPassword) {
      setError(isRTL 
        ? 'كلمتا المرور غير متطابقتين' 
        : 'Les mots de passe ne correspondent pas');
      return;
    }

    setIsLoading(true);

    try {
      const response = await fetch(`${API_BASE_URL}/auth/reset-password`, {
        method: 'POST',
        headers: {
          'Content-Type': 'application/json',
        },
        body: JSON.stringify({
          email,
          token,
          newPassword: formData.newPassword
        })
      });

      const data = await response.json();

      if (data.success) {
        // Redirect to login with success message
        navigate('/login', {
          state: {
            message: isRTL 
              ? 'تم إعادة تعيين كلمة المرور بنجاح! يمكنك الآن تسجيل الدخول بكلمة المرور الجديدة' 
              : 'Votre mot de passe a été réinitialisé avec succès. Vous pouvez maintenant vous connecter avec votre nouveau mot de passe'
          }
        });
      } else {
        setError(data.message || (isRTL ? 'فشل إعادة التعيين' : 'Échec de la réinitialisation'));
      }
    } catch (err) {
      console.error('Reset password error:', err);
      setError(isRTL ? 'خطأ في الاتصال بالخادم' : 'Erreur de connexion au serveur');
    } finally {
      setIsLoading(false);
    }
  };

  return (
    <div className="reset-password-page">
      {/* Background Shapes */}
      <div className="background-shapes">
        <div className="shape shape-1"></div>
        <div className="shape shape-2"></div>
        <div className="shape shape-3"></div>
      </div>

      {/* Language Toggle */}
      <button className="language-toggle" onClick={toggleLanguage}>
        {isRTL ? 'FR' : 'العربية'}
      </button>

      {/* Reset Password Card */}
      <motion.div 
        className="reset-password-card"
        initial={{ opacity: 0, y: 50 }}
        animate={{ opacity: 1, y: 0 }}
        transition={{ duration: 0.6, ease: "easeOut" }}
      >
        {/* Header */}
        <div className="reset-password-header">
          <motion.div 
            className="icon-container"
            initial={{ scale: 0 }}
            animate={{ scale: 1 }}
            transition={{ delay: 0.3, type: "spring", stiffness: 200 }}
          >
            <div className="key-icon">🔑</div>
          </motion.div>
          <motion.h1 
            className="reset-password-title"
            initial={{ opacity: 0 }}
            animate={{ opacity: 1 }}
            transition={{ delay: 0.4 }}
          >
            {isRTL ? 'إعادة تعيين كلمة المرور' : 'Réinitialiser le mot de passe'}
          </motion.h1>
          <motion.p 
            className="reset-password-subtitle"
            initial={{ opacity: 0 }}
            animate={{ opacity: 1 }}
            transition={{ delay: 0.5 }}
          >
            {isRTL 
              ? 'أدخل كلمة المرور الجديدة لحسابك' 
              : 'Entrez votre nouveau mot de passe pour votre compte'}
          </motion.p>
          <motion.p 
            className="email-display"
            initial={{ opacity: 0 }}
            animate={{ opacity: 1 }}
            transition={{ delay: 0.6 }}
          >
            {email}
          </motion.p>
        </div>

        {/* Form */}
        <form onSubmit={handleSubmit} className="reset-password-form">
          {/* New Password Field */}
          <motion.div 
            className="form-group"
            initial={{ opacity: 0, x: -30 }}
            animate={{ opacity: 1, x: 0 }}
            transition={{ delay: 0.7 }}
          >
            <label htmlFor="newPassword" className="form-label">
              {isRTL ? 'كلمة المرور الجديدة' : 'Nouveau mot de passe'}
            </label>
            <div className="input-wrapper">
              <span className="input-icon">🔒</span>
              <input
                type="password"
                id="newPassword"
                name="newPassword"
                value={formData.newPassword}
                onChange={handleChange}
                placeholder={isRTL ? '******' : '******'}
                className={`form-input ${error ? 'error' : ''}`}
                disabled={isLoading}
                required
                minLength={6}
              />
            </div>
          </motion.div>

          {/* Confirm Password Field */}
          <motion.div 
            className="form-group"
            initial={{ opacity: 0, x: -30 }}
            animate={{ opacity: 1, x: 0 }}
            transition={{ delay: 0.8 }}
          >
            <label htmlFor="confirmPassword" className="form-label">
              {isRTL ? 'تأكيد كلمة المرور' : 'Confirmer le mot de passe'}
            </label>
            <div className="input-wrapper">
              <span className="input-icon">🔒</span>
              <input
                type="password"
                id="confirmPassword"
                name="confirmPassword"
                value={formData.confirmPassword}
                onChange={handleChange}
                placeholder={isRTL ? '******' : '******'}
                className={`form-input ${error ? 'error' : ''}`}
                disabled={isLoading}
                required
                minLength={6}
              />
            </div>
          </motion.div>

          {/* Error Message */}
          {error && (
            <motion.div 
              className="error-message-box"
              initial={{ opacity: 0, y: -10 }}
              animate={{ opacity: 1, y: 0 }}
            >
              ⚠️ {error}
            </motion.div>
          )}

          {/* Submit Button */}
          <motion.button
            type="submit"
            className={`submit-button ${isLoading ? 'loading' : ''}`}
            initial={{ opacity: 0, y: 20 }}
            animate={{ opacity: 1, y: 0 }}
            transition={{ delay: 0.9 }}
            disabled={isLoading}
          >
            {isLoading ? (
              <span className="spinner"></span>
            ) : (
              isRTL ? 'إعادة التعيين' : 'Réinitialiser'
            )}
          </motion.button>

          {/* Back Link */}
          <motion.div 
            className="back-link"
            initial={{ opacity: 0 }}
            animate={{ opacity: 1 }}
            transition={{ delay: 1.0 }}
          >
            <button 
              type="button" 
              className="back-btn"
              onClick={() => navigate('/forgot-password')}
            >
              {isRTL ? '← العودة' : '← Retour'}
            </button>
          </motion.div>
        </form>
      </motion.div>
    </div>
  );
};

export default ResetPassword;
