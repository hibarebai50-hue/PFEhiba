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
 * Demande Service
 * Handles demande creation and document management
 */
class DemandeService {
  
  /**
   * Create a new demande
   * @param {Object} demandeData - CreateDemandeRequestDTO
   * @returns {Promise<Object>} - DemandeResponseDTO
   */
  async createDemande(demandeData) {
    try {
      const response = await axios.post(`${API_BASE_URL}/demandes`, demandeData, {
        headers: getAuthHeader()
      });
      return response.data;
    } catch (error) {
      console.error('Error creating demande:', error);
      throw error;
    }
  }

  /**
   * Upload a document
   * @param {Object} documentData - DocumentUploadDTO
   * @returns {Promise<Object>} - DocumentResponseDTO
   */
  async uploadDocument(documentData) {
    try {
      const response = await axios.post(`${API_BASE_URL}/documents/upload`, documentData, {
        headers: getAuthHeader()
      });
      return response.data;
    } catch (error) {
      console.error('Error uploading document:', error);
      throw error;
    }
  }

  /**
   * Upload a document with file (multipart/form-data)
   * @param {FormData} formData - FormData with file and metadata
   * @returns {Promise<Object>} - DocumentResponseDTO
   */
  async uploadDocumentWithFile(formData) {
    try {
      const response = await axios.post(`${API_BASE_URL}/documents/upload-file`, formData, {
        headers: {
          ...getAuthHeader()
          // NOTE: Don't set 'Content-Type' manually for multipart/form-data
          // Axios will automatically set it with the correct boundary
        }
      });
      return response.data;
    } catch (error) {
      console.error('Error uploading document with file:', error);
      // Extract detailed error message from backend response
      const errorMessage = error.response?.data?.message || error.message;
      console.error('Backend error details:', error.response?.data);
      throw error;
    }
  }

  /**
   * Delete a document
   * @param {Long} documentId 
   * @returns {Promise<Object>}
   */
  async deleteDocument(documentId) {
    try {
      const response = await axios.delete(`${API_BASE_URL}/documents/${documentId}`, {
        headers: getAuthHeader()
      });
      return response.data;
    } catch (error) {
      console.error('Error deleting document:', error);
      throw error;
    }
  }

  /**
   * Get documents by demande ID
   * @param {Long} demandeId 
   * @returns {Promise<Array>} - List of DocumentResponseDTO
   */
  async getDocumentsByDemande(demandeId) {
    try {
      const response = await axios.get(`${API_BASE_URL}/documents/demande/${demandeId}`, {
        headers: getAuthHeader()
      });
      return response.data;
    } catch (error) {
      console.error('Error fetching documents:', error);
      throw error;
    }
  }

  /**
   * Confirm a demande (change status from BROUILLON to EN_ATTENTE_DOCUMENTS)
   * @param {Long} demandeId 
   * @returns {Promise<Object>}
   */
  async confirmDemande(demandeId) {
    try {
      const response = await axios.put(`${API_BASE_URL}/demandes/${demandeId}/confirm`, null, {
        headers: getAuthHeader()
      });
      return response.data;
    } catch (error) {
      console.error('Error confirming demande:', error);
      throw error;
    }
  }

  /**
   * Check document completeness
   * @param {Long} demandeId 
   * @returns {Promise<Object>}
   */
  async checkDocumentCompleteness(demandeId) {
    try {
      const response = await axios.get(`${API_BASE_URL}/documents/check-completeness/${demandeId}`, {
        headers: getAuthHeader()
      });
      return response.data;
    } catch (error) {
      console.error('Error checking document completeness:', error);
      throw error;
    }
  }

  /**
   * Get all demandes for the current client
   * @returns {Promise<Array>} - List of DemandeResponseDTO
   */
  async getClientDemandes() {
    try {
      const response = await axios.get(`${API_BASE_URL}/demandes/my-demandes`, {
        headers: getAuthHeader()
      });
      return response.data;
    } catch (error) {
      console.error('Error fetching client demandes:', error);
      throw error;
    }
  }

  /**
   * Submit a complete demande with all documents metadata in a single atomic call.
   * Sends JSON (not multipart) — same auth pattern as all other methods.
   *
   * @param {Object} payload - { demandeData, documents: [{typeDocumentId, fileName}] }
   * @returns {Promise<Object>} - { success, idDemande, statut, message }
   */
  async submitDemande(payload) {
    const response = await axios.post(`${API_BASE_URL}/demandes/submit`, payload, {
      headers: getAuthHeader()
    });
    return response.data;
  }

  /**
   * Delete a demande (only if BROUILLON or EN_ATTENTE_DOCUMENTS)
   * @param {Long} demandeId
   * @returns {Promise<Object>}
   */
  async deleteDemande(demandeId) {
    try {
      const response = await axios.delete(`${API_BASE_URL}/demandes/${demandeId}`, {
        headers: getAuthHeader()
      });
      return response.data;
    } catch (error) {
      console.error('Error deleting demande:', error);
      throw error;
    }
  }
}

export default new DemandeService();
