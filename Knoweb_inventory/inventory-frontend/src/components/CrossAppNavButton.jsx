import { useState, useEffect } from 'react';
import axios from 'axios';

const CrossAppNavButton = () => {
  const [isUserInOtherSystem, setIsUserInOtherSystem] = useState(false);
  const [loading, setLoading] = useState(true);
  const [token, setToken] = useState(null);
  const [orgId, setOrgId] = useState(null);

  useEffect(() => {
    const checkToken = async () => {
      try {
        // Get token from localStorage
        const storedToken = localStorage.getItem('knoweb_token');
        
        if (!storedToken) {
          setLoading(false);
          return;
        }

        setToken(storedToken);

        // Decode JWT token to extract orgId
        const tokenParts = storedToken.split('.');
        if (tokenParts.length !== 3) {
          console.warn('Invalid JWT token format');
          setLoading(false);
          return;
        }

        // Decode the payload (second part of JWT)
        const payload = JSON.parse(atob(tokenParts[1]));
        const extractedOrgId = payload.orgId || payload.organizationId || payload.org_id;

        if (!extractedOrgId) {
          console.warn('orgId not found in token payload');
          setLoading(false);
          return;
        }

        setOrgId(extractedOrgId);

        // Show button if we have token and orgId (skip API check for now)
        setIsUserInOtherSystem(true);
        setLoading(false);

      } catch (error) {
        console.error('Error checking token:', error.message);
        setIsUserInOtherSystem(false);
        setLoading(false);
      }
    };

    checkToken();
  }, []);

  const handleNavigateToGinuma = () => {
    if (token && orgId) {
      // Get additional user data for SSO
      const userId = localStorage.getItem('knoweb_userId');
      const refreshToken = localStorage.getItem('knoweb_refreshToken');

      // Build SSO URL with all required parameters (Ginuma is on port 5176 with /account/ base)
      let ssoUrl = `http://localhost:5176/account/sso-login?token=${token}`;
      
      if (userId) {
        ssoUrl += `&userId=${userId}`;
      }
      
      if (orgId) {
        ssoUrl += `&orgId=${orgId}`;
      }
      
      if (refreshToken) {
        ssoUrl += `&refreshToken=${refreshToken}`;
      }

      // Redirect to Ginuma with SSO
      window.location.href = ssoUrl;
    }
  };

  // Don't render anything while loading
  if (loading) {
    return (
      <div className="flex items-center space-x-2 px-4 py-2 bg-gray-100 rounded-lg animate-pulse">
        <div className="w-5 h-5 bg-gray-300 rounded"></div>
        <div className="w-32 h-4 bg-gray-300 rounded"></div>
      </div>
    );
  }

  // Don't render if user is not in the other system
  if (!isUserInOtherSystem) {
    return null;
  }

  return (
    <button
      onClick={handleNavigateToGinuma}
      className="flex items-center space-x-2 px-4 py-2 bg-gradient-to-r from-indigo-600 to-blue-600 text-white rounded-lg hover:from-indigo-700 hover:to-blue-700 transform hover:scale-105 transition-all duration-200 shadow-md hover:shadow-lg"
      title="Switch to Ginuma ERP System"
    >
      {/* ERP Icon */}
      <svg 
        className="w-5 h-5" 
        fill="none" 
        stroke="currentColor" 
        viewBox="0 0 24 24"
      >
        <path 
          strokeLinecap="round" 
          strokeLinejoin="round" 
          strokeWidth="2" 
          d="M9 7h6m0 10v-3m-3 3h.01M9 17h.01M9 14h.01M12 14h.01M15 11h.01M12 11h.01M9 11h.01M7 21h10a2 2 0 002-2V5a2 2 0 00-2-2H7a2 2 0 00-2 2v14a2 2 0 002 2z" 
        />
      </svg>
      
      {/* Button Text */}
      <span className="font-medium">Go to Ginuma ERP</span>
      
      {/* Arrow Icon */}
      <svg 
        className="w-4 h-4" 
        fill="none" 
        stroke="currentColor" 
        viewBox="0 0 24 24"
      >
        <path 
          strokeLinecap="round" 
          strokeLinejoin="round" 
          strokeWidth="2" 
          d="M10 6H6a2 2 0 00-2 2v10a2 2 0 002 2h10a2 2 0 002-2v-4M14 4h6m0 0v6m0-6L10 14" 
        />
      </svg>
    </button>
  );
};

export default CrossAppNavButton;
