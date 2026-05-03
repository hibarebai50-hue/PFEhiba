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
 * TypeDocument Service
 * Handles fetching document types from backend
 */
class TypeDocumentService {
  
  /**
   * Fetch all document types from database
   * @returns {Promise<Array>} - List of TypeDocumentDTO
   */
  async getTypeDocuments() {
    try {
      const response = await axios.get(
        `${API_BASE_URL}/documents/type-documents`,
        {
          headers: getAuthHeader()
        }
      );
      return response.data;
    } catch (error) {
      console.error('Error fetching type documents:', error);
      throw error;
    }
  }

  /**
   * Group document types by category
   * @param {Array} typeDocuments - Flat list from backend
   * @param {String} vehicleType - 'VOITURE_NEUVE' or 'VOITURE_OCCASION'
   * @returns {Array} - Grouped by category
   */
  groupByCategory(typeDocuments, vehicleType = 'VOITURE_NEUVE') {
    if (!typeDocuments || typeDocuments.length === 0) {
      return [];
    }

    // Filter and transform documents
    const transformedDocs = typeDocuments
      .filter(doc => {
        // Filter vehicle documents based on type
        if (doc.categorie === 'VEHICULE_NEUF') {
          // Only show VEHICULE_NEUF documents for VOITURE_NEUVE
          return vehicleType === 'VOITURE_NEUVE';
        }
        
        if (doc.categorie === 'VEHICULE_OCCASION') {
          // Only show VEHICULE_OCCASION documents for VOITURE_OCCASION
          return vehicleType === 'VOITURE_OCCASION';
        }
        
        // Show all other categories (ADMINISTRATIF, FINANCIER, REVENUS_LOCATIFS)
        return true;
      })
      .map(doc => ({
        id: doc.idTypeDoc,
        name: doc.nomDocument,
        required: doc.obligatoire,
        remarque: doc.remarque,
        validite: doc.validiteMois,
        categorie: doc.categorie,
        template: doc.nomDocument === 'Demande de financement signée' // Mark as template document
      }));

    // Group by category
    const grouped = {};
    
    transformedDocs.forEach(doc => {
      // Category is already correct from backend (DOSSIER_ADMINISTRATIF, DOSSIER_FINANCIER, etc.)
      const categoryLabel = doc.categorie;

      if (!grouped[categoryLabel]) {
        grouped[categoryLabel] = [];
      }

      grouped[categoryLabel].push(doc);
    });

    // Convert to array format
    return Object.keys(grouped).map(category => ({
      category,
      documents: grouped[category]
    }));
  }

  /**
   * Get category label for display (translated)
   * @param {String} category - Category key
   * @param {Boolean} isFrench - Language flag
   * @param {String} vehicleType - Vehicle type for vehicle category
   * @returns {String} - Translated label
   */
  getCategoryLabel(category, isFrench, vehicleType = 'VOITURE_NEUVE') {
    const labels = {
      'DOSSIER_ADMINISTRATIF': isFrench ? 'Dossier Administratif' : 'الملف الإداري',
      'DOSSIER_FINANCIER': isFrench ? 'Dossier Financier' : 'الملف المالي',
      'REVENUS_LOCATIFS': isFrench ? 'Revenus locatifs' : 'الدخل العقاري',
      'VEHICULE_NEUF': isFrench ? 'Véhicule neuf' : 'سيارة جديدة',
      'VEHICULE_OCCASION': isFrench ? 'Véhicule occasion' : 'سيارة مستعملة'
    };

    return labels[category] || category;
  }
}

export default new TypeDocumentService();
