import React, { useState, useEffect } from 'react';
import { useLocation, useNavigate } from 'react-router-dom';
import { useTranslation } from 'react-i18next';
import { useAuth } from '../context/AuthContext';
import simulationService from '../services/simulationService';
import './Simulation.css';

/**
 * Standard Form-based Simulation Page
 * Collects user input via a clear form to calculate financing options via the backend
 */
const Simulation = () => {
  const { t, i18n } = useTranslation();
  const location = useLocation();
  const navigate = useNavigate();
  const { isAuthenticated } = useAuth();
  const [isRTL, setIsRTL] = useState(i18n.language === 'ar');

  const searchParams = new URLSearchParams(location.search);
  const modeParam = searchParams.get('mode') || 'prix';

  const [formData, setFormData] = useState({
    puissanceFiscale: '4',
    typeFinancement: 'VOITURE_NEUVE',
    prixVehicule: '',
    apport: '',
    revenuBrut: '',
    mensualiteAutresFinancements: '',
    dureeRemboursement: '',
    mensualiteSouhaitee: '', // For Mode 2: capacity-based
    statutClient: '', // 'GERANT' or 'NON_GERANT'
    secteurTravail: '', // 'PRIVE' or 'PUBLIC'
    ageVehicule: '' // For VOITURE_OCCASION only
  });

  const [result, setResult] = useState(null);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState('');
  const [requiredDocuments, setRequiredDocuments] = useState([]);

  // Auto calculate apport minimum visually
  const [apportHint, setApportHint] = useState(0);

  useEffect(() => {
    setIsRTL(i18n.language === 'ar');
  }, [i18n.language]);

  // Translations - define early to use in validation
  const isfr = i18n.language === 'fr';

  // Derive visual hint - calculate apport based on puissance fiscale rules
  useEffect(() => {
    if (formData.prixVehicule) {
      const parsed = parseFloat(formData.prixVehicule);
      const cv = parseInt(formData.puissanceFiscale, 10);
      
      if (!isNaN(parsed) && !isNaN(cv)) {
        let apportPercentage = 0.20; // Default 20% for ≤4 CV
        
        // Apply business rules based on puissance fiscale
        if (cv >= 5 && cv <= 8) {
          apportPercentage = 0.40; // 40% for 5-8 CV
        } else if (cv >= 9) {
          apportPercentage = 0.70; // 70% for ≥9 CV
        }
        
        setApportHint((parsed * apportPercentage).toFixed(2));
      } else {
        setApportHint(0);
      }
    } else {
      setApportHint(0);
    }
  }, [formData.prixVehicule, formData.puissanceFiscale]);

  const handleChange = (e) => {
    const { name, value } = e.target;
    setFormData(prev => ({
      ...prev,
      [name]: value
    }));
  };

  const handleSubmit = async (e) => {
    e.preventDefault();
    setError('');
    setResult(null);
    setRequiredDocuments([]);

    // Validation des nouveaux champs — uniquement pour les visiteurs non connectés
    if (!isAuthenticated) {
      if (!formData.statutClient) {
        setError(isfr ? 'Veuillez sélectionner votre statut professionnel' : 'الرجاء اختيار الوضع المهني');
        return;
      }
      if (!formData.secteurTravail) {
        setError(isfr ? 'Veuillez sélectionner votre secteur de travail' : 'الرجاء اختيار قطاع العمل');
        return;
      }
    }

    // Validation des champs obligatoires
    if (!formData.revenuBrut || parseFloat(formData.revenuBrut) < 450) {
      setError(isfr ? 'Le revenu brut doit être au moins 450 DT' : 'الدخل الخام يجب أن يكون على الأقل 450 دينار');
      return;
    }

    if (!formData.dureeRemboursement || parseInt(formData.dureeRemboursement) < 1) {
      setError(isfr ? 'Veuillez entrer une durée de remboursement valide' : 'الرجاء إدخال مدة استخلاص صحيحة');
      return;
    }

    // Validation de la durée selon le type de véhicule
    const duree = parseInt(formData.dureeRemboursement, 10);
    const maxDuree = formData.typeFinancement === 'VOITURE_NEUVE' ? 7 : 5;
    if (duree > maxDuree) {
      setError(isfr 
        ? `La durée maximale est de ${maxDuree} ans pour ${formData.typeFinancement === 'VOITURE_NEUVE' ? 'une voiture neuve' : 'une voiture occasion'}` 
        : `المدة القصوى هي ${maxDuree} سنوات لـ${formData.typeFinancement === 'VOITURE_NEUVE' ? 'سيارة جديدة' : 'سيارة مستعملة'}`
      );
      return;
    }

    // Mode 1 specific validations
    if (modeParam === 'prix') {
      if (!formData.prixVehicule || parseFloat(formData.prixVehicule) <= 0) {
        setError(isfr ? 'Veuillez entrer un prix de véhicule valide' : 'الرجاء إدخال سعر سيارة صحيح');
        return;
      }

      // Validation de l'apport minimum
      const apportMin = parseFloat(apportHint);
      const apport = formData.apport ? parseFloat(formData.apport) : 0;
      if (apport < apportMin) {
        const cv = parseInt(formData.puissanceFiscale, 10);
        let percentage = 20;
        if (cv >= 5 && cv <= 8) percentage = 40;
        else if (cv >= 9) percentage = 70;
        
        setError(isfr 
          ? `L'apport propre doit être au moins ${apportMin.toFixed(2)} DT (${percentage}% du TPA)` 
          : `التمويل الذاتي يجب أن يكون على الأقل ${apportMin.toFixed(2)} دينار (${percentage}٪ من السعر)`
        );
        return;
      }

      // Validation de l'apport maximum : apport ne peut pas dépasser le TPA
      const tpa = parseFloat(formData.prixVehicule);
      if (apport >= tpa) {
        setError(isfr
          ? `L'apport propre (${apport.toFixed(2)} DT) ne peut pas être supérieur ou égal au prix du véhicule (${tpa.toFixed(2)} DT). Si vous pouvez financer la totalité, aucun crédit n'est nécessaire.`
          : `التمويل الذاتي (${apport.toFixed(2)} دينار) لا يمكن أن يتجاوز أو يساوي سعر السيارة (${tpa.toFixed(2)} دينار).`
        );
        return;
      }
    }

    // Mode 2 specific validations
    if (modeParam === 'capacite') {
      if (!formData.apport || parseFloat(formData.apport) <= 0) {
        setError(isfr ? 'Veuillez entrer un apport propre valide' : 'الرجاء إدخال تمويل ذاتي صحيح');
        return;
      }
    }

    // Validation âge véhicule occasion (les deux modes)
    if (formData.typeFinancement === 'VOITURE_OCCASION') {
      const age = parseInt(formData.ageVehicule, 10);
      if (!formData.ageVehicule || isNaN(age) || age <= 0) {
        setError(isfr ? "Veuillez indiquer l'âge du véhicule" : 'الرجاء تحديد عمر السيارة');
        return;
      }
      if (age >= 5) {
        setError(isfr
          ? "L'âge du véhicule doit être inférieur à 5 ans pour être éligible au financement"
          : 'يجب أن يكون عمر السيارة أقل من 5 سنوات للتأهل للتمويل');
        return;
      }
    }

    setLoading(true);

    // Prepare data based on mode
    const requestData = {
      puissanceFiscale: parseInt(formData.puissanceFiscale, 10),
      typeFinancement: formData.typeFinancement,
      revenuBrut: parseFloat(formData.revenuBrut),
      mensualiteAutresFinancements: formData.mensualiteAutresFinancements ? parseFloat(formData.mensualiteAutresFinancements) : 0,
      dureeRemboursement: duree,
      apport: formData.apport ? parseFloat(formData.apport) : 0
    };

    // Add prixVehicule only in Mode 1 (price-based simulation)
    if (modeParam === 'prix' && formData.prixVehicule) {
      requestData.prixVehicule = parseFloat(formData.prixVehicule);
    }
    // For Mode 2 (capacity-based), prixVehicule will be null/undefined, triggering capacity mode in backend

    try {
      const simulationResult = await simulationService.simulateFinancement(requestData);
      setResult(simulationResult);
      
      // Fetch required documents based on client profile
      try {
        const docsResponse = await simulationService.getRequiredDocuments({
          isGerant: formData.statutClient === 'GERANT',
          secteur: formData.secteurTravail || 'PRIVE',
          typeVehicule: formData.typeFinancement || 'VOITURE_NEUVE',
          mensualiteAutresFinancements: formData.mensualiteAutresFinancements || 0
        });
        setRequiredDocuments(docsResponse);
      } catch (docError) {
        console.error('Error fetching required documents:', docError);
        // Don't block the simulation result if documents fetch fails
        setRequiredDocuments([]);
      }
    } catch (err) {
      console.error('Simulation error:', err);
      setError(
        i18n.language === 'fr' 
          ? 'Une erreur est survenue lors de la simulation. Veuillez vérifier vos données.' 
          : 'حدث خطأ أثناء المحاكاة. يرجى التحقق من بياناتك.'
      );
    } finally {
      setLoading(false);
    }
  };

  const handleReset = () => {
    setResult(null);
    setError('');
    setRequiredDocuments([]);
    setFormData({
      puissanceFiscale: '4',
      typeFinancement: 'VOITURE_NEUVE',
      prixVehicule: '',
      apport: '',
      revenuBrut: '',
      mensualiteAutresFinancements: '',
      dureeRemboursement: '',
      mensualiteSouhaitee: '',
      statutClient: '',
      secteurTravail: '',
      ageVehicule: ''
    });
  };

  const handleAjoutDemande = () => {
    if (!isAuthenticated) {
      navigate('/login', { state: { from: '/ajout-demande' } });
    } else {
      navigate('/ajout-demande');
    }
  };

  const handleAnnuler = () => {
    navigate('/');
  };

  const goBack = () => {
    navigate('/');
  };

  return (
    <div className={`simulation-container ${isRTL ? 'rtl' : ''}`}>
      <div className="simulation-wrapper">
        <div className="simulation-header">
          <div style={{ display: 'flex', alignItems: 'center', gap: '1rem' }}>
            <button onClick={goBack} className="back-btn" title="Retour">⬅</button>
            <h2>
              {modeParam === 'prix' 
                ? (isfr ? 'Je connais le prix du bien' : 'عندي فكرة على سعر السيارة') 
                : (isfr ? 'Capacité de remboursement' : 'حسب قدرتي على الخلاص')}
            </h2>
          </div>
          <button 
            className="lang-switch"
            onClick={() => i18n.changeLanguage(isfr ? 'ar' : 'fr')}
          >
            {isfr ? 'العربية' : 'Français'}
          </button>
        </div>

        {error && (
          <div className="error-message">
            {error}
          </div>
        )}

        {!result ? (
          <form className="simulation-form" onSubmit={handleSubmit}>
            <div className="form-group">
              <label>{isfr ? 'Puissance fiscale *' : 'القوة الجبائية *'}</label>
              <select 
                className="form-control" 
                name="puissanceFiscale" 
                value={formData.puissanceFiscale} 
                onChange={handleChange}
                required
              >
                <option value="4">4 CV</option>
                <option value="5">5 CV</option>
                <option value="6">6 CV</option>
                <option value="7">7 CV</option>
                <option value="8">8 CV</option>
                <option value="9">9+ CV</option>
              </select>
            </div>

            <div className="form-group">
              <label>{isfr ? 'Type de véhicule *' : 'نوع السيارة *'}</label>
              <select 
                className="form-control" 
                name="typeFinancement" 
                value={formData.typeFinancement} 
                onChange={handleChange}
                required
              >
                <option value="VOITURE_NEUVE">{isfr ? 'Voiture Neuve' : 'سيارة جديدة'}</option>
                <option value="VOITURE_OCCASION">{isfr ? 'Voiture Occasion' : 'سيارة مستعملة'}</option>
              </select>
            </div>

            {/* Statut professionnel + Secteur — visiteurs uniquement.
                Les clients connectés ont déjà ces infos dans leur profil. */}
            {!isAuthenticated && (
              <>
                <div className="form-group">
                  <label>{isfr ? 'Statut professionnel *' : 'الوضع المهني *'}</label>
                  <select 
                    className="form-control" 
                    name="statutClient" 
                    value={formData.statutClient} 
                    onChange={handleChange}
                    required
                  >
                    <option value="">{isfr ? 'Sélectionnez...' : 'اختر...'}</option>
                    <option value="GERANT">{isfr ? 'Gérant' : 'مسير'}</option>
                    <option value="NON_GERANT">{isfr ? 'Non gérant' : 'غير مسير'}</option>
                  </select>
                </div>

                <div className="form-group">
                  <label>{isfr ? 'Secteur de travail *' : 'قطاع العمل *'}</label>
                  <select 
                    className="form-control" 
                    name="secteurTravail" 
                    value={formData.secteurTravail} 
                    onChange={handleChange}
                    required
                  >
                    <option value="">{isfr ? 'Sélectionnez...' : 'اختر...'}</option>
                    <option value="PRIVE">{isfr ? 'Privé' : 'خاص'}</option>
                    <option value="PUBLIC">{isfr ? 'Public' : 'عمومي'}</option>
                  </select>
                </div>
              </>
            )}

            {/* Mode 1: User knows the price - Show TPA and Apport fields */}
            {modeParam === 'prix' && (
              <>
                <div className="form-group">
                  <label>{isfr ? "Total Prix d'Acquisition (TPA) *" : 'سعر السيارة الكلي (دينار) *'}</label>
                  <input 
                    type="number" 
                    className="form-control" 
                    name="prixVehicule"
                    min="1000"
                    value={formData.prixVehicule} 
                    onChange={handleChange}
                    placeholder={isfr ? 'Ex: 50000' : 'مثال: 50000'}
                    required
                  />
                </div>

                <div className="form-group">
                  <label>{isfr ? 'Apport Propre' : 'التمويل الذاتي'}</label>
                  <input 
                    type="number" 
                    className="form-control" 
                    name="apport"
                    min={apportHint}
                    value={formData.apport} 
                    onChange={handleChange}
                    placeholder={isfr ? `Ex: ${apportHint || 10000}` : `مثال: ${apportHint || 10000}`}
                  />
                  <span className="input-hint">
                    {(() => {
                      const cv = parseInt(formData.puissanceFiscale, 10);
                      let percentage = 20;
                      if (cv >= 5 && cv <= 8) percentage = 40;
                      else if (cv >= 9) percentage = 70;
                      
                      return isfr 
                        ? `Minimum ${apportHint} DT (${percentage}% of TPA)` 
                        : `الحد الأدنى ${apportHint} دينار (${percentage}٪ من السعر)`;
                    })()}
                  </span>
                </div>
              </>
            )}

            {/* Mode 2: User knows their apport - Show only Apport field (no TPA) */}
            {modeParam === 'capacite' && (
              <div className="form-group">
                <label>{isfr ? 'Apport Propre *' : 'التمويل الذاتي *'}</label>
                <input 
                  type="number" 
                  className="form-control" 
                  name="apport"
                  min="0"
                  value={formData.apport} 
                  onChange={handleChange}
                  placeholder={isfr ? 'Ex: 10000' : 'مثال: 10000'}
                  required
                />
                <span className="input-hint">
                  {isfr
                    ? 'Montant que vous pouvez apporter (estimation)'
                    : 'المبلغ الذي يمكنك تقديمه (تقدير)'}
                </span>
              </div>
            )}

            {/* Champ âge véhicule — uniquement pour Voiture Occasion (les deux modes) */}
            {formData.typeFinancement === 'VOITURE_OCCASION' && (
              <div className="form-group">
                <label>{isfr ? 'Âge du véhicule (années) *' : 'عمر السيارة (سنوات) *'}</label>
                <input
                  type="number"
                  className="form-control"
                  name="ageVehicule"
                  min="1"
                  max="4"
                  value={formData.ageVehicule}
                  onChange={handleChange}
                  placeholder={isfr ? 'Ex: 3' : 'مثال: 3'}
                  required
                />
                <span className="input-hint" style={{ color: formData.ageVehicule && parseInt(formData.ageVehicule) >= 5 ? '#dc3545' : undefined }}>
                  {isfr
                    ? 'Le véhicule doit avoir moins de 5 ans pour être éligible'
                    : 'يجب أن يكون عمر السيارة أقل من 5 سنوات للتأهل'}
                </span>
              </div>
            )}

            <div className="form-group">
              <label>{isfr ? 'Revenu brut mensuel *' : 'الدخل الخام الشهري *'}</label>
              <input 
                type="number" 
                className="form-control" 
                name="revenuBrut"
                min="0"
                value={formData.revenuBrut} 
                onChange={handleChange}
                placeholder={isfr ? 'Ex: 2500' : 'مثال: 2500'}
                required
              />
            </div>

            <div className="form-group">
              <label>{isfr ? 'Mensualité autres financements' : 'أقساط قروض أخرى (إن وجدت)'}</label>
              <input 
                type="number" 
                className="form-control" 
                name="mensualiteAutresFinancements"
                min="0"
                value={formData.mensualiteAutresFinancements} 
                onChange={handleChange}
                placeholder="0"
              />
            </div>

            <div className="form-group">
              <label>{isfr ? 'Durée de remboursement (Années) *' : 'مدة الاستخلاص (سنوات) *'}</label>
              <input 
                type="number" 
                className="form-control" 
                name="dureeRemboursement"
                min="1"
                max={formData.typeFinancement === 'VOITURE_NEUVE' ? 7 : 5}
                value={formData.dureeRemboursement} 
                onChange={handleChange}
                placeholder={isfr ? 'Ex: 5' : 'مثال: 5'}
                required
              />
              <span className="input-hint">
                {isfr 
                  ? (formData.typeFinancement === 'VOITURE_NEUVE' ? 'Max 7 ans pour voiture neuve' : 'Max 5 ans pour voiture occasion') 
                  : (formData.typeFinancement === 'VOITURE_NEUVE' ? 'أقصى حد 7 سنوات للسيارة الجديدة' : 'أقصى حد 5 سنوات للسيارة المستعملة')
                }
              </span>
            </div>

            <div style={{ display: 'flex', gap: '1rem', marginTop: '1rem' }}>
              <button type="submit" className="submit-btn" disabled={loading} style={{ flex: 1 }}>
                {loading 
                  ? (isfr ? 'Calcul en cours...' : 'جاري الحساب...') 
                  : (isfr ? 'Calculer ma simulation' : 'احسب المحاكاة')}
              </button>
              <button type="button" className="submit-btn" onClick={handleAnnuler} style={{ flex: 1, backgroundColor: '#dc3545' }}>
                {isfr ? 'Annuler' : 'إلغاء'}
              </button>
            </div>

            <button type="button" className="submit-btn" onClick={handleAjoutDemande} style={{ marginTop: '1rem', backgroundColor: '#A0D649' }}>
              {isfr ? 'Ajouter une demande' : 'إضافة طلب'}
            </button>
          </form>
        ) : (
          <div className="result-card">
            <h3>{isfr ? 'Résultats de la Simulation' : 'نتائج المحاكاة'}</h3>
            
            {/* Informations saisies */}
            <div className="input-summary-card">
              <h4>{isfr ? '📋 Informations saisies' : '📋 المعلومات المدخلة'}</h4>
              <div className="summary-grid">
                {modeParam === 'prix' && (
                  <div className="summary-item">
                    <span className="summary-label">{isfr ? 'Prix véhicule' : 'سعر السيارة'}</span>
                    <span className="summary-value">{formData.prixVehicule ? `${simulationService.formatCurrency(parseFloat(formData.prixVehicule), i18n.language)}` : '-'}</span>
                  </div>
                )}
                <div className="summary-item">
                  <span className="summary-label">{isfr ? 'Apport' : 'المساهمة الذاتية'}</span>
                  <span className="summary-value">{formData.apport ? `${simulationService.formatCurrency(parseFloat(formData.apport), i18n.language)}` : '-'}</span>
                </div>
                <div className="summary-item">
                  <span className="summary-label">{isfr ? 'Revenu brut' : 'الدخل الإجمالي'}</span>
                  <span className="summary-value">{formData.revenuBrut ? `${simulationService.formatCurrency(parseFloat(formData.revenuBrut), i18n.language)}` : '-'}</span>
                </div>
                <div className="summary-item">
                  <span className="summary-label">{isfr ? 'Durée' : 'المدة'}</span>
                  <span className="summary-value">{formData.dureeRemboursement} {isfr ? 'ans' : 'سنوات'}</span>
                </div>
              </div>
            </div>
            
            <div className="result-grid">
              
              {modeParam === 'prix' ? (
                // CASE 1 RESULT DISPLAY
                <>
                  <div className="result-item">
                    <label>{isfr ? 'Remboursement Mensuel' : 'قداش تخلّص كل شهر'}</label>
                    <strong className="highlight">{simulationService.formatCurrency(result.mensualiteEstimee, i18n.language)}</strong>
                  </div>

                  <div className="result-item">
                    <label>{isfr ? 'Financement sollicité' : 'المبلغ اللي باش نمدّوه'}</label>
                    <strong>{simulationService.formatCurrency(result.montantFinance, i18n.language)}</strong>
                  </div>

                  <div className="result-item">
                    <label>{isfr ? "Frais d'étude de dossier" : 'مصاريف دراسة الملف'}</label>
                    <strong>{simulationService.formatCurrency(result.fraisEtudeDossier, i18n.language)}</strong>
                  </div>

                  <div className="result-item">
                    <label>{isfr ? "Taux d'endettement mensuel" : 'نسبة التداين الشهري'}</label>
                    <strong>
                      {result.tauxEndettement?.toFixed(2)}% 
                      <span className={`scoring-${result.scoring?.toLowerCase()}`} style={{ marginLeft: '10px' }}>
                        ({result.scoring})
                      </span>
                    </strong>
                  </div>
                </>
              ) : (
                // CASE 2 RESULT DISPLAY — mode capacité de remboursement
                <>
                  {/* Texte introductif pédagogique */}
                  <div style={{ gridColumn: '1 / -1', background: '#f0f7ff', border: '1px solid #b3d4f5', borderRadius: 6, padding: '10px 14px', marginBottom: 4, fontSize: '0.9rem', color: '#1a4a7a', lineHeight: 1.5 }}>
                    {isfr
                      ? "Sur la base de votre apport, de votre capacité de remboursement et de la règle des 20%, voici une estimation du prix maximum du véhicule que vous pouvez rechercher ainsi que du financement possible par la banque."
                      : "بناءً على مساهمتك وقدرتك على السداد وقاعدة 20%، إليك تقديراً للسعر الأقصى للسيارة التي يمكنك البحث عنها والتمويل الممكن من البنك."}
                  </div>

                  <div className="result-item">
                    <label>{isfr ? 'Apport fourni' : 'المساهمة الذاتية المقدمة'}</label>
                    <strong>{simulationService.formatCurrency(formData.apport ? parseFloat(formData.apport) : 0, i18n.language)}</strong>
                  </div>

                  <div className="result-item">
                    <label>{isfr ? 'Capacité de remboursement (40% du revenu)' : 'قدرة السداد (40% من الدخل)'}</label>
                    <strong className="highlight">
                      {simulationService.formatCurrency(
                        formData.revenuBrut ? parseFloat(formData.revenuBrut) * 0.4 : 0,
                        i18n.language
                      )}
                      <span style={{ fontSize: '0.8rem', fontWeight: 400, marginLeft: 6, color: '#666' }}>
                        {isfr ? '/ mois' : '/ شهر'}
                      </span>
                    </strong>
                  </div>

                  <div className="result-item">
                    <label>{isfr ? 'Mensualité maximale supportable' : 'القسط الشهري الأقصى المحتمل'}</label>
                    <strong>{simulationService.formatCurrency(result.mensualiteEstimee, i18n.language)}</strong>
                  </div>

                  <div className="result-item">
                    <label>{isfr ? "Prix maximum estimé du véhicule" : 'السعر الأقصى المقدر للسيارة'}</label>
                    <strong className="highlight">{simulationService.formatCurrency(result.totalPrixAcquisition, i18n.language)}</strong>
                  </div>

                  <div className="result-item">
                    <label>{isfr ? 'Montant maximum finançable par la banque' : 'المبلغ الأقصى القابل للتمويل من البنك'}</label>
                    <strong>{simulationService.formatCurrency(result.montantFinance, i18n.language)}</strong>
                  </div>

                  <div className="result-item">
                    <label>{isfr ? "Taux d'endettement" : 'نسبة التداين'}</label>
                    <strong>{result.tauxEndettement?.toFixed(2)}%</strong>
                  </div>
                </>
              )}

            </div>

            {/* SCORING SECTION */}
            {result.scoring && (
              <div className="scoring-section" style={{ marginTop: '2rem', padding: '1.5rem', backgroundColor: result.eligible ? '#f0f7f1' : '#fff8e1', borderRadius: '8px', border: `2px solid ${result.eligible ? '#34c247ff' : '#ffca28'}` }}>
                <div style={{ display: 'flex', alignItems: 'center', gap: '1rem', marginBottom: '0.5rem' }}>
                  <span style={{ fontSize: '2rem' }}>
                    {result.scoring === 'EXCELLENT' ? '🌟' : 
                     result.scoring === 'BON' ? '✅' : 
                     result.scoring === 'MOYEN' ? '⚠️' : '⚠️'}
                  </span>
                  <div>
                    {modeParam === 'capacite' ? (
                      // Mode capacité — affichage pédagogique, pas de verdict d'éligibilité
                      <>
                        <h3 style={{ margin: '0', color: result.eligible ? '#2da83d' : '#7a5c00' }}>
                          {result.eligible
                            ? (isfr ? '✅ Estimation favorable' : '✅ تقدير إيجابي')
                            : (isfr ? '⚠️ Estimation à ajuster' : '⚠️ التقدير يحتاج إلى تعديل')}
                        </h3>
                        <p style={{ margin: '0.5rem 0 0 0', fontSize: '0.95rem', color: '#555', lineHeight: 1.5 }}>
                          {result.eligible
                            ? (isfr
                                ? "Ces résultats sont une estimation. Le prix maximum du véhicule et le financement possible sont calculés selon votre apport et votre capacité de remboursement."
                                : "هذه النتائج تقديرية. السعر الأقصى للسيارة والتمويل الممكن محسوبان وفق مساهمتك وقدرتك على السداد.")
                            : (isfr
                                ? "⚠️ Avec les informations saisies, le prix estimé du véhicule est limité par votre capacité de remboursement. Vous pouvez augmenter l'apport, allonger la durée ou réduire la mensualité souhaitée."
                                : "⚠️ بناءً على المعلومات المدخلة، السعر المقدر للسيارة محدود بقدرتك على السداد. يمكنك زيادة المساهمة أو إطالة المدة أو تقليل القسط المطلوب.")}
                        </p>
                      </>
                    ) : (
                      // Mode prix — verdict d'éligibilité normal
                      <>
                        <h3 style={{ margin: '0', color: result.eligible ? '#2da83d' : '#856404' }}>
                          {result.eligible
                            ? (isfr ? '✅ Profil éligible (estimation)' : '✅ ملف مؤهل (تقدير)')
                            : (isfr ? '⚠️ Capacité de remboursement insuffisante' : '⚠️ قدرة السداد غير كافية')}
                        </h3>
                        <p style={{ margin: '0.5rem 0 0 0', fontSize: '1rem', color: result.eligible ? '#28a745' : '#856404' }}>
                          {result.eligible
                            ? (isfr
                                ? 'Selon les informations saisies, votre profil correspond aux critères de financement.'
                                : 'وفقاً للمعلومات المدخلة، ملفك يستوفي معايير التمويل.')
                            : (isfr
                                ? "Selon les informations saisies, la mensualité calculée dépasse votre capacité de remboursement. Essayez d'augmenter l'apport ou de réduire la durée."
                                : 'وفقاً للمعلومات المدخلة، القسط الشهري المحسوب يتجاوز قدرتك على السداد. حاول زيادة المساهمة أو تقليل المدة.')}
                        </p>
                      </>
                    )}
                  </div>
                </div>
                {result.messageExplicatif && (
                  <p style={{ margin: '0.75rem 0 0 0', fontSize: '0.9rem', color: '#495057', lineHeight: '1.5', borderTop: '1px solid #dee2e6', paddingTop: '0.75rem' }}>
                    {result.messageExplicatif}
                  </p>
                )}
              </div>
            )}

            {requiredDocuments.length > 0 && (
              <div className="documents-section">
                <h3 style={{ color: '#2da83d', marginBottom: '1rem', marginTop: '0' }}>
                  {isfr ? '📄 Documents nécessaires' : '📄 الوثائق المطلوبة'}
                </h3>
                <ul style={{ listStyle: 'none', padding: 0, margin: 0 }}>
                  {requiredDocuments.map((doc) => (
                    <li key={doc.idTypeDoc} style={{
                      display: 'flex',
                      alignItems: 'center',
                      gap: '0.6rem',
                      padding: '0.45rem 0',
                      borderBottom: '1px solid #f0f0f0',
                      fontSize: '0.95rem'
                    }}>
                      <span style={{ fontSize: '1rem', flexShrink: 0 }}>📄</span>
                      <span style={{ flex: 1 }}>{doc.nomDocument}</span>
                      {doc.obligatoire && (
                        <span style={{
                          fontSize: '0.72rem',
                          fontWeight: 600,
                          padding: '2px 8px',
                          borderRadius: 10,
                          background: '#e8f5e9',
                          color: '#2e7d32',
                          border: '1px solid #a5d6a7',
                          flexShrink: 0
                        }}>
                          {isfr ? 'Obligatoire' : 'إجباري'}
                        </span>
                      )}
                    </li>
                  ))}
                </ul>
              </div>
            )}

            <div style={{ display: 'flex', flexDirection: 'column', gap: '1rem', marginTop: '2rem' }}>
              <button onClick={handleReset} className="submit-btn" style={{ width: '100%' }}>
                {isfr ? 'Nouvelle Simulation' : 'محاكاة جديدة'}
              </button>
              <button onClick={handleAjoutDemande} className="submit-btn" style={{ width: '100%', backgroundColor: '#A0D649' }}>
                {isfr ? 'Ajouter une demande' : 'إضافة طلب'}
              </button>
            </div>
          </div>
        )}
      </div>
    </div>
  );
};

export default Simulation;
