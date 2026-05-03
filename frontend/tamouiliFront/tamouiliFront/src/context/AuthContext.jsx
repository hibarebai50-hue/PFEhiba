import React, { createContext, useState, useContext, useEffect } from 'react';
import AuthService from '../services/AuthService';
import { getCurrentUser } from '../utils/auth';

const AuthContext = createContext(null);

export const useAuth = () => {
  const context = useContext(AuthContext);
  if (!context) {
    throw new Error('useAuth must be used within an AuthProvider');
  }
  return context;
};

export const AuthProvider = ({ children }) => {
  const [user, setUser] = useState(null);
  const [loading, setLoading] = useState(true);
  const [isAuthenticated, setIsAuthenticated] = useState(false);

  useEffect(() => {
    console.log('🔍 AuthContext: Checking authentication state on app load...');
    
    // Check if user is logged in on mount
    // Only set as authenticated if BOTH user data AND token exist
    const currentUser = getCurrentUser();
    const token = localStorage.getItem('token');
    
    console.log('📝 Auth data found:', {
      hasUser: !!currentUser,
      hasToken: !!token,
      user: currentUser
    });
    
    if (currentUser && token) {
      // Both exist - user is authenticated
      setUser(currentUser);
      setIsAuthenticated(true);
      console.log('✅ User authenticated on load:', currentUser.prenom, currentUser.nom);
    } else {
      // Missing token or user - clear everything and start fresh
      console.log('🔴 No valid auth session found, clearing storage...');
      localStorage.removeItem('token');
      localStorage.removeItem('refreshToken');
      localStorage.removeItem('user');
      
      setUser(null);
      setIsAuthenticated(false);
      
      console.log('✅ App starting in PUBLIC mode (no user connected)');
    }
    
    setLoading(false);
  }, []);

  const login = async (email, motDePasse) => {
    console.log('🔐 AuthContext.login() - Login attempt:', {
      email
    });
    
    // Use single login endpoint for both clients and employees
    const result = await AuthService.login(email, motDePasse);
    
    if (result.success) {
      // Clear existing user data first
      setUser(null);
      
      // Set new user data
      const userData = {
        id: result.data.clientId,
        email: result.data.email,
        nom: result.data.nom,
        prenom: result.data.prenom,
        role: result.data.role
      };
      
      setUser(userData);
      setIsAuthenticated(true);
      
      console.log('✅ AuthContext.login() - User authenticated:', {
        email: userData.email,
        role: userData.role,
        nom: userData.nom,
        prenom: userData.prenom
      });
    }
    
    return result;
  };

  const register = async (clientData) => {
    return await AuthService.register(clientData);
  };

  const verifyOTP = async (email, otpCode) => {
    return await AuthService.verifyOTP(email, otpCode);
  };

  const sendOTP = async (email) => {
    return await AuthService.sendOTP(email);
  };

  const logout = () => {
    console.log('🔴 AuthContext.logout() - Starting logout process...');
    
    // Clear all auth data
    AuthService.logout();
    
    // Clear state
    setUser(null);
    setIsAuthenticated(false);
    
    console.log('✅ AuthContext.logout() - State cleared:', {
      user: null,
      isAuthenticated: false
    });
    
    // Force reload to ensure complete state reset
    // This prevents any cached state from persisting
    window.location.href = '/';
  };

  const checkEmailAvailability = async (email) => {
    return await AuthService.checkEmail(email);
  };

  const value = {
    user,
    loading,
    isAuthenticated,
    login,
    register,
    verifyOTP,
    sendOTP,
    logout,
    checkEmailAvailability,
    isEmployee: user?.role === 'EMPLOYEE'
  };

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>;
};
