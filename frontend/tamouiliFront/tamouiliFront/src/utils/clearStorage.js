/**
 * Clear all browser storage and reload the page
 * Use this to completely reset the application state
 */
export const clearAllStorageAndReload = () => {
  console.log('🧹 Clearing all storage...');
  
  // Clear localStorage
  localStorage.clear();
  
  // Clear sessionStorage
  sessionStorage.clear();
  
  console.log('✅ All storage cleared, reloading page...');
  
  // Force reload
  window.location.href = '/login';
};

/**
 * Debug function to check current auth state
 */
export const debugAuthState = () => {
  const token = localStorage.getItem('token');
  const refreshToken = localStorage.getItem('refreshToken');
  const userStr = localStorage.getItem('user');
  
  let user = null;
  try {
    user = userStr ? JSON.parse(userStr) : null;
  } catch (e) {
    console.error('Error parsing user:', e);
  }
  
  console.log('🔍 Auth State Debug:', {
    hasToken: !!token,
    hasRefreshToken: !!refreshToken,
    hasUser: !!user,
    user: user,
    tokenPreview: token ? token.substring(0, 50) + '...' : null
  });
  
  return {
    hasToken: !!token,
    hasRefreshToken: !!refreshToken,
    user
  };
};
