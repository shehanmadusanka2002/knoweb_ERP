# Single Sign-On (SSO) Integration Guide
## Ginuma ↔ Knoweb Inventory Seamless Authentication

**Last Updated:** March 4, 2026  
**Version:** 1.0

---

## Overview

This guide explains how to implement seamless Single Sign-On (SSO) between **Ginuma ERP** and **Knoweb Inventory** systems, allowing users to authenticate once and access both platforms without re-entering credentials.

---

## Architecture

```
┌─────────────────────────────────────────────────────────────┐
│                    User Authentication                       │
└────────────────┬────────────────────────────────────────────┘
                 │
                 ▼
┌─────────────────────────────────────────────────────────────┐
│          Identity Service (Port 8088)                        │
│          Centralized Authentication                          │
└────────┬───────────────────────┬────────────────────────────┘
         │                       │
         ▼                       ▼
┌──────────────────┐    ┌──────────────────┐
│  Ginuma Frontend │    │ Knoweb Frontend  │
│  Port: 5173      │    │ Port: 5174       │
│  /sso-receiver   │    │ /sso-receiver    │
└──────────────────┘    └──────────────────┘
```

---

## Component Files Created

### 1. Ginuma SSO Receiver
**Path:** `ginum-frontend-main/src/components/Auth/SsoReceiver.jsx`

**localStorage Keys:**
- `ginuma_token` - JWT access token
- `ginuma_refreshToken` - Refresh token (optional)
- `ginuma_userId` - User ID
- `ginuma_orgId` - Organization ID
- `ginuma_loginTime` - Login timestamp

**Redirects:**
- ✅ Token exists → `/dashboard`
- ❌ No token → `/login`

### 2. Knoweb Inventory SSO Receiver
**Path:** `inventory-frontend/src/components/Auth/SsoReceiver.jsx`

**localStorage Keys:**
- `knoweb_token` - JWT access token
- `knoweb_refreshToken` - Refresh token (optional)
- `knoweb_userId` - User ID
- `knoweb_orgId` - Organization ID
- `knoweb_tenantId` - Tenant ID
- `knoweb_branchId` - Branch ID
- `knoweb_loginTime` - Login timestamp

**Redirects:**
- ✅ Token exists → `/dashboard`
- ❌ No token → `/login`

---

## Integration Steps

### Step 1: Add Route to Ginuma Frontend

**File:** `ginum-frontend-main/src/App.jsx`

```jsx
import { BrowserRouter, Routes, Route } from 'react-router-dom';
import SsoReceiver from './components/Auth/SsoReceiver';
import Login from './components/Auth/Login';
import Dashboard from './components/Dashboard/Dashboard';
import ProtectedRoute from './components/Auth/ProtectedRoute';

function App() {
  return (
    <BrowserRouter>
      <Routes>
        {/* SSO Entry Point */}
        <Route path="/sso-receiver" element={<SsoReceiver />} />
        
        {/* Public Routes */}
        <Route path="/login" element={<Login />} />
        <Route path="/register" element={<Register />} />
        
        {/* Protected Routes */}
        <Route
          path="/dashboard"
          element={
            <ProtectedRoute>
              <Dashboard />
            </ProtectedRoute>
          }
        />
        
        {/* Other routes... */}
      </Routes>
    </BrowserRouter>
  );
}

export default App;
```

### Step 2: Add Route to Knoweb Inventory Frontend

**File:** `inventory-frontend/src/App.jsx`

```jsx
import { BrowserRouter, Routes, Route } from 'react-router-dom';
import SsoReceiver from './components/Auth/SsoReceiver';
import Login from './components/Auth/Login';
import Dashboard from './components/Dashboard/Dashboard';
import ProtectedRoute from './components/Auth/ProtectedRoute';

function App() {
  return (
    <BrowserRouter>
      <Routes>
        {/* SSO Entry Point */}
        <Route path="/sso-receiver" element={<SsoReceiver />} />
        
        {/* Public Routes */}
        <Route path="/login" element={<Login />} />
        <Route path="/register" element={<Register />} />
        
        {/* Protected Routes */}
        <Route
          path="/dashboard"
          element={
            <ProtectedRoute>
              <Dashboard />
            </ProtectedRoute>
          }
        />
        
        {/* Other routes... */}
      </Routes>
    </BrowserRouter>
  );
}

export default App;
```

### Step 3: Create Cross-System Navigation Links

#### From Ginuma → Knoweb Inventory

