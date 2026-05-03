import React, { useState } from 'react';
import { useNavigate, useLocation } from 'react-router-dom';
import { useTranslation } from 'react-i18next';
import { motion } from 'framer-motion';
import { useAuth } from '../context/AuthContext';
import './OTP.css';

const OTPVerification = () => {
  const navigate = useNavigate();
  const location = useLocation();
  const { t, i18n } = useTranslation();
  const { verifyOTP } = useAuth();
  const [otpCode, setOtpCode] = useState('');
  const [error, setError] = useState('');
  const [isLoading, setIsLoading] = useState(false);
  const [isRTL, setIsRTL] = useState(i18n.language === 'ar');
  const [isPasting, setIsPasting] = useState(false);
  
  const email = location.state?.email;
  const isPasswordReset = location.state?.isPasswordReset || false;

  if (!email) {
    navigate(isPasswordReset ? '/forgot-password' : '/register');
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
    // If we're pasting, let the paste handler deal with it
    if (isPasting) return;
    
    const value = e.target.value.replace(/\D/g, ''); // Only numbers
    console.log('handleChange - value:', value, 'length:', value.length);
    if (value.length <= 6) {
      setOtpCode(value);
      setError('');
    }
  };

  const handlePaste = (e) => {
    e.preventDefault();
    setIsPasting(true);
    
    const pastedText = e.clipboardData.getData('text');
    console.log('handlePaste - raw text:', pastedText);
    
    const pastedData = pastedText.replace(/\D/g, '');
    console.log('handlePaste - cleaned data:', pastedData, 'length:', pastedData.length);
    
    if (pastedData.length === 6) {
      setOtpCode(pastedData);
      setError('');
      console.log('handlePaste - OTP set successfully:', pastedData);
    } else {
      setError(t('otp.errors.invalidCode'));
      console.log('handlePaste - Invalid length:', pastedData.length);
    }
    
    // Reset the pasting flag after a short delay
    setTimeout(() => setIsPasting(false), 100);
  };

  const handleSubmit = async (e) => {
    e.preventDefault();
    
    console.log('handleSubmit - otpCode:', otpCode, 'length:', otpCode?.length);
    
    if (!otpCode || otpCode.trim() === '') {
      console.log('handleSubmit - OTP is empty');
      setError(isRTL ? 'الرجاء إدخال رمز التحقق' : 'Veuillez saisir le code OTP');
      return;
    }
    
    if (otpCode.length !== 6) {
      console.log('handleSubmit - OTP length is not 6:', otpCode.length);
      setError(t('otp.errors.invalidCode'));
      return;
    }
    
    console.log('handleSubmit - OTP validation passed, sending request...');
    setIsLoading(true);
    
    try {
      // First verify the OTP
      const otpResult = await verifyOTP(email, otpCode);
      console.log('handleSubmit - OTP result:', otpResult);
      
      if (otpResult.success) {
        if (isPasswordReset) {
          // For password reset, navigate to ResetPassword page
          // The backend returns a token in the response
          const token = otpResult.token || otpCode; // Use OTP as token if not provided
          navigate('/reset-password', {
            state: {
              email,
              token,
              message: 'Vérification réussie. Veuillez définir votre nouveau mot de passe.'
            }
          });
        } else {
          // For registration verification, navigate to login
          navigate('/login', { 
            state: { 
              message: t('otp.verificationSuccess'),
              email: email 
            } 
          });
        }
      } else {
        setError(otpResult.message || t('otp.errors.verificationFailed'));
      }
    } catch (error) {
      console.error('OTP verification error:', error);
      setError(error.response?.data?.message || t('common.error'));
    } finally {
      setIsLoading(false);
    }
  };

  return (
    <div className="otp-page">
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

      {/* OTP Card */}
      <motion.div 
        className="otp-card"
        initial={{ opacity: 0, y: 50 }}
        animate={{ opacity: 1, y: 0 }}
        transition={{ duration: 0.6, ease: "easeOut" }}
      >
        {/* Header */}
        <div className="otp-header">
          <motion.div 
            className="otp-icon-container"
            initial={{ scale: 0 }}
            animate={{ scale: 1 }}
            transition={{ delay: 0.3, type: "spring", stiffness: 200 }}
          >
            <span className="otp-icon">📧</span>
          </motion.div>
          <motion.h1 
            className="otp-title"
            initial={{ opacity: 0 }}
            animate={{ opacity: 1 }}
            transition={{ delay: 0.4 }}
          >
            {t('otp.title')}
          </motion.h1>
          <motion.p 
            className="otp-subtitle"
            initial={{ opacity: 0 }}
            animate={{ opacity: 1 }}
            transition={{ delay: 0.5 }}
          >
            {isPasswordReset 
              ? (isRTL 
                  ? 'أدخل رمز التحقق المكون من 6 أرقام المرسل إلى بريدك الإلكتروني' 
                  : 'Entrez le code de vérification à 6 chiffres envoyé à votre email')
              : t('otp.subtitle')} <strong>{email}</strong>
          </motion.p>
        </div>

        {/* Form */}
        <form onSubmit={handleSubmit} className="otp-form">
          {/* OTP Input */}
          <motion.div 
            className="form-group"
            initial={{ opacity: 0, y: 20 }}
            animate={{ opacity: 1, y: 0 }}
            transition={{ delay: 0.6 }}
          >
            <label htmlFor="otpCode" className="form-label">
              {t('otp.codeLabel')}
            </label>
            <input
              type="text"
              id="otpCode"
              name="otpCode"
              value={otpCode}
              onChange={handleChange}
              onPaste={handlePaste}
              onInput={handleChange}
              placeholder={t('otp.codePlaceholder')}
              className={`form-input ${error ? 'error' : ''}`}
              disabled={isLoading}
              autoComplete="off"
              inputMode="numeric"
              pattern="[0-9]*"
            />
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

          {/* Submit Button */}
          <motion.button
            type="submit"
            className={`submit-button ${isLoading ? 'loading' : ''}`}
            initial={{ opacity: 0, y: 20 }}
            animate={{ opacity: 1, y: 0 }}
            transition={{ delay: 0.7 }}
            disabled={isLoading}
          >
            {isLoading ? (
              <span className="spinner"></span>
            ) : (
              t('otp.submitButton')
            )}
          </motion.button>

          {/* Resend Link */}
          <motion.div 
            className="resend-link"
            initial={{ opacity: 0 }}
            animate={{ opacity: 1 }}
            transition={{ delay: 0.8 }}
          >
            <p>{t('otp.noCodeReceived')}</p>
            <button 
              type="button" 
              className="resend-btn"
              onClick={() => alert(t('otp.resendComingSoon'))}
            >
              {t('otp.resendCode')}
            </button>
          </motion.div>
        </form>
      </motion.div>
    </div>
  );
};

export default OTPVerification;
