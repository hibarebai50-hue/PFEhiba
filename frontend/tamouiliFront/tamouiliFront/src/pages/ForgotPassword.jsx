import React, { useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { useTranslation } from 'react-i18next';
import { motion } from 'framer-motion';
import { API_BASE_URL } from '../utils/constants';
import './ForgotPassword.css';

const ForgotPassword = () => {
  const navigate = useNavigate();
  const { t, i18n } = useTranslation();
  const [email, setEmail] = useState('');
  const [isLoading, setIsLoading] = useState(false);
  const [isSubmitted, setIsSubmitted] = useState(false);
  const [error, setError] = useState('');
  const [isRTL, setIsRTL] = useState(i18n.language === 'ar');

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

  const handleSubmit = async (e) => {
    e.preventDefault();
    setError('');
    setIsLoading(true);

    try {
      const response = await fetch(`${API_BASE_URL}/auth/forgot-password`, {
        method: 'POST',
        headers: {
          'Content-Type': 'application/json',
        },
        body: JSON.stringify({ email })
      });

      const data = await response.json();

      if (data.success) {
        setIsSubmitted(true);
        // Auto-redirect to OTP verification after 3 seconds
        setTimeout(() => {
          navigate('/otp', { 
            state: { 
              email, 
              isPasswordReset: true,
              message: data.message 
            } 
          });
        }, 3000);
      } else {
        setError(data.message || 'Failed to process request');
      }
    } catch (err) {
      console.error('Forgot password error:', err);
      setError('Erreur de connexion au serveur');
    } finally {
      setIsLoading(false);
    }
  };

  return (
    <div className="forgot-password-page">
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

      {/* Forgot Password Card */}
      <motion.div 
        className="forgot-password-card"
        initial={{ opacity: 0, y: 50 }}
        animate={{ opacity: 1, y: 0 }}
        transition={{ duration: 0.6, ease: "easeOut" }}
      >
        {/* Header */}
        <div className="forgot-password-header">
          <motion.div 
            className="icon-container"
            initial={{ scale: 0 }}
            animate={{ scale: 1 }}
            transition={{ delay: 0.3, type: "spring", stiffness: 200 }}
          >
            <div className="lock-icon">🔐</div>
          </motion.div>
          <motion.h1 
            className="forgot-password-title"
            initial={{ opacity: 0 }}
            animate={{ opacity: 1 }}
            transition={{ delay: 0.4 }}
          >
            {isRTL ? 'نسيت كلمة المرور؟' : 'Mot de passe oublié ?'}
          </motion.h1>
          <motion.p 
            className="forgot-password-subtitle"
            initial={{ opacity: 0 }}
            animate={{ opacity: 1 }}
            transition={{ delay: 0.5 }}
          >
            {isRTL 
              ? 'أدخل بريدك الإلكتروني وسنرسل لك رمز إعادة تعيين كلمة المرور' 
              : 'Entrez votre adresse email et nous vous enverrons un code de réinitialisation'}
          </motion.p>
        </div>

        {/* Form or Success Message */}
        {!isSubmitted ? (
          <form onSubmit={handleSubmit} className="forgot-password-form">
            {/* Email Field */}
            <motion.div 
              className="form-group"
              initial={{ opacity: 0, x: -30 }}
              animate={{ opacity: 1, x: 0 }}
              transition={{ delay: 0.6 }}
            >
              <label htmlFor="email" className="form-label">
                {isRTL ? 'البريد الإلكتروني' : 'Adresse email'}
              </label>
              <div className="input-wrapper">
                <span className="input-icon">📧</span>
                <input
                  type="email"
                  id="email"
                  name="email"
                  value={email}
                  onChange={(e) => setEmail(e.target.value)}
                  placeholder={isRTL ? 'exemple@email.com' : 'exemple@email.com'}
                  className={`form-input ${error ? 'error' : ''}`}
                  disabled={isLoading}
                  required
                />
              </div>
              {error && (
                <motion.span 
                  className="error-message"
                  initial={{ opacity: 0, y: -10 }}
                  animate={{ opacity: 1, y: 0 }}
                >
                  {error}
                </motion.span>
              )}
            </motion.div>

            {/* Info Message */}
            <motion.div 
              className="info-message"
              initial={{ opacity: 0 }}
              animate={{ opacity: 1 }}
              transition={{ delay: 0.7 }}
            >
              {isRTL 
                ? '⚠️ سيتم إرسال رمز مكون من 6 أرقام إلى بريدك الإلكتروني' 
                : '⚠️ Un code à 6 chiffres sera envoyé à votre adresse email'}
            </motion.div>

            {/* Submit Button */}
            <motion.button
              type="submit"
              className={`submit-button ${isLoading ? 'loading' : ''}`}
              initial={{ opacity: 0, y: 20 }}
              animate={{ opacity: 1, y: 0 }}
              transition={{ delay: 0.8 }}
              disabled={isLoading}
            >
              {isLoading ? (
                <span className="spinner"></span>
              ) : (
                isRTL ? 'إرسال الرمز' : 'Envoyer le code'
              )}
            </motion.button>

            {/* Back to Login Link */}
            <motion.div 
              className="back-link"
              initial={{ opacity: 0 }}
              animate={{ opacity: 1 }}
              transition={{ delay: 0.9 }}
            >
              <Link to="/login">
                {isRTL ? '← العودة لتسجيل الدخول' : '← Retour à la connexion'}
              </Link>
            </motion.div>
          </form>
        ) : (
          <motion.div 
            className="success-message"
            initial={{ opacity: 0, scale: 0.8 }}
            animate={{ opacity: 1, scale: 1 }}
            transition={{ delay: 0.6, type: "spring" }}
          >
            <div className="success-icon">✅</div>
            <h3>{isRTL ? 'تم الإرسال!' : 'Envoyé !'}</h3>
            <p>
              {isRTL 
                ? `تم إرسال رمز إعادة التعيين إلى ${email}` 
                : `Un code de réinitialisation a été envoyé à ${email}`}
            </p>
            <p className="redirect-info">
              {isRTL 
                ? 'جاري إعادة التوجيه...' 
                : 'Redirection en cours...'}
            </p>
          </motion.div>
        )}
      </motion.div>
    </div>
  );
};

export default ForgotPassword;
