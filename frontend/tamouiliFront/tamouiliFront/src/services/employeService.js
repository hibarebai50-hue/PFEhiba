import axios from 'axios';

const API_BASE_URL = 'http://localhost:8080/api';

// Create axios instance with JWT interceptor
const apiClient = axios.create({
  baseURL: API_BASE_URL,
  headers: {
    'Content-Type': 'application/json',
  },
});

// JWT token interceptor
apiClient.interceptors.request.use(
  (config) => {
    const token = localStorage.getItem('token');
    if (token) {
      config.headers.Authorization = `Bearer ${token}`;
    }
    return config;
  },
  (error) => Promise.reject(error)
);

// Error handling interceptor
apiClient.interceptors.response.use(
  (response) => response,
  (error) => {
    if (error.response?.status === 401) {
      console.error('❌ Authentication error - redirecting to login');
      localStorage.removeItem('token');
      localStorage.removeItem('user');
      window.location.href = '/login';
    }
    return Promise.reject(error);
  }
);

class EmployeService {
  
  /**
   * Get all demandes with optional filters
   * @param {Object} filters - { statut, dateFrom, dateTo, montantMin, montantMax, telephone }
   */
  async getDemandes(filters = {}) {
    try {
      console.log('📋 Fetching demandes with filters:', filters);
      
      const params = new URLSearchParams();
      if (filters.statut) params.append('statut', filters.statut);
      if (filters.dateFrom) params.append('dateFrom', filters.dateFrom);
      if (filters.dateTo) params.append('dateTo', filters.dateTo);
      if (filters.montantMin) params.append('montantMin', filters.montantMin);
      if (filters.montantMax) params.append('montantMax', filters.montantMax);
      if (filters.telephone) params.append('telephone', filters.telephone);
      if (filters.cin) params.append('cin', filters.cin);
      
      const queryString = params.toString();
      const url = `/employe/demandes${queryString ? '?' + queryString : ''}`;
      
      const response = await apiClient.get(url);
      console.log('✅ Demandes fetched:', response.data.length);
      return response.data;
    } catch (error) {
      console.error('❌ Error fetching demandes:', error);
      throw error;
    }
  }

  /**
   * Get single demande by ID
   */
  async getDemandeById(id) {
    try {
      console.log('📄 Fetching demande #', id);
      const response = await apiClient.get(`/employe/demandes/${id}`);
      return response.data;
    } catch (error) {
      console.error('❌ Error fetching demande:', error);
      throw error;
    }
  }

  /**
   * Start analysis of a BROUILLON demande
   * Sets ownership and changes statut to EN_ANALYSE
   */
  async startAnalysis(id) {
    try {
      const user = JSON.parse(localStorage.getItem('user') || '{}');
      const employeeId = user.id;
      
      console.log('🔍 Debug - localStorage user:', localStorage.getItem('user'));
      console.log('🔍 Debug - Parsed user object:', user);
      console.log('🔍 Debug - employeeId:', employeeId, 'type:', typeof employeeId);
      
      if (!employeeId) {
        const error = new Error('Employee ID not found in session. Please logout and login again.');
        console.error('❌', error);
        throw error;
      }
      
      console.log('🚀 Starting analysis - Demande:', id, 'Employee:', employeeId);
      
      const requestBody = { employeeId: Number(employeeId) };
      console.log('📦 Request body:', JSON.stringify(requestBody));
      
      const response = await apiClient.put(
        `/employe/demandes/${id}/start-analysis`,
        requestBody
      );
      
      console.log('✅ Analysis started:', response.data);
      return response.data;
    } catch (error) {
      console.error('❌ Error starting analysis:', error);
      console.error('Error details:', {
        status: error.response?.status,
        data: error.response?.data,
        message: error.message
      });
      throw error;
    }
  }

