import axios from 'axios';
import { API_BASE_URL } from '../utils/constants';

const getAuthHeader = () => {
  const token = localStorage.getItem('token');
  return token ? { Authorization: `Bearer ${token}` } : {};
};

const api = axios.create({ baseURL: API_BASE_URL });
api.interceptors.request.use((config) => {
  const token = localStorage.getItem('token');
  if (token) config.headers.Authorization = `Bearer ${token}`;
  return config;
});

const financementService = {
  // --- Client ---
  getMyFinancement: () =>
    api.get('/client/financements/my-financement'),

  declarerPaiement: (id, echeanceId) =>
    api.put(`/client/financements/${id}/echeanciers/${echeanceId}/declarer`),

  demanderRecu: (id, echeanceId) =>
    api.post(`/client/financements/${id}/echeanciers/${echeanceId}/demander-recu`),

  downloadRecuClient: (id, echeanceId) =>
    api.get(`/client/financements/${id}/echeanciers/${echeanceId}/recu`, { responseType: 'blob' }),

  // --- Employé ---
  getFinancementEmploye: (demandeId) =>
    api.get(`/employe/financements/${demandeId}`),

  confirmerPaiement: (id, echeanceId) =>
    api.put(`/employe/financements/${id}/echeanciers/${echeanceId}/confirmer`),

  uploadRecu: (id, echeanceId, formData) =>
    api.post(`/employe/financements/${id}/echeanciers/${echeanceId}/recu`, formData, {
      headers: { 'Content-Type': 'multipart/form-data' },
    }),

  downloadRecuEmploye: (id, echeanceId) =>
    api.get(`/employe/financements/${id}/echeanciers/${echeanceId}/recu`, { responseType: 'blob' }),

  checkRetards: () =>
    api.post('/employe/financements/check-retards'),

  // Initialiser un nouveau financement pour une demande acceptée
  initFinancement: (demandeId, data) =>
    api.post(`/employe/financements/${demandeId}`, data),
};

export default financementService;
