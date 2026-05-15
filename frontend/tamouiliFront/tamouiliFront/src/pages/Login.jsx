import React, { useState } from 'react';
import { Link, useNavigate, useLocation } from 'react-router-dom';
import { useTranslation } from 'react-i18next';
import { motion } from 'framer-motion';
import { API_BASE_URL } from '../utils/constants';
import logoZitouna from '../assets/images/logo-zitouna.png';
import './Login.css';

const Login = () => {
  const navigate = useNavigate();
  const location = useLocation();
  const { t, i18n } = useTranslation();
  const [formData, setFormData] = useState({
    email: '',
    motDePasse: ''
  });
  const [errors, setErrors] = useState({});
  const [isLoading, setIsLoading] = useState(false);
  const [isRTL, setIsRTL] = useState(i18n.language === 'ar');

  // Get the redirect path from location state (if coming from protected route)
  const from = location.state?.from || null;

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
    // Clear error when user starts typing
    if (errors[name]) {
      setErrors(prev => ({
        ...prev,
        [name]: ''
      }));
    }
  };

  const validateForm = () => {
    const newErrors = {};
    
    if (!formData.email) {
      newErrors.email = t('login.errors.required');
    } else if (!/\S+@\S+\.\S+/.test(formData.email)) {
      newErrors.email = t('login.errors.invalidEmail');
    }
    
    if (!formData.motDePasse) {
      newErrors.motDePasse = t('login.errors.required');
    } else if (formData.motDePasse.length < 6) {
      newErrors.motDePasse = t('login.errors.passwordLength');
    }
    
    return newErrors;
  };

  const handleSubmit = async (e) => {
    e.preventDefault();
    
    const newErrors = validateForm();
    if (Object.keys(newErrors).length > 0) {
      setErrors(newErrors);
      return;
    }
    
    setIsLoading(true);
    setErrors({});
    
    try {
      // Single generic login endpoint for both clients and employees
      const loginEndpoint = '/auth/login';
      
      console.log('🔐 Login attempt:', {
        email: formData.email,
        endpoint: loginEndpoint
      });
      
      const response = await fetch(`${API_BASE_URL}${loginEndpoint}`, {
        method: 'POST',
        headers: {
          'Content-Type': 'application/json',
        },
        body: JSON.stringify({
          email: formData.email.trim(),
          motDePasse: formData.motDePasse.trim()
        })
      });
      
      const data = await response.json();
      
      if (response.ok && data.success) {
        // Clear any existing user data first
        localStorage.removeItem('user');
        localStorage.removeItem('token');
        localStorage.removeItem('refreshToken');
        
        console.log('📦 Login response data:', data);
        
        // Store new token and user info — synchronous writes before redirect
        const userData = {
          id: data.clientId,
          email: data.email,
          nom: data.nom || '',
          prenom: data.prenom || '',
          role: data.role
        };

        localStorage.setItem('token', data.token);
        localStorage.setItem('refreshToken', data.refreshToken || '');
        localStorage.setItem('user', JSON.stringify(userData));

        // Verify the write succeeded before redirecting
        const storedToken = localStorage.getItem('token');
        const storedUser  = localStorage.getItem('user');

        console.log('✅ Login successful — storage verified:', {
          tokenOk: !!storedToken,
          userOk:  !!storedUser,
          role: data.role
        });

        if (!storedToken || !storedUser) {
          console.error('❌ localStorage write failed — aborting redirect');
          setErrors({ submit: 'Erreur de session. Veuillez réessayer.' });
          return;
        }

        // Determine redirect target
        let redirectTo = '/';
        if (data.role === 'EMPLOYEE' || data.role === 'ROLE_EMPLOYEE') {
          redirectTo = '/employe/dashboard';
          console.log('🔀 Redirecting to employee dashboard');
        } else if (from) {
          redirectTo = from;
          console.log('🔀 Redirecting to protected route:', from);
        } else {
          console.log('🔀 Redirecting to home page (/)');
        }

        // Small delay to ensure localStorage is flushed before full page reload
        setTimeout(() => { window.location.href = redirectTo; }, 50);
      } else {
        setErrors({ submit: data.message || t('login.errors.authenticationFailed') });
      }
    } catch (error) {
      console.error('Login error:', error);
      setErrors({ submit: t('login.errors.connectionError') });
    } finally {
      setIsLoading(false);
    }
  };

  return (
    <div className="login-page">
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

      {/* Login Card */}
      <motion.div 
        className="login-card"
        initial={{ opacity: 0, y: 50 }}
        animate={{ opacity: 1, y: 0 }}
        transition={{ duration: 0.6, ease: "easeOut" }}
      >
        {/* Header */}
        <div className="login-header">
          <motion.div 
            className="logo-container"
            initial={{ scale: 0 }}
            animate={{ scale: 1 }}
            transition={{ delay: 0.3, type: "spring", stiffness: 200 }}
          >
            <img src={logoZitouna} alt="Banque Zitouna" />
          </motion.div>
          <motion.h1 
            className="login-title"
            initial={{ opacity: 0 }}
            animate={{ opacity: 1 }}
            transition={{ delay: 0.4 }}
          >
            {t('login.title')}
          </motion.h1>
          <motion.p 
            className="login-subtitle"
            initial={{ opacity: 0 }}
            animate={{ opacity: 1 }}
            transition={{ delay: 0.5 }}
          >
            {t('login.subtitle')}
          </motion.p>
        </div>

        {/* Form */}
        <form onSubmit={handleSubmit} className="login-form">
          {/* Email Field */}
          <motion.div 
            className="form-group"
            initial={{ opacity: 0, x: -30 }}
            animate={{ opacity: 1, x: 0 }}
            transition={{ delay: 0.6 }}
          >
            <label htmlFor="email" className="form-label">
              {t('login.email')}
            </label>
            <div className="input-wrapper">
              <span className="input-icon">📧</span>
              <input
                type="email"
                id="email"
                name="email"
                value={formData.email}
                onChange={handleChange}
                placeholder={t('login.emailPlaceholder')}
                className={`form-input ${errors.email ? 'error' : ''}`}
                disabled={isLoading}
              />
            </div>
            {errors.email && (
              <motion.span 
                className="error-message"
                initial={{ opacity: 0, y: -10 }}
                animate={{ opacity: 1, y: 0 }}
              >
                {errors.email}
              </motion.span>
            )}
          </motion.div>

          {/* Password Field */}
          <motion.div 
            className="form-group"
            initial={{ opacity: 0, x: -30 }}
            animate={{ opacity: 1, x: 0 }}
            transition={{ delay: 0.7 }}
          >
            <div className="password-header">
              <label htmlFor="motDePasse" className="form-label">
                {t('login.password')}
              </label>
              <Link to="/forgot-password" className="forgot-password-link">
                {t('login.forgotPassword')}
              </Link>
            </div>
            <div className="input-wrapper">
              <span className="input-icon">🔒</span>
              <input
                type="password"
                id="motDePasse"
                name="motDePasse"
                value={formData.motDePasse}
                onChange={handleChange}
                placeholder={t('login.passwordPlaceholder')}
                className={`form-input ${errors.motDePasse ? 'error' : ''}`}
                disabled={isLoading}
              />
            </div>
            {errors.motDePasse && (
              <motion.span 
                className="error-message"
                initial={{ opacity: 0, y: -10 }}
                animate={{ opacity: 1, y: 0 }}
              >
                {errors.motDePasse}
              </motion.span>
            )}
          </motion.div>

          {/* Submit Error */}
          {errors.submit && (
            <motion.div 
              className="submit-error"
              initial={{ opacity: 0 }}
              animate={{ opacity: 1 }}
            >
              {errors.submit}
            </motion.div>
          )}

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
              t('login.submitButton')
            )}
          </motion.button>

          {/* Register Link */}
          <motion.div 
            className="register-link"
            initial={{ opacity: 0 }}
            animate={{ opacity: 1 }}
            transition={{ delay: 0.9 }}
          >
            {t('login.noAccount')}{' '}
            <Link to="/register" className="register-btn">
              {t('login.createAccount')}
            </Link>
          </motion.div>
        </form>
      </motion.div>
    </div>
  );
};

export default Login;