**File:** `ginum-frontend-main/src/components/Layout/Header.jsx`

```jsx
import { useState, useEffect } from 'react';

const Header = () => {
  const [token, setToken] = useState(null);
  const [orgId, setOrgId] = useState(null);

  useEffect(() => {
    setToken(localStorage.getItem('ginuma_token'));
    setOrgId(localStorage.getItem('ginuma_orgId'));
  }, []);

  const handleOpenInventory = () => {
    if (token && orgId) {
      // Build SSO URL with token parameters
      const ssoUrl = `http://localhost:5174/sso-receiver?token=${token}&orgId=${orgId}`;
      window.open(ssoUrl, '_blank');
    } else {
      alert('Please login first');
    }
  };

  return (
    <header className="bg-white shadow">
      <div className="flex items-center justify-between px-6 py-4">
        <h1 className="text-2xl font-bold text-gray-800">Ginuma ERP</h1>
        
        <div className="flex items-center space-x-4">
          {/* Inventory System Link */}
          <button
            onClick={handleOpenInventory}
            className="flex items-center space-x-2 px-4 py-2 bg-teal-600 text-white rounded-lg hover:bg-teal-700 transition"
          >
            <svg className="w-5 h-5" fill="none" stroke="currentColor" viewBox="0 0 24 24">
              <path strokeLinecap="round" strokeLinejoin="round" strokeWidth="2" d="M20 7l-8-4-8 4m16 0l-8 4m8-4v10l-8 4m0-10L4 7m8 4v10M4 7v10l8 4" />
            </svg>
            <span>Open Inventory</span>
          </button>
          
          {/* Other header elements */}
        </div>
      </div>
    </header>
  );
};

export default Header;
```

#### From Knoweb Inventory → Ginuma

**File:** `inventory-frontend/src/components/Layout/Header.jsx`

```jsx
import { useState, useEffect } from 'react';

const Header = () => {
  const [token, setToken] = useState(null);
  const [orgId, setOrgId] = useState(null);

  useEffect(() => {
    setToken(localStorage.getItem('knoweb_token'));
    setOrgId(localStorage.getItem('knoweb_orgId'));
  }, []);

  const handleOpenGinuma = () => {
    if (token && orgId) {
      // Build SSO URL with token parameters
      const ssoUrl = `http://localhost:5173/sso-receiver?token=${token}&orgId=${orgId}`;
      window.open(ssoUrl, '_blank');
    } else {
      alert('Please login first');
    }
  };

  return (
    <header className="bg-white shadow">
      <div className="flex items-center justify-between px-6 py-4">
        <h1 className="text-2xl font-bold text-gray-800">Knoweb Inventory</h1>
        
        <div className="flex items-center space-x-4">
          {/* Ginuma ERP Link */}
          <button
            onClick={handleOpenGinuma}
            className="flex items-center space-x-2 px-4 py-2 bg-indigo-600 text-white rounded-lg hover:bg-indigo-700 transition"
          >
            <svg className="w-5 h-5" fill="none" stroke="currentColor" viewBox="0 0 24 24">
              <path strokeLinecap="round" strokeLinejoin="round" strokeWidth="2" d="M9 7h6m0 10v-3m-3 3h.01M9 17h.01M9 14h.01M12 14h.01M15 11h.01M12 11h.01M9 11h.01M7 21h10a2 2 0 002-2V5a2 2 0 00-2-2H7a2 2 0 00-2 2v14a2 2 0 002 2z" />
            </svg>
            <span>Open ERP</span>
          </button>
          
          {/* Other header elements */}
        </div>
      </div>
    </header>
  );
};

export default Header;
```

### Step 4: Create Unified Login Component

**File:** `shared/UnifiedLogin.jsx` (can be placed in either frontend)

```jsx
import { useState } from 'react';
import axios from 'axios';

