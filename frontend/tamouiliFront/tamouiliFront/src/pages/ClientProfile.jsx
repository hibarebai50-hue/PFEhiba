import React, { useState, useEffect } from 'react';
import { useNavigate } from 'react-router-dom';
import { useTranslation } from 'react-i18next';
import { useAuth } from '../context/AuthContext';
import clientService from '../services/clientService';
import Header from '../components/Header.jsx';
import Sidebar from '../components/Sidebar.jsx';
import Footer from '../components/Footer.jsx';
import './ClientProfile.css';

const ClientProfile = () => {
  const navigate = useNavigate();
  const { i18n } = useTranslation();
  const { isAuthenticated } = useAuth();
  const isFr = i18n.language === 'fr';

  const [isSidebarOpen, setIsSidebarOpen] = useState(false);
  const [profile, setProfile] = useState(null);
  const [loading, setLoading] = useState(true);
  const [saving, setSaving] = useState(false);
  const [error, setError] = useState('');
  const [success, setSuccess] = useState('');
  const [editMode, setEditMode] = useState(false);

  const [form, setForm] = useState({
    telephone: '',
    adresse: '',
    dateNaissance: '',
    cin: '',
    statutProfessionnel: '',
    secteurTravail: '',
  });

  useEffect(() => {
    if (!isAuthenticated) {
      navigate('/login', { state: { from: '/client/profile' } });
      return;
    }
    fetchProfile();
  }, [isAuthenticated]);

  const fetchProfile = async () => {
    try {
      setLoading(true);
      const data = await clientService.getProfile();
      setProfile(data);
      setForm({
        telephone:           data.telephone           || '',
        adresse:             data.adresse             || '',
        dateNaissance:       data.dateNaissance       || '',
        cin:                 data.cin                 || '',
        statutProfessionnel: data.statutProfessionnel || '',
        secteurTravail:      data.secteurTravail      || '',
      });
    } catch (err) {
      setError(isFr ? 'Erreur lors du chargement du profil.' : 'خطأ أثناء تحميل الملف الشخصي.');
    } finally {
      setLoading(false);
    }
  };

  const handleChange = (e) => {
    const { name, value } = e.target;
    // CIN: digits only, max 8
    if (name === 'cin') {
      setForm(prev => ({ ...prev, cin: value.replace(/\D/g, '').slice(0, 8) }));
      return;
    }
    setForm(prev => ({ ...prev, [name]: value }));
  };

  const handleSave = async (e) => {
    e.preventDefault();
    setError('');
    setSuccess('');

    // Client-side CIN validation
    if (form.cin && !/^\d{8}$/.test(form.cin)) {
      setError(isFr ? 'Le CIN doit contenir exactement 8 chiffres.' : 'رقم بطاقة الهوية يجب أن يحتوي على 8 أرقام.');
      return;
    }

    setSaving(true);
    try {
      const payload = {
        telephone:           form.telephone           || null,
        adresse:             form.adresse             || null,
        dateNaissance:       form.dateNaissance       || null,
        cin:                 form.cin                 || null,
        statutProfessionnel: form.statutProfessionnel || null,
        secteurTravail:      form.secteurTravail      || null,
      };

      const res = await clientService.updateProfile(payload);
      if (res.success) {
        setProfile(res.profile);
        setSuccess(isFr ? 'Profil mis à jour avec succès !' : 'تم تحديث الملف الشخصي بنجاح!');
        setEditMode(false);
      } else {
        setError(res.message || (isFr ? 'Erreur lors de la mise à jour.' : 'خطأ أثناء التحديث.'));
      }
    } catch (err) {
      const msg = err.response?.data?.message || (isFr ? 'Erreur serveur.' : 'خطأ في الخادم.');
      setError(msg);
    } finally {
      setSaving(false);
    }
  };

  const labelStatut = (v) => {
    if (!v) return '—';
    return v === 'GERANT' ? (isFr ? 'Gérant' : 'مسير') : (isFr ? 'Non gérant' : 'غير مسير');
  };

  const labelSecteur = (v) => {
    if (!v) return '—';
    return v === 'PRIVE' ? (isFr ? 'Privé' : 'خاص') : (isFr ? 'Public' : 'عمومي');
  };

  return (
    <div className={`profile-page ${i18n.language === 'ar' ? 'rtl' : ''}`}>
      <Header onMenuClick={() => setIsSidebarOpen(true)} isRTL={i18n.language === 'ar'} />
      <Sidebar isOpen={isSidebarOpen} onClose={() => setIsSidebarOpen(false)} />

      <main className="profile-main">
        <div className="profile-container">

          <div className="profile-header">
            <button className="btn-back" onClick={() => navigate('/dashboard-client')}>
              ← {isFr ? 'Retour' : 'رجوع'}
            </button>
            <h1>{isFr ? 'Mon Profil' : 'ملفي الشخصي'}</h1>
          </div>

          {error   && <div className="alert alert-error">{error}</div>}
          {success && <div className="alert alert-success">{success}</div>}

          {loading ? (
            <div className="profile-loading">
              <div className="spinner" />
              <p>{isFr ? 'Chargement...' : 'جاري التحميل...'}</p>
            </div>
          ) : (
            <div className="profile-card">

              {/* ── Read-only header info ── */}
              <div className="profile-section">
                <h2>{isFr ? 'Informations personnelles' : 'المعلومات الشخصية'}</h2>
                <div className="info-grid">
                  <div className="info-item">
                    <span className="info-label">{isFr ? 'Nom' : 'اللقب'}</span>
                    <span className="info-value">{profile?.nom}</span>
                  </div>
                  <div className="info-item">
                    <span className="info-label">{isFr ? 'Prénom' : 'الاسم'}</span>
                    <span className="info-value">{profile?.prenom}</span>
                  </div>
                  <div className="info-item">
                    <span className="info-label">{isFr ? 'Email' : 'البريد الإلكتروني'}</span>
                    <span className="info-value">{profile?.email}</span>
                  </div>
                </div>
              </div>

              {/* ── Editable section ── */}
              {!editMode ? (
                <div className="profile-section">
                  <div className="section-header">
                    <h2>{isFr ? 'Coordonnées & Profil' : 'بيانات الاتصال والملف'}</h2>
                    <button className="btn-edit" onClick={() => setEditMode(true)}>
                      ✏️ {isFr ? 'Modifier' : 'تعديل'}
                    </button>
                  </div>
                  <div className="info-grid">
                    <div className="info-item">
                      <span className="info-label">{isFr ? 'Téléphone' : 'الهاتف'}</span>
                      <span className="info-value">{profile?.telephone || '—'}</span>
                    </div>
                    <div className="info-item">
                      <span className="info-label">{isFr ? 'Date de naissance' : 'تاريخ الميلاد'}</span>
                      <span className="info-value">{profile?.dateNaissance || '—'}</span>
                    </div>
                    <div className="info-item">
                      <span className="info-label">{isFr ? 'Adresse' : 'العنوان'}</span>
                      <span className="info-value">{profile?.adresse || '—'}</span>
                    </div>
                    <div className="info-item">
                      <span className="info-label">{isFr ? 'CIN' : 'رقم بطاقة الهوية'}</span>
                      <span className="info-value">{profile?.cin || '—'}</span>
                    </div>
                    <div className="info-item">
                      <span className="info-label">{isFr ? 'Statut professionnel' : 'الوضع المهني'}</span>
                      <span className="info-value">{labelStatut(profile?.statutProfessionnel)}</span>
                    </div>
                    <div className="info-item">
                      <span className="info-label">{isFr ? 'Secteur de travail' : 'قطاع العمل'}</span>
                      <span className="info-value">{labelSecteur(profile?.secteurTravail)}</span>
                    </div>
                  </div>
                </div>
              ) : (
                <form className="profile-form" onSubmit={handleSave}>
                  <div className="profile-section">
                    <div className="section-header">
                      <h2>{isFr ? 'Modifier le profil' : 'تعديل الملف الشخصي'}</h2>
                    </div>

                    <div className="form-grid">
                      <div className="form-group">
                        <label>{isFr ? 'Téléphone' : 'الهاتف'}</label>
                        <input
                          type="tel"
                          name="telephone"
                          value={form.telephone}
                          onChange={handleChange}
                          placeholder={isFr ? 'Ex: +21612345678' : 'مثال: +21612345678'}
                        />
                      </div>

                      <div className="form-group">
                        <label>{isFr ? 'Date de naissance' : 'تاريخ الميلاد'}</label>
                        <input
                          type="date"
                          name="dateNaissance"
                          value={form.dateNaissance}
                          onChange={handleChange}
                        />
                      </div>

                      <div className="form-group full-width">
                        <label>{isFr ? 'Adresse' : 'العنوان'}</label>
                        <textarea
                          name="adresse"
                          value={form.adresse}
                          onChange={handleChange}
                          rows={2}
                          placeholder={isFr ? 'Votre adresse complète' : 'عنوانك الكامل'}
                        />
                      </div>

                      <div className="form-group">
                        <label>{isFr ? 'CIN (8 chiffres)' : 'رقم بطاقة الهوية (8 أرقام)'}</label>
                        <input
                          type="text"
                          name="cin"
                          value={form.cin}
                          onChange={handleChange}
                          maxLength={8}
                          placeholder="12345678"
                        />
                      </div>

                      <div className="form-group">
                        <label>{isFr ? 'Statut professionnel' : 'الوضع المهني'}</label>
                        <select name="statutProfessionnel" value={form.statutProfessionnel} onChange={handleChange}>
                          <option value="">{isFr ? 'Sélectionnez...' : 'اختر...'}</option>
                          <option value="GERANT">{isFr ? 'Gérant' : 'مسير'}</option>
                          <option value="NON_GERANT">{isFr ? 'Non gérant' : 'غير مسير'}</option>
                        </select>
                      </div>

                      <div className="form-group">
                        <label>{isFr ? 'Secteur de travail' : 'قطاع العمل'}</label>
                        <select name="secteurTravail" value={form.secteurTravail} onChange={handleChange}>
                          <option value="">{isFr ? 'Sélectionnez...' : 'اختر...'}</option>
                          <option value="PRIVE">{isFr ? 'Privé' : 'خاص'}</option>
                          <option value="PUBLIC">{isFr ? 'Public' : 'عمومي'}</option>
                        </select>
                      </div>
                    </div>

                    <div className="form-actions">
                      <button type="submit" className="btn-save" disabled={saving}>
                        {saving
                          ? (isFr ? 'Enregistrement...' : 'جاري الحفظ...')
                          : (isFr ? '✓ Enregistrer' : '✓ حفظ')}
                      </button>
                      <button
                        type="button"
                        className="btn-cancel"
                        onClick={() => { setEditMode(false); setError(''); }}
                      >
                        {isFr ? 'Annuler' : 'إلغاء'}
                      </button>
                    </div>
                  </div>
                </form>
              )}
            </div>
          )}
        </div>
      </main>

      <Footer />
    </div>
  );
};

export default ClientProfile;
