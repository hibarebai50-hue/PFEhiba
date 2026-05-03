import axios from 'axios';

const API_BASE_URL = 'http://localhost:8080/api';

class AuthService {
  // Login method for both CLIENTS and EMPLOYEES
  async login(email, motDePasse) {
    try {
      const response = await axios.post(`${API_BASE_URL}/auth/login`, {
        email,
        motDePasse
      });
      
      if (response.data.success) {
        // Store tokens and user info
        localStorage.setItem('token', response.data.token);
        localStorage.setItem('refreshToken', response.data.refreshToken);
        localStorage.setItem('user', JSON.stringify({
          id: response.data.clientId,
          email: response.data.email,
          nom: response.data.nom,
          prenom: response.data.prenom,
          role: response.data.role
        }));
        
        return {
          success: true,
          data: response.data
        };
      } else {
        return {
          success: false,
          message: response.data.message
        };
      }
    } catch (error) {
      console.error('Login error:', error);
      return {
        success: false,
        message: error.response?.data?.message || 'Erreur de connexion au serveur'
      };
    }
  }

  // Register method
  async register(clientData) {
    try {
      const response = await axios.post(`${API_BASE_URL}/client/register`, clientData);
      
      if (response.data.success) {
        return {
          success: true,
          data: response.data
        };
      } else {
        return {
          success: false,
          message: response.data.message
        };
      }
    } catch (error) {
      console.error('Registration error:', error);
      return {
        success: false,
        message: error.response?.data?.message || 'Erreur lors de l\'inscription'
      };
    }
  }

  // OTP verification method
  async verifyOTP(email, otpCode) {
    try {
      console.log('AuthService.verifyOTP - Sending:', { email, code: otpCode });
      const response = await axios.post(`${API_BASE_URL}/otp/verify`, {
        email,
        code: otpCode  // Backend expects 'code' not 'otpCode'
      });
      
      console.log('AuthService.verifyOTP - Response:', response.data);
      return {
        success: response.data.success,
        message: response.data.message
      };
    } catch (error) {
      console.error('OTP verification error:', error);
      console.error('Error response:', error.response?.data);
      return {
        success: false,
        message: error.response?.data?.message || 'Code OTP invalide ou expiré'
      };
    }
  }

  // Send OTP method
  async sendOTP(email) {
    try {
      const response = await axios.post(`${API_BASE_URL}/otp/send`, { email });
      
      return {
        success: response.data.success,
        message: response.data.message
      };
    } catch (error) {
      console.error('Send OTP error:', error);
      return {
        success: false,
        message: error.response?.data?.message || 'Erreur lors de l\'envoi du code OTP'
      };
    }
  }

  // Check email availability
  async checkEmail(email) {
    try {
      const response = await axios.post(`${API_BASE_URL}/client/check-email?email=${encodeURIComponent(email)}`);
      return !response.data.available;
    } catch (error) {
      console.error('Email check error:', error);
      return false;
    }
  }

  // Logout method
  logout() {
    // Clear ALL auth-related data from localStorage
    localStorage.removeItem('token');
    localStorage.removeItem('refreshToken');
    localStorage.removeItem('user');
    
    console.log('✅ AuthService.logout() - All auth data cleared from localStorage');
    console.log('📝 localStorage state:', {
      token: localStorage.getItem('token'),
      refreshToken: localStorage.getItem('refreshToken'),
      user: localStorage.getItem('user')
    });
  }

  // Get current user
  getCurrentUser() {
    const userStr = localStorage.getItem('user');
    if (!userStr) return null;
    return JSON.parse(userStr);
  }

  // Get token
  getToken() {
    return localStorage.getItem('token');
  }

  // Check if user is authenticated
  isAuthenticated() {
    return !!this.getToken();
  }

  // Check if user is employee
  isEmployee() {
    const user = this.getCurrentUser();
    return user?.role === 'EMPLOYEE';
  }
}

export default new AuthService();
