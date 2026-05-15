import React, { useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { useTranslation } from 'react-i18next';
import { motion } from 'framer-motion';
import Input from '../components/Input';
import { useAuth } from '../context/AuthContext';
import { API_BASE_URL } from '../utils/constants';
import './Register.css';

const Register = () => {
  const navigate = useNavigate();
  const { t, i18n } = useTranslation();
  const { login } = useAuth();
  const [formData, setFormData] = useState({
    nom: '',
    prenom: '',
    email: '',
    telephone: '',
    motDePasse: '',
    confirmPassword: '',
    dateNaissance: '',
    adresse: '',
    cin: '',
    statutProfessionnel: '',
    secteurTravail: ''
  });
  
  const [errors, setErrors] = useState({});
  const [isLoading, setIsLoading] = useState(false);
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
    
    // Nom validation
    if (!formData.nom || formData.nom.trim() === '') {
      newErrors.nom = t('register.errors.required');
    }
    
    // Prenom validation
    if (!formData.prenom || formData.prenom.trim() === '') {
      newErrors.prenom = t('register.errors.required');
    }
    
    // Email validation
    if (!formData.email) {
      newErrors.email = t('register.errors.required');
    } else if (!/\S+@\S+\.\S+/.test(formData.email)) {
      newErrors.email = t('register.errors.invalidEmail');
    }
    
    // Telephone validation
    if (!formData.telephone) {
      newErrors.telephone = t('register.errors.required');
    } else if (!/^[0-9]{8}$/.test(formData.telephone.replace(/\s/g, ''))) {
      newErrors.telephone = t('register.errors.invalidPhone');
    }
    
    // Password validation
    if (!formData.motDePasse) {
      newErrors.motDePasse = t('register.errors.required');
    } else if (formData.motDePasse.length < 6) {
      newErrors.motDePasse = t('register.errors.passwordLength');
    }
    
    // Confirm password validation
    if (!formData.confirmPassword) {
      newErrors.confirmPassword = t('register.errors.required');
    } else if (formData.motDePasse !== formData.confirmPassword) {
      newErrors.confirmPassword = t('register.errors.passwordMismatch');
    }
    
    // Date de naissance validation
    if (!formData.dateNaissance) {
      newErrors.dateNaissance = t('register.errors.required');
    } else {
      const birthDate = new Date(formData.dateNaissance);
      const today = new Date();
      let age = today.getFullYear() - birthDate.getFullYear();
      const monthDiff = today.getMonth() - birthDate.getMonth();
      if (monthDiff < 0 || (monthDiff === 0 && today.getDate() < birthDate.getDate())) {
        age--;
      }
      if (age < 18) {
        newErrors.dateNaissance = t('register.errors.ageRequired');
      }
    }
    
    // Adresse validation
    if (!formData.adresse || formData.adresse.trim() === '') {
      newErrors.adresse = t('register.errors.required');
    }

    // CIN validation
    if (!formData.cin || formData.cin.trim() === '') {
      newErrors.cin = isRTL ? 'رقم بطاقة الهوية إجباري' : 'Le numéro CIN est obligatoire';
    } else if (!/^\d{8}$/.test(formData.cin.trim())) {
      newErrors.cin = isRTL ? 'رقم بطاقة الهوية يجب أن يحتوي على 8 أرقام' : 'Le CIN doit contenir exactement 8 chiffres';
    }

    // Statut professionnel validation
    if (!formData.statutProfessionnel) {
      newErrors.statutProfessionnel = isRTL ? 'الوضع المهني إجباري' : 'Le statut professionnel est obligatoire';
    }

    // Secteur travail validation
    if (!formData.secteurTravail) {
      newErrors.secteurTravail = isRTL ? 'قطاع العمل إجباري' : 'Le secteur de travail est obligatoire';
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
      // First check if email already exists
      console.log('Checking email availability:', formData.email);
      const checkResponse = await fetch(`${API_BASE_URL}/client/check-email?email=${encodeURIComponent(formData.email)}`, {
        method: 'POST'
      });
      
      console.log('Check email response status:', checkResponse.status);
      const checkData = await checkResponse.json();
      
      console.log('Email check response:', checkData);
      
      if (!checkData.available) {
        console.log('Email is NOT available');
        setErrors({ 
          email: isRTL 
            ? 'هذا البريد الإلكتروني مسجل بالفعل' 
            : 'Cet email est déjà utilisé' 
        });
        setIsLoading(false);
        return;
      }
      
      console.log('Email is available, proceeding with registration...');
      
      // Prepare data for API - NO OTP REQUIRED
      const registerData = {
        nom: formData.nom,
        prenom: formData.prenom,
        email: formData.email,
        telephone: formData.telephone.replace(/\s/g, ''),
        motDePasse: formData.motDePasse,
        dateNaissance: formData.dateNaissance,
        adresse: formData.adresse,
        cin: formData.cin.trim(),
        statutProfessionnel: formData.statutProfessionnel,
        secteurTravail: formData.secteurTravail
      };
      
      console.log('Sending registration data:', registerData);
      
      const response = await fetch(`${API_BASE_URL}/client/register`, {
        method: 'POST',
        headers: {
          'Content-Type': 'application/json',
        },
        body: JSON.stringify(registerData)
      });
      
      console.log('Registration response status:', response.status);
      const data = await response.json();
      console.log('Registration response data:', data);
      
      if (response.ok && data.success) {
        // Connexion automatique avec les credentials saisis — pas besoin de repasser par /login
        const loginResult = await login(formData.email, formData.motDePasse);
        if (loginResult.success) {
          // Redirection vers la page d'accueil — l'utilisateur voit son espace
          // personnalisé avec "Bienvenue Mr/Mme …" et les actions disponibles.
          navigate('/');
        } else {
          // Connexion auto échouée (cas rare) — rediriger vers login avec message
          navigate('/login', {
            state: {
              message: isRTL
                ? 'تم التسجيل بنجاح! يمكنك الآن تسجيل الدخول'
                : 'Inscription réussie ! Vous pouvez maintenant vous connecter.',
              email: formData.email
            }
          });
        }
      } else {
        setErrors({ submit: data.message || t('register.errors.registrationFailed') });
      }
    } catch (error) {
      console.error('Registration error:', error);
      setErrors({ submit: t('register.errors.connectionError') });
    } finally {
      setIsLoading(false);
    }
  };

  return (
    <div className="register-page">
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

      {/* Register Card */}
      <motion.div 
        className="register-card"
        initial={{ opacity: 0, y: 50 }}
        animate={{ opacity: 1, y: 0 }}
        transition={{ duration: 0.6, ease: "easeOut" }}
      >
        {/* Header */}
        <div className="register-header">
          <motion.h1 
            className="register-title"
            initial={{ opacity: 0 }}
            animate={{ opacity: 1 }}
            transition={{ delay: 0.3 }}
          >
            {t('register.title')}
          </motion.h1>
          <motion.p 
            className="register-subtitle"
            initial={{ opacity: 0 }}
            animate={{ opacity: 1 }}
            transition={{ delay: 0.4 }}
          >
            {t('register.subtitle')}
          </motion.p>
        </div>

        {/* Form */}
        <form onSubmit={handleSubmit} className="register-form">
          {/* Personal Information Section */}
          <div className="form-section">
            <h3 className="section-title">{t('register.personalInfo')}</h3>
            
            <div className="form-row">
              <Input
                label={t('register.nom')}
                name="nom"
                value={formData.nom}
                onChange={handleChange}
                error={errors.nom}
                placeholder={t('register.nomPlaceholder')}
                icon="👤"
                required
                disabled={isLoading}
              />
              
              <Input
                label={t('register.prenom')}
                name="prenom"
                value={formData.prenom}
                onChange={handleChange}
                error={errors.prenom}
                placeholder={t('register.prenomPlaceholder')}
                icon="👤"
                required
                disabled={isLoading}
              />
            </div>

            <Input
              label={t('register.email')}
              name="email"
              type="email"
              value={formData.email}
              onChange={handleChange}
              error={errors.email}
              placeholder={t('register.emailPlaceholder')}
              icon="📧"
              required
              disabled={isLoading}
            />

            <Input
              label={t('register.telephone')}
              name="telephone"
              type="tel"
              value={formData.telephone}
              onChange={handleChange}
              error={errors.telephone}
              placeholder={t('register.telephonePlaceholder')}
              icon="📱"
              required
              disabled={isLoading}
            />

            <Input
              label={t('register.dateNaissance')}
              name="dateNaissance"
              type="date"
              value={formData.dateNaissance}
              onChange={handleChange}
              error={errors.dateNaissance}
              icon="📅"
              required
              disabled={isLoading}
              min="1900-01-01"
              max={new Date().toISOString().split('T')[0]}
            />

            <div className="form-group-full">
              <label htmlFor="adresse" className="form-label">
                {t('register.adresse')} <span className="required">*</span>
              </label>
              <textarea
                id="adresse"
                name="adresse"
                value={formData.adresse}
                onChange={handleChange}
                placeholder={t('register.adressePlaceholder')}
                className={`form-textarea ${errors.adresse ? 'error' : ''}`}
                rows={3}
                disabled={isLoading}
                required
              />
              {errors.adresse && (
                <motion.span 
                  className="error-message"
                  initial={{ opacity: 0, y: -10 }}
                  animate={{ opacity: 1, y: 0 }}
                >
                  {errors.adresse}
                </motion.span>
              )}
            </div>

            {/* CIN */}
            <div className="form-group-full">
              <label htmlFor="cin" className="form-label">
                {isRTL ? 'رقم بطاقة الهوية (CIN) *' : 'Numéro CIN *'}
              </label>
              <div className="input-wrapper">
                <span className="input-icon">🪪</span>
                <input
                  id="cin"
                  type="text"
                  name="cin"
                  value={formData.cin}
                  onChange={(e) => {
                    const v = e.target.value.replace(/\D/g, '').slice(0, 8);
                    setFormData(prev => ({ ...prev, cin: v }));
                    if (errors.cin) setErrors(prev => ({ ...prev, cin: '' }));
                  }}
                  placeholder={isRTL ? 'مثال: 12345678' : 'Ex: 12345678'}
                  className={`form-input ${errors.cin ? 'error' : ''}`}
                  maxLength={8}
                  disabled={isLoading}
                  required
                />
              </div>
              {errors.cin && (
                <motion.span className="error-message" initial={{ opacity: 0, y: -10 }} animate={{ opacity: 1, y: 0 }}>
                  {errors.cin}
                </motion.span>
              )}
            </div>

            {/* Statut professionnel */}
            <div className="form-group-full">
              <label htmlFor="statutProfessionnel" className="form-label">
                {isRTL ? 'الوضع المهني *' : 'Statut professionnel *'}
              </label>
              <select
                id="statutProfessionnel"
                name="statutProfessionnel"
                value={formData.statutProfessionnel}
                onChange={handleChange}
                className={`form-input ${errors.statutProfessionnel ? 'error' : ''}`}
                disabled={isLoading}
                required
              >
                <option value="">{isRTL ? 'اختر...' : 'Sélectionnez...'}</option>
                <option value="GERANT">{isRTL ? 'مسير' : 'Gérant'}</option>
                <option value="NON_GERANT">{isRTL ? 'غير مسير' : 'Non gérant'}</option>
              </select>
              {errors.statutProfessionnel && (
                <motion.span className="error-message" initial={{ opacity: 0, y: -10 }} animate={{ opacity: 1, y: 0 }}>
                  {errors.statutProfessionnel}
                </motion.span>
              )}
            </div>

            {/* Secteur de travail */}
            <div className="form-group-full">
              <label htmlFor="secteurTravail" className="form-label">
                {isRTL ? 'قطاع العمل *' : 'Secteur de travail *'}
              </label>
              <select
                id="secteurTravail"
                name="secteurTravail"
                value={formData.secteurTravail}
                onChange={handleChange}
                className={`form-input ${errors.secteurTravail ? 'error' : ''}`}
                disabled={isLoading}
                required
              >
                <option value="">{isRTL ? 'اختر...' : 'Sélectionnez...'}</option>
                <option value="PRIVE">{isRTL ? 'خاص' : 'Privé'}</option>
                <option value="PUBLIC">{isRTL ? 'عمومي' : 'Public'}</option>
              </select>
              {errors.secteurTravail && (
                <motion.span className="error-message" initial={{ opacity: 0, y: -10 }} animate={{ opacity: 1, y: 0 }}>
                  {errors.secteurTravail}
                </motion.span>
              )}
            </div>
          </div>

          {/* Password Section */}
          <div className="form-section">
            <h3 className="section-title">{t('register.passwordSection')}</h3>
            
            <Input
              label={t('register.motDePasse')}
              name="motDePasse"
              type="password"
              value={formData.motDePasse}
              onChange={handleChange}
              error={errors.motDePasse}
              placeholder={t('register.passwordPlaceholder')}
              icon="🔒"
              required
              disabled={isLoading}
            />

            <Input
              label={t('register.confirmPassword')}
              name="confirmPassword"
              type="password"
              value={formData.confirmPassword}
              onChange={handleChange}
              error={errors.confirmPassword}
              placeholder={t('register.confirmPasswordPlaceholder')}
              icon="🔒"
              required
              disabled={isLoading}
            />
          </div>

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
            transition={{ delay: 0.5 }}
            disabled={isLoading}
          >
            {isLoading ? (
              <span className="spinner"></span>
            ) : (
              t('register.submitButton')
            )}
          </motion.button>

          {/* Login Link */}
          <motion.div 
            className="login-link"
            initial={{ opacity: 0 }}
            animate={{ opacity: 1 }}
            transition={{ delay: 0.6 }}
          >
            {t('register.haveAccount')}{' '}
            <Link to="/login" className="login-btn">
              {t('register.login')}
            </Link>
          </motion.div>
        </form>
      </motion.div>
    </div>
  );
};

export default Register;
