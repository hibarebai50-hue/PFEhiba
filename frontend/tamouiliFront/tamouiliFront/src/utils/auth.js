/**
 * Utility function to clear all authentication data
 * Use this to ensure clean state on app initialization
 */
export const clearAuthData = () => {
  // Clear specific auth keys
  localStorage.removeItem('token');
  localStorage.removeItem('refreshToken');
  localStorage.removeItem('user');
  
  console.log('✅ clearAuthData() - All auth data cleared');
  console.log('📝 Verification:', {
    token: localStorage.getItem('token'),
    refreshToken: localStorage.getItem('refreshToken'),
    user: localStorage.getItem('user')
  });
};

/**
 * Utility function to check if user is truly authenticated
 * Validates that both token and user data exist
 */
export const isAuthenticated = () => {
  const token = localStorage.getItem('token');
  const user = localStorage.getItem('user');
  return !!(token && user);
};

/**
 * Utility function to get current user safely
 * Returns null if no user or invalid data
 */
export const getCurrentUser = () => {
  try {
    const userStr = localStorage.getItem('user');
    if (!userStr) return null;
    return JSON.parse(userStr);
  } catch (error) {
    console.error('Error parsing user data:', error);
    return null;
  }
};
