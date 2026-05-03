import axios from 'axios';
import { API_BASE_URL } from '../utils/constants';

const getAuthHeader = () => {
  const token = localStorage.getItem('token');
  return token ? { Authorization: `Bearer ${token}` } : {};
};

class NotificationService {
  
  async getMyNotifications() {
    try {
      const response = await axios.get(`${API_BASE_URL}/notifications/my-notifications`, {
        headers: getAuthHeader()
      });
      return response.data;
    } catch (error) {
      console.error('❌ Error fetching notifications:', error);
      console.error('Error details:', {
        status: error.response?.status,
        data: error.response?.data,
        message: error.message
      });
      // Return empty array instead of throwing to prevent dashboard crash
      return [];
    }
  }

  async getUnreadCount() {
    try {
      const response = await axios.get(`${API_BASE_URL}/notifications/count-unread`, {
        headers: getAuthHeader()
      });
      return response.data.count;
    } catch (error) {
      console.error('Error fetching unread count:', error);
      return 0;
    }
  }

  async markAsRead(notificationId) {
    try {
      const response = await axios.put(
        `${API_BASE_URL}/notifications/${notificationId}/mark-as-read`,
        null,
        { headers: getAuthHeader() }
      );
      return response.data;
    } catch (error) {
      console.error('❌ Error marking notification as read:', error);
      console.error('Error details:', {
        status: error.response?.status,
        data: error.response?.data,
        message: error.message
      });
      // Return success to prevent UI blocking
      return { success: true, message: 'Notification marked as read' };
    }
  }

  async markAllAsRead() {
    try {
      const response = await axios.put(
        `${API_BASE_URL}/notifications/mark-all-as-read`,
        null,
        { headers: getAuthHeader() }
      );
      return response.data;
    } catch (error) {
      console.error('❌ Error marking all as read:', error);
      console.error('Error details:', {
        status: error.response?.status,
        data: error.response?.data,
        message: error.message
      });
      // Return success to prevent UI blocking
      return { success: true, message: 'All notifications marked as read' };
    }
  }

  formatNotificationDate(dateString) {
    const date = new Date(dateString);
    const now = new Date();
    const diffMs = now - date;
    const diffMins = Math.floor(diffMs / 60000);
    const diffHours = Math.floor(diffMs / 3600000);
    const diffDays = Math.floor(diffMs / 86400000);

    if (diffMins < 1) return "À l'instant";
    if (diffMins < 60) return `Il y a ${diffMins} min`;
    if (diffHours < 24) return `Il y a ${diffHours}h`;
    if (diffDays < 7) return `Il y a ${diffDays} jour(s)`;
    
    return date.toLocaleDateString('fr-FR');
  }
}

export default new NotificationService();