const UnifiedLogin = () => {
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState('');

  const handleLogin = async (e) => {
    e.preventDefault();
    setLoading(true);
    setError('');

    try {
      // Login via Identity Service
      const response = await axios.post('http://localhost:8088/api/auth/login', {
        username: email,
        password: password
      });

      const { accessToken, refreshToken, userId, orgId, tenantId, branchId } = response.data;

      // Save to Ginuma localStorage
      localStorage.setItem('ginuma_token', accessToken);
      localStorage.setItem('ginuma_refreshToken', refreshToken);
      localStorage.setItem('ginuma_userId', userId);
      localStorage.setItem('ginuma_orgId', orgId);
      localStorage.setItem('ginuma_loginTime', new Date().toISOString());

      // Save to Knoweb localStorage
      localStorage.setItem('knoweb_token', accessToken);
      localStorage.setItem('knoweb_refreshToken', refreshToken);
      localStorage.setItem('knoweb_userId', userId);
      localStorage.setItem('knoweb_orgId', orgId);
      localStorage.setItem('knoweb_tenantId', tenantId);
      localStorage.setItem('knoweb_branchId', branchId);
      localStorage.setItem('knoweb_loginTime', new Date().toISOString());

      // Redirect to current system dashboard
      window.location.href = '/dashboard';
    } catch (err) {
      setError(err.response?.data?.message || 'Login failed. Please try again.');
    } finally {
      setLoading(false);
    }
  };

  return (
    <div className="min-h-screen bg-gradient-to-br from-blue-50 to-indigo-100 flex items-center justify-center">
      <div className="bg-white rounded-lg shadow-xl p-8 max-w-md w-full mx-4">
        <div className="text-center mb-8">
          <h1 className="text-3xl font-bold text-gray-800">Welcome Back</h1>
          <p className="text-gray-600 mt-2">Sign in to access both systems</p>
        </div>

        {error && (
          <div className="bg-red-50 border border-red-200 text-red-700 px-4 py-3 rounded mb-4">
            {error}
          </div>
        )}

        <form onSubmit={handleLogin} className="space-y-6">
          <div>
            <label className="block text-sm font-medium text-gray-700 mb-2">
              Email Address
            </label>
            <input
              type="email"
              value={email}
              onChange={(e) => setEmail(e.target.value)}
              className="w-full px-4 py-2 border border-gray-300 rounded-lg focus:ring-2 focus:ring-indigo-500 focus:border-transparent"
              placeholder="you@company.com"
              required
            />
          </div>

          <div>
            <label className="block text-sm font-medium text-gray-700 mb-2">
              Password
            </label>
            <input
              type="password"
              value={password}
              onChange={(e) => setPassword(e.target.value)}
              className="w-full px-4 py-2 border border-gray-300 rounded-lg focus:ring-2 focus:ring-indigo-500 focus:border-transparent"
              placeholder="••••••••"
              required
            />
          </div>

          <button
            type="submit"
            disabled={loading}
            className="w-full bg-indigo-600 text-white py-2 px-4 rounded-lg hover:bg-indigo-700 disabled:opacity-50 disabled:cursor-not-allowed transition"
          >
            {loading ? 'Signing in...' : 'Sign In'}
          </button>
        </form>

        <div className="mt-6 text-center">
          <p className="text-sm text-gray-600">
            This login works for both Ginuma ERP and Knoweb Inventory
          </p>
        </div>
      </div>
    </div>
  );
};

export default UnifiedLogin;
```

---

## SSO URL Formats

### Basic SSO URL
```
http://localhost:5173/sso-receiver?token=eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9...
```

### Full SSO URL with All Parameters
```
http://localhost:5173/sso-receiver?token=JWT_TOKEN&refreshToken=REFRESH_TOKEN&userId=23&orgId=23&tenantId=ORG23&branchId=1
```

### Example Usage in JavaScript
```javascript
const buildSsoUrl = (targetSystem, authData) => {
  const baseUrls = {
    ginuma: 'http://localhost:5173',
    knoweb: 'http://localhost:5174'
  };

  const params = new URLSearchParams({
    token: authData.token,
    refreshToken: authData.refreshToken,
    userId: authData.userId,
    orgId: authData.orgId,
    ...(authData.tenantId && { tenantId: authData.tenantId }),
    ...(authData.branchId && { branchId: authData.branchId })
  });

  return `${baseUrls[targetSystem]}/sso-receiver?${params.toString()}`;
};

// Usage
const ssoUrl = buildSsoUrl('knoweb', {
  token: localStorage.getItem('ginuma_token'),
  refreshToken: localStorage.getItem('ginuma_refreshToken'),
  userId: localStorage.getItem('ginuma_userId'),
  orgId: localStorage.getItem('ginuma_orgId')
});