  /**
   * Make decision on a demande
   * @param {number} id - Demande ID
   * @param {string} decision - "ACCEPTEE", "REFUSEE", or "EN_ATTENTE_DOCUMENTS"
   * @param {string} commentaire - Optional comment (required for REFUSEE)
   */
  async takeDecision(id, decision, commentaire = '') {
    try {
      const user = JSON.parse(localStorage.getItem('user') || '{}');
      const employeeId = user.id;
      
      if (!employeeId) {
        throw new Error('Employee ID not found in session');
      }
      
      console.log('⚖️ Making decision - Demande:', id, 'Decision:', decision, 'Employee:', employeeId);
      
      const response = await apiClient.put(
        `/employe/demandes/${id}/decision?employeeId=${employeeId}`,
        { 
          decision,
          commentaire: commentaire || ''
        }
      );
      
      console.log('✅ Decision recorded:', response.data);
      return response.data;
    } catch (error) {
      console.error('❌ Error making decision:', error);
      console.error('Error details:', {
        status: error.response?.status,
        data: error.response?.data,
        message: error.message
      });
      throw error;
    }
  }

  /**
   * Get dashboard stats summary — supports optional period filter
   */
  async getStatsSummary(startDate = null, endDate = null) {
    try {
      const params = {};
      if (startDate) params.startDate = startDate;
      if (endDate)   params.endDate   = endDate;
      const response = await apiClient.get('/employe/stats/summary', { params });
      return response.data;
    } catch (error) {
      console.error('❌ Error fetching stats:', error);
      return { totalDemandes: 0, enAttente: 0, acceptees: 0, refusees: 0, enAnalyse: 0, montantTotalFinance: 0, tauxAcceptation: 0 };
    }
  }

  /**
   * Get my notifications (employeId extracted from JWT server-side)
   */
  async getMyNotifications() {
    try {
      const response = await apiClient.get('/employe/notifications');
      return response.data;
    } catch (error) {
      console.error('❌ Error fetching notifications:', error);
      return [];
    }
  }

  /**
   * Get monthly stats — supports optional period filter
   */
  async getMonthlyStats(startDate = null, endDate = null) {
    try {
      const params = {};
      if (startDate) params.startDate = startDate;
      if (endDate)   params.endDate   = endDate;
      const response = await apiClient.get('/employe/stats/monthly', { params });
      return response.data;
    } catch (error) {
      console.error('❌ Error fetching monthly stats:', error);
      return [];
    }
  }

  /**
   * Get stats by status — supports optional period filter
   */
  async getStatsByStatus(startDate = null, endDate = null) {
    try {
      const params = {};
      if (startDate) params.startDate = startDate;
      if (endDate)   params.endDate   = endDate;
      const response = await apiClient.get('/employe/stats/by-status', { params });
      return response.data;
    } catch (error) {
      console.error('❌ Error fetching stats by status:', error);
      return {};
    }
  }

  /**
   * Get 5 most recent demandes (sorted by date DESC)
   */
  async getRecentDemandes() {
    try {
      const response = await apiClient.get('/employe/stats/recent-demandes');
      return response.data;
    } catch (error) {
      console.error('❌ Error fetching recent demandes:', error);
      return [];
    }
  }

  /**
   * Get all demandes (used in dashboard for recent demandes)
   */
  async getAllDemandes() {
    try {
      const response = await apiClient.get('/employe/demandes');
      return response.data;
    } catch (error) {
      console.error('❌ Error fetching all demandes:', error);
      return [];
    }
  }

  /**
   * Save internal comment on a demande and notify client
   */
  async saveCommentaire(id, commentaire) {
    try {
      const response = await apiClient.put(`/employe/demandes/${id}/commentaire`, { commentaire });
      return response.data;
    } catch (error) {
      console.error('Error saving comment:', error);
      throw error;
    }
  }

  /**
   * Get unread notification count (employeId extracted from JWT server-side)
   */
  async getUnreadCount() {
    try {
      const response = await apiClient.get('/employe/notifications/unread-count');
      return response.data.count || 0;
    } catch (error) {
      console.error('❌ Error fetching unread count:', error);
      return 0;
    }
  }

  /**
   * Mark a notification as read
   */
  async markAsRead(notificationId) {
    try {
      const response = await apiClient.put(`/employe/notifications/${notificationId}/read`);
      return response.data;
    } catch (error) {
      console.error('❌ Error marking notification as read:', error);
      return { success: true };
    }
  }

  /**
   * Mark all notifications as read (employeId extracted from JWT server-side)
   */
  async markAllAsRead() {
    try {
      const response = await apiClient.put('/employe/notifications/read-all');
      return response.data;
    } catch (error) {
      console.error('❌ Error marking all as read:', error);
      return { success: true };
    }
  }
}

export default new EmployeService();
