import axios from 'axios';
import { API_BASE_URL } from '../utils/constants';

/**
 * Get auth header with JWT token
 */
const getAuthHeader = () => {
  const token = localStorage.getItem('token');
  return token ? { Authorization: `Bearer ${token}` } : {};
};

/**
 * Simulation Service
 * Connects the frontend simulation form to the backend API
 */
class SimulationService {
  
  /**
   * Format currency value
   * @param {number} value - Value to format
   * @param {string} lang - Language code
   * @returns {string} - Formatted currency
   */
  formatCurrency(value, lang = 'fr') {
    return new Intl.NumberFormat(lang === 'ar' ? 'ar-TN' : 'fr-FR', {
      style: 'currency',
      currency: 'TND',
      minimumFractionDigits: 0,
      maximumFractionDigits: 2
    }).format(value);
  }

  /**
   * Send simulation data to backend endpoint
   * @param {Object} simulationData - SimulationRequestDTO equivalent
   * @returns {Promise<Object>} - SimulationResponseDTO from backend
   */
  async simulateFinancement(simulationData) {
    try {
      const response = await axios.post(`${API_BASE_URL}/demandes/simulate`, simulationData, {
        headers: getAuthHeader()
      });
      return response.data;
    } catch (error) {
      console.error('Error sending simulation to backend:', error);
      throw error;
    }
  }

  /**
   * Get required documents based on client profile
   * @param {Object} params - Client profile parameters
   * @returns {Promise<Array>} - List of required document types
   */
  async getRequiredDocuments(params) {
    try {
      const response = await axios.get(`${API_BASE_URL}/documents/type-documents/required`, {
        params,
        headers: getAuthHeader()
      });
      return response.data;
    } catch (error) {
      console.error('Error fetching required documents:', error);
      throw error;
    }
  }
}

export default new SimulationService();