window.open(ssoUrl, '_blank');
```

---

## Security Considerations

### 1. Token Validation
Both systems should validate the JWT token signature using the same secret key:
```
5367566B59703373367639792F423F4528482B4D6251655468576D5A7134743777217A25432A462D4A614E645267556B58703272357538782F413F4428472B4B
```

### 2. HTTPS in Production
Always use HTTPS in production:
```javascript
const baseUrls = {
  ginuma: process.env.NODE_ENV === 'production' 
    ? 'https://ginuma.yourcompany.com'
    : 'http://localhost:5173',
  knoweb: process.env.NODE_ENV === 'production'
    ? 'https://inventory.yourcompany.com'
    : 'http://localhost:5174'
};
```

### 3. Token Expiry Handling
Implement automatic refresh:
```javascript
const isTokenExpired = (token) => {
  try {
    const payload = JSON.parse(atob(token.split('.')[1]));
    return Date.now() >= payload.exp * 1000;
  } catch {
    return true;
  }
};

const refreshTokenIfNeeded = async () => {
  const token = localStorage.getItem('ginuma_token');
  
  if (isTokenExpired(token)) {
    const refreshToken = localStorage.getItem('ginuma_refreshToken');
    
    const response = await axios.post('http://localhost:8088/api/auth/refresh', {
      refreshToken
    });
    
    localStorage.setItem('ginuma_token', response.data.accessToken);
    return response.data.accessToken;
  }
  
  return token;
};
```

### 4. Cross-Origin Considerations
Update CORS configuration in API Gateway:
```yaml
spring:
  cloud:
    gateway:
      globalcors:
        corsConfigurations:
          '[/**]':
            allowedOrigins:
              - "http://localhost:5173"
              - "http://localhost:5174"
              - "https://ginuma.yourcompany.com"
              - "https://inventory.yourcompany.com"
            allowedMethods:
              - GET
              - POST
              - PUT
              - DELETE
            allowedHeaders: "*"
            allowCredentials: true
```

---

## Testing SSO Flow

### Test Scenario 1: Login and Switch Systems

1. **Start Both Frontends:**
```powershell
# Terminal 1: Ginuma
cd C:\Users\Shehan\Desktop\new_erp\Ginuma_new_updates\ginum-frontend-main
npm run dev

# Terminal 2: Knoweb
cd C:\Users\Shehan\Desktop\new_erp\Knoweb_inventory\inventory-frontend
npm run dev
```

2. **Login to Ginuma:**
- Open http://localhost:5173/login
- Enter credentials
- Should see dashboard

3. **Switch to Knoweb:**
- Click "Open Inventory" button in header
- Should open http://localhost:5174/sso-receiver?token=...
- Should automatically redirect to inventory dashboard
- No need to login again!

4. **Verify localStorage:**
```javascript
// In browser console (Knoweb)
console.log(localStorage.getItem('knoweb_token'));
console.log(localStorage.getItem('knoweb_orgId'));
// Should show same values as Ginuma
```

### Test Scenario 2: Direct SSO URL

1. **Get token from Ginuma:**
```javascript
const token = localStorage.getItem('ginuma_token');
console.log(token);
```

2. **Open SSO URL directly:**
```
http://localhost:5174/sso-receiver?token=YOUR_TOKEN_HERE&orgId=23
```

3. **Verify redirect to dashboard**

---

## Troubleshooting

### Issue 1: Token Not Being Saved

**Symptoms:** Redirects to login instead of dashboard

**Solution:**
- Check browser console for errors
- Verify token exists in URL: `console.log(searchParams.get('token'))`
- Check localStorage: `localStorage.getItem('knoweb_token')`

### Issue 2: CORS Errors

**Symptoms:** Network error when opening SSO URL

**Solution:**
- Update CORS configuration in API Gateway
- Ensure both frontends are running on correct ports

### Issue 3: Infinite Redirect Loop

**Symptoms:** Page keeps redirecting between /login and /sso-receiver

**Solution:**
- Clear localStorage: `localStorage.clear()`
- Check ProtectedRoute logic
- Verify token is valid (not expired)

### Issue 4: Different Organizations

**Symptoms:** User sees wrong company data

**Solution:**
- Verify orgId is being passed: `searchParams.get('orgId')`
- Check if org sync completed in Ginuma
- Ensure both systems use same org_id

---

## Advanced: Unified Navigation Component

Create a reusable component for system switching:

**File:** `shared/SystemSwitcher.jsx`

```jsx
import { useState, useEffect } from 'react';

