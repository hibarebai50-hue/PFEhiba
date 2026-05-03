/**
 * Helper functions for testing authentication
 * These can be called from browser console or used in development
 */

// Make functions available on window object for console testing
if (typeof window !== 'undefined') {
  /**
   * Clear all auth data from localStorage
   * Usage: window.testClearAuth()
   */
  window.testClearAuth = () => {
    localStorage.removeItem('token');
    localStorage.removeItem('refreshToken');
    localStorage.removeItem('user');
    console.log('✅ Auth data cleared. Refresh the page to see public home.');
    console.log('📝 Current auth state:', {
      token: localStorage.getItem('token'),
      user: localStorage.getItem('user')
    });
    // Reload page to apply changes
    window.location.reload();
  };

  /**
   * Check current auth state
   * Usage: window.testCheckAuth()
   */
  window.testCheckAuth = () => {
    const token = localStorage.getItem('token');
    const user = localStorage.getItem('user');
    console.log('🔍 Authentication State:', {
      hasToken: !!token,
      hasUser: !!user,
      user: user ? JSON.parse(user) : null,
      isAuthenticated: !!(token && user)
    });
    
    if (!token && !user) {
      console.log('✅ App is in PUBLIC mode (no user connected)');
    } else if (token && user) {
      console.log('✅ User is CONNECTED');
    } else {
      console.log('🔴 WARNING: Incomplete auth state detected!');
    }
  };

  /**
   * Simulate logged-in user (for testing only)
   * Usage: window.testFakeLogin()
   */
  window.testFakeLogin = () => {
    const fakeUser = {
      id: 1,
      email: 'test@example.com',
      nom: 'Test',
      prenom: 'User',
      role: 'CLIENT'
    };
    localStorage.setItem('token', 'fake-token-for-testing');
    localStorage.setItem('user', JSON.stringify(fakeUser));
    console.log('⚠️  Fake user set. Refresh the page to see personalized home.');
    console.log('⚠️  This is for TESTING ONLY!');
    window.testCheckAuth();
  };

  console.log('%c🛠️  Auth Test Helpers Loaded', 'color: #558B2F; font-size: 16px; font-weight: bold;');
  console.log('Available commands:');
  console.log('  window.testClearAuth()   - Clear all auth data and reload');
  console.log('  window.testCheckAuth()   - Check current auth state');
  console.log('  window.testFakeLogin()   - Set fake user (testing only)');
  console.log('');
  console.log('%c📋 Testing Steps:', 'color: #558B2F; font-weight: bold;');
  console.log('1. Run: window.testClearAuth()');
  console.log('2. Verify: App shows PUBLIC home (no user name)');
  console.log('3. Login with credentials');
  console.log('4. Verify: App shows personalized home');
  console.log('5. Click Logout button');
  console.log('6. Verify: Redirected to PUBLIC home');
  console.log('7. Refresh page');
  console.log('8. Verify: Still in PUBLIC mode (logged out)');
}
