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
   * Fetch required document types filtered by client profile.
   * Calls /api/documents/type-documents/required with profile params.
   * This is the correct endpoint to use in the demande workflow —
   * it returns only the documents relevant to this specific client.
   *
   * @param {Object} profil - { isGerant, secteur, typeVehicule, mensualiteAutresFinancements }
   * @returns {Promise<Array>} - Filtered list of TypeDocumentDTO
   */
  async getRequiredDocuments(profil = {}) {
    const {
      isGerant = false,
      secteur = 'PRIVE',
      typeVehicule = 'VOITURE_NEUVE',
      mensualiteAutresFinancements = 0
    } = profil;

    const response = await axios.get(
      `${API_BASE_URL}/documents/type-documents/required`,
      {
        params: { isGerant, secteur, typeVehicule, mensualiteAutresFinancements },
        headers: getAuthHeader()
      }
    );
    return response.data;
  }

  /**
   * Fetch all document types from database (unfiltered).
   * Use getRequiredDocuments() in the demande workflow instead.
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
   * Group document types by category.
   * Works with both getTypeDocuments() and getRequiredDocuments() output.
   * When called after getRequiredDocuments(), the list is already filtered —
   * no additional profile-based filtering is needed here.
   *
   * @param {Array} typeDocuments - Flat list from backend
   * @param {String} vehicleType - 'VOITURE_NEUVE' or 'VOITURE_OCCASION'
   * @returns {Array} - Grouped by category
   */
  groupByCategory(typeDocuments, vehicleType = 'VOITURE_NEUVE') {
    if (!typeDocuments || typeDocuments.length === 0) {
      return [];
    }

    const transformedDocs = typeDocuments
      .filter(doc => {
        // Filtre uniquement sur le type de véhicule pour les catégories véhicule.
        // Les documents de profil (gérant, secteur, endettement) sont déjà filtrés
        // par le backend via /type-documents/required — ne pas les filtrer ici.
        if (doc.categorie === 'VEHICULE_NEUF') {
          return vehicleType === 'VOITURE_NEUVE';
        }
        if (doc.categorie === 'VEHICULE_OCCASION') {
          return vehicleType === 'VOITURE_OCCASION';
        }
        return true;
      })
      .map(doc => ({
        id: doc.idTypeDoc,
        name: doc.nomDocument,
        required: doc.obligatoire,
        remarque: doc.remarque,
        validite: doc.validiteMois,
        categorie: doc.categorie,
        profilRequis: doc.profilRequis || null,  // annotation contextuelle du backend
        template: doc.nomDocument === 'Demande de financement signée'
      }));

    const grouped = {};
    transformedDocs.forEach(doc => {
      const categoryLabel = doc.categorie;
      if (!grouped[categoryLabel]) {
        grouped[categoryLabel] = [];
      }
      grouped[categoryLabel].push(doc);
    });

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