const SystemSwitcher = ({ currentSystem }) => {
  const [isOpen, setIsOpen] = useState(false);
  const [token, setToken] = useState(null);

  useEffect(() => {
    const tokenKey = currentSystem === 'ginuma' ? 'ginuma_token' : 'knoweb_token';
    setToken(localStorage.getItem(tokenKey));
  }, [currentSystem]);

  const systems = [
    {
      id: 'ginuma',
      name: 'Ginuma ERP',
      url: 'http://localhost:5173',
      icon: '💼',
      color: 'bg-indigo-600 hover:bg-indigo-700'
    },
    {
      id: 'knoweb',
      name: 'Knoweb Inventory',
      url: 'http://localhost:5174',
      icon: '📦',
      color: 'bg-teal-600 hover:bg-teal-700'
    }
  ];

  const handleSystemSwitch = (system) => {
    if (system.id === currentSystem) return;

    const orgId = localStorage.getItem(`${currentSystem}_orgId`);
    const refreshToken = localStorage.getItem(`${currentSystem}_refreshToken`);
    
    const ssoUrl = `${system.url}/sso-receiver?token=${token}&orgId=${orgId}&refreshToken=${refreshToken}`;
    window.open(ssoUrl, '_blank');
    setIsOpen(false);
  };

  return (
    <div className="relative">
      <button
        onClick={() => setIsOpen(!isOpen)}
        className="flex items-center space-x-2 px-4 py-2 bg-gray-100 rounded-lg hover:bg-gray-200 transition"
      >
        <span className="text-2xl">🔄</span>
        <span className="font-medium">Switch System</span>
      </button>

      {isOpen && (
        <div className="absolute right-0 mt-2 w-64 bg-white rounded-lg shadow-xl border border-gray-200 z-50">
          <div className="p-4">
            <h3 className="text-sm font-semibold text-gray-700 mb-3">Available Systems</h3>
            <div className="space-y-2">
              {systems.map((system) => (
                <button
                  key={system.id}
                  onClick={() => handleSystemSwitch(system)}
                  disabled={system.id === currentSystem}
                  className={`w-full flex items-center space-x-3 p-3 rounded-lg transition ${
                    system.id === currentSystem
                      ? 'bg-gray-100 cursor-not-allowed'
                      : `${system.color} text-white`
                  }`}
                >
                  <span className="text-2xl">{system.icon}</span>
                  <div className="text-left flex-1">
                    <div className="font-medium">{system.name}</div>
                    {system.id === currentSystem && (
                      <div className="text-xs text-gray-500">Current</div>
                    )}
                  </div>
                  {system.id !== currentSystem && (
                    <svg className="w-5 h-5" fill="none" stroke="currentColor" viewBox="0 0 24 24">
                      <path strokeLinecap="round" strokeLinejoin="round" strokeWidth="2" d="M10 6H6a2 2 0 00-2 2v10a2 2 0 002 2h10a2 2 0 002-2v-4M14 4h6m0 0v6m0-6L10 14" />
                    </svg>
                  )}
                </button>
              ))}
            </div>
          </div>
        </div>
      )}
    </div>
  );
};

export default SystemSwitcher;
```

**Usage in Header:**
```jsx
import SystemSwitcher from './SystemSwitcher';

const Header = () => {
  return (
    <header className="bg-white shadow">
      <div className="flex items-center justify-between px-6 py-4">
        <h1 className="text-2xl font-bold">Ginuma ERP</h1>
        
        <div className="flex items-center space-x-4">
          <SystemSwitcher currentSystem="ginuma" />
          {/* Other header items */}
        </div>
      </div>
    </header>
  );
};
```

---

## Production Deployment Checklist

- [ ] Update SSO URLs to production domains
- [ ] Enable HTTPS for all systems
- [ ] Configure production CORS settings
- [ ] Implement token refresh logic
- [ ] Add session timeout handling
- [ ] Set up monitoring for SSO failures
- [ ] Test cross-domain cookie handling
- [ ] Document SSO URLs for users
- [ ] Create user guide for system switching
- [ ] Set up logging for SSO events

---

## Conclusion

With these components in place, users can:

1. ✅ Login once to either system
2. ✅ Switch between systems instantly (no re-login)
3. ✅ Share the same authentication state
4. ✅ Enjoy seamless cross-system navigation

The SSO implementation provides enterprise-grade user experience while maintaining security through JWT token validation and proper session management.

---

**Support:**
- Technical Issues: support@yourcompany.com
- Documentation: docs.yourcompany.com/sso

© 2026 Ginuma & Knoweb Systems
