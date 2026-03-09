import { useState, useEffect } from 'react';
import axios from 'axios';

const CrossAppNavButton = () => {
  const [isUserInOtherSystem, setIsUserInOtherSystem] = useState(false);
  const [loading, setLoading] = useState(true);
  const [token, setToken] = useState(null);
  const [orgId, setOrgId] = useState(null);

  useEffect(() => {
    const checkOrgInInventory = async () => {
      try {
        // Get token from localStorage
        const storedToken = localStorage.getItem('ginuma_token');
        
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

        // Check if organization exists in Inventory system
        const response = await axios.get(
          `http://localhost:8080/api/organizations/${extractedOrgId}`,
          {
            headers: {
              'Authorization': `Bearer ${storedToken}`,
              'Content-Type': 'application/json'
            }
          }
        );

        // If we get a 200 OK, the organization exists in Inventory
        if (response.status === 200) {
          setIsUserInOtherSystem(true);
        }
      } catch (error) {
        // If 404 or other error, org doesn't exist
        if (error.response?.status === 404) {
          console.log('Organization not found in Inventory system');
        } else {
          console.error('Error checking organization:', error.message);
        }
        setIsUserInOtherSystem(false);
      } finally {
        setLoading(false);
      }
    };

    checkOrgInInventory();
  }, []);

  const handleNavigateToInventory = () => {
    if (token) {
      // Redirect to Knoweb Inventory with SSO (port 5173)
      window.location.href = `http://localhost:5173/sso-login?token=${token}`;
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
      onClick={handleNavigateToInventory}
      className="flex items-center space-x-2 px-4 py-2 bg-gradient-to-r from-teal-600 to-green-600 text-white rounded-lg hover:from-teal-700 hover:to-green-700 transform hover:scale-105 transition-all duration-200 shadow-md hover:shadow-lg"
      title="Switch to Knoweb Inventory System"
    >
      {/* Inventory Icon */}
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
          d="M20 7l-8-4-8 4m16 0l-8 4m8-4v10l-8 4m0-10L4 7m8 4v10M4 7v10l8 4" 
        />
      </svg>
      
      {/* Button Text */}
      <span className="font-medium">Go to Knoweb Inventory</span>
      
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
