import axios from 'axios';

const API_BASE_URL = 'http://localhost:8080/api';

const apiClient = axios.create({
  baseURL: API_BASE_URL,
  headers: { 'Content-Type': 'application/json' },
});

// Attach JWT on every request
apiClient.interceptors.request.use((config) => {
  const token = localStorage.getItem('token');
  if (token) config.headers.Authorization = `Bearer ${token}`;
  return config;
});

const clientService = {
  /**
   * GET /api/client/profile
   * Returns the authenticated client's profile.
   */
  async getProfile() {
    const res = await apiClient.get('/client/profile');
    return res.data;
  },

  /**
   * PUT /api/client/profile
   * Updates allowed profile fields.
   * @param {Object} data - { telephone, adresse, dateNaissance, cin, statutProfessionnel, secteurTravail }
   */
  async updateProfile(data) {
    const res = await apiClient.put('/client/profile', data);
    return res.data;
  },
};

export default clientService;
