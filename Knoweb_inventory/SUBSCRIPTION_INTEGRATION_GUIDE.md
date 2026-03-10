# Subscription Service Integration Guide

## Overview
This document explains how the **subscription-service** has been integrated with **identity-service** and **api-gateway** to enforce trial periods and payment-based access control across the multi-tenant ERP platform (Ginuma and Inventory systems).

---

## Architecture Flow

```
User Login Request
       ↓
[identity-service]
   1. Authenticate user credentials
   2. Call subscription-service to check subscription status
      → GET /api/internal/subscriptions/access/{orgId}
   3. Validate:
      - Is company blocked? → Throw UnauthorizedException
      - Are allowedSystems empty? → Throw SubscriptionExpiredException
   4. Generate JWT token with allowedSystems claim
       ↓
User receives JWT
       ↓
User makes API request to backend
       ↓
[api-gateway] JwtAuthenticationFilter
   1. Validate JWT token
   2. Extract allowedSystems from JWT claims
   3. Check request URI:
      - /api/companies/** → Requires "GINUMA" in allowedSystems
      - /api/inventory/** → Requires "INVENTORY" in allowedSystems
   4. If access denied → Return 403 Forbidden
   5. If allowed → Forward request to backend service
```

---

## Changes Made

### 1. Identity Service - New DTOs and Exceptions

#### Created Files:

**a) SubscriptionAccessResponse.java**
```java
package com.inventory.identity.dto;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SubscriptionAccessResponse {
    private Long orgId;
    private boolean isBlocked;
    private List<String> allowedSystems;
}
```

**b) UnauthorizedException.java**
```java
@ResponseStatus(HttpStatus.UNAUTHORIZED)
public class UnauthorizedException extends RuntimeException {
    public UnauthorizedException(String message) {
        super(message);
    }
}
```

**c) SubscriptionExpiredException.java**
```java
@ResponseStatus(HttpStatus.FORBIDDEN)
public class SubscriptionExpiredException extends RuntimeException {
    public SubscriptionExpiredException(String message) {
        super(message);
    }
}
```

---

### 2. Identity Service - AuthService.java Updates

#### Added Subscription Check in Login Method

**Location:** `AuthService.login()` method, after user authentication and before JWT generation

**Code Added:**
```java
// ===== SUBSCRIPTION CHECK =====
// Check subscription status before generating JWT
List<String> allowedSystems = null;
if (user.getOrgId() != null) {
    try {
        String subscriptionUrl = "http://subscription-service/api/internal/subscriptions/access/" + user.getOrgId();
        ResponseEntity<SubscriptionAccessResponse> subscriptionResponse = restTemplate.getForEntity(
                subscriptionUrl,
                SubscriptionAccessResponse.class);
        
        if (subscriptionResponse.getBody() != null) {
            SubscriptionAccessResponse subscriptionData = subscriptionResponse.getBody();
            
            // Check if company is blocked
            if (subscriptionData.isBlocked()) {
                throw new UnauthorizedException("Company account is blocked by the administrator.");
            }
            
            // Check if subscription expired (no allowed systems)
            allowedSystems = subscriptionData.getAllowedSystems();
            if (allowedSystems == null || allowedSystems.isEmpty()) {
                throw new SubscriptionExpiredException("Subscription expired. Please make a payment.");
            }
        }
    } catch (UnauthorizedException | SubscriptionExpiredException e) {
        throw e; // Re-throw these specific exceptions
    } catch (Exception e) {
        System.err.println("Warning: Failed to check subscription status for orgId " + user.getOrgId() + ": " + e.getMessage());
        // Continue with login but without allowedSystems - backwards compatibility
    }
}
```

**Updated JWT Token Generation:**
```java
// OLD: tokenProvider.generateToken(authentication, userDetails.getId(), userDetails.getOrgId(), tenantId, userDetails.getBranchId());
String jwt = tokenProvider.generateToken(authentication, userDetails.getId(),
        userDetails.getOrgId(), tenantId, userDetails.getBranchId(), allowedSystems);
```

**What This Does:**
- Makes REST call to subscription-service during login
- Checks if company is blocked → throws 401 Unauthorized
- Checks if subscription expired (empty allowedSystems) → throws 403 Forbidden
- Passes allowedSystems to JWT token generation
- Gracefully handles errors for backwards compatibility

---

### 3. Identity Service - JwtTokenProvider.java Updates

#### Updated generateToken Method Signature

**Before:**
```java
public String generateToken(Authentication authentication, Long userId, Long orgId, 
                           String tenantId, Long branchId)
```

**After:**
```java
public String generateToken(Authentication authentication, Long userId, Long orgId, 
                           String tenantId, Long branchId, List<String> allowedSystems)
```

#### Added allowedSystems Claim

**Code Added:**
```java
// Add allowedSystems claim for subscription enforcement
if (allowedSystems != null && !allowedSystems.isEmpty()) {
    claims.put("allowedSystems", allowedSystems);
}
```

#### Added Helper Method to Extract allowedSystems from Token

**New Method:**
```java
@SuppressWarnings("unchecked")
public List<String> getAllowedSystemsFromToken(String token) {
    Claims claims = Jwts.parserBuilder()
            .setSigningKey(getSigningKey())
            .build()
            .parseClaimsJws(token)
            .getBody();
    
    return claims.get("allowedSystems", List.class);
}
```

**What This Does:**
- JWT tokens now contain an `allowedSystems` claim (e.g., `["GINUMA", "INVENTORY"]`)
- Provides method to extract this claim for validation
- Only includes claim if allowedSystems is not null/empty

---

### 4. API Gateway - JwtAuthenticationFilter.java Updates

#### Added System Access Control Logic

**Code Added in `apply()` method:**
```java
// ===== SUBSCRIPTION ACCESS CONTROL =====
// Check allowedSystems and enforce access to specific system endpoints
@SuppressWarnings("unchecked")
List<String> allowedSystems = claims.get("allowedSystems", List.class);

// Check if user has access to the requested system
if (!isSystemAccessAllowed(path, allowedSystems)) {
    return this.onError(exchange, "Access denied: Subscription does not include this system", HttpStatus.FORBIDDEN);
}
```

#### Added isSystemAccessAllowed() Helper Method

**New Method:**
```java
/**
 * Check if the user has access to the requested system based on allowedSystems in JWT
 * @param path Request URI path
 * @param allowedSystems List of allowed systems from JWT claim
 * @return true if access is allowed, false otherwise
 */
private boolean isSystemAccessAllowed(String path, List<String> allowedSystems) {
    // If no allowedSystems claim exists (legacy tokens or super admin), allow access
    if (allowedSystems == null) {
        logger.warn("No allowedSystems claim found in token - allowing access for backwards compatibility");
        return true;
    }
    
    // Check if request is for Ginuma system (/api/companies/**)
    if (path.startsWith("/api/companies/") || path.equals("/api/companies")) {
        if (!allowedSystems.contains("GINUMA")) {
            logger.warn("Access denied: User does not have GINUMA subscription for path: {}", path);
            return false;
        }
    }
    
    // Check if request is for Inventory system (/api/inventory/**)
    if (path.startsWith("/api/inventory/") || path.equals("/api/inventory")) {
        if (!allowedSystems.contains("INVENTORY")) {
            logger.warn("Access denied: User does not have INVENTORY subscription for path: {}", path);
            return false;
        }
    }
    
    // Check for specific inventory-related endpoints
    if (path.startsWith("/api/product/") || path.startsWith("/api/warehouse/") || 
        path.startsWith("/api/order/") || path.startsWith("/api/supplier/")) {
        if (!allowedSystems.contains("INVENTORY")) {
            logger.warn("Access denied: User does not have INVENTORY subscription for path: {}", path);
            return false;
        }
    }
    
    // Default: allow access if no specific system restriction applies
    return true;
}
```

**What This Does:**
- Extracts `allowedSystems` from JWT token
- Validates each request against allowed systems:
  - `/api/companies/**` → Requires "GINUMA"
  - `/api/inventory/**` → Requires "INVENTORY"
  - `/api/product/**`, `/api/warehouse/**`, `/api/order/**`, `/api/supplier/**` → Requires "INVENTORY"
- Returns 403 Forbidden if user tries to access a system not in their subscription
- Gracefully handles legacy tokens without allowedSystems claim

---

## Login Flow Examples

### Scenario 1: Valid Subscription (Trial or Paid)

**Request:**
```bash
POST /api/auth/login
{
  "username": "admin@acme.com",
  "password": "password123"
}
```

**Internal Flow:**
1. Identity service authenticates user
2. Calls: `GET http://subscription-service/api/internal/subscriptions/access/12345`
3. Response:
```json
{
  "orgId": 12345,
  "isBlocked": false,
  "allowedSystems": ["GINUMA", "INVENTORY"]
}
```
4. Generates JWT with claim: `"allowedSystems": ["GINUMA", "INVENTORY"]`

**Response:**
```json
{
  "accessToken": "eyJhbGciOiJIUzUxMiJ9...",
  "refreshToken": "...",
  "userId": 1,
  "email": "admin@acme.com",
  "orgId": 12345,
  "tenantId": "TENANT-ABC123",
  "roles": ["ROLE_ADMIN"]
}
```

---

### Scenario 2: Company is Blocked

**Internal Flow:**
1. Identity service authenticates user
2. Calls subscription-service
3. Response:
```json
{
  "orgId": 12345,
  "isBlocked": true,
  "allowedSystems": []
}
```
4. Throws `UnauthorizedException`

**Response:**
```json
{
  "timestamp": "2026-03-09T10:30:00",
  "status": 401,
  "error": "Unauthorized",
  "message": "Company account is blocked by the administrator."
}
```

---

### Scenario 3: Subscription Expired

**Internal Flow:**
1. Identity service authenticates user
2. Calls subscription-service
3. Response:
```json
{
  "orgId": 12345,
  "isBlocked": false,
  "allowedSystems": []
}
```
4. Throws `SubscriptionExpiredException`

**Response:**
```json
{
  "timestamp": "2026-03-09T10:30:00",
  "status": 403,
  "error": "Forbidden",
  "message": "Subscription expired. Please make a payment."
}
```

---

## API Request Flow Examples

### Scenario 1: User with GINUMA Subscription Accessing Ginuma Endpoint

**Request:**
```bash
GET /api/companies/12345
Authorization: Bearer eyJhbGciOiJIUzUxMiJ9... (contains allowedSystems: ["GINUMA"])
```

**Result:** ✅ **200 OK** - Request forwarded to company-service

---

### Scenario 2: User with Only GINUMA Subscription Accessing Inventory Endpoint

**Request:**
```bash
GET /api/inventory/products
Authorization: Bearer eyJhbGciOiJIUzUxMiJ9... (contains allowedSystems: ["GINUMA"])
```

**Result:** ❌ **403 Forbidden**
```json
{
  "error": "Forbidden",
  "message": "Access denied: Subscription does not include this system"
}
```

---

### Scenario 3: User with Both Subscriptions

**Request:**
```bash
GET /api/companies/12345
GET /api/inventory/products
Authorization: Bearer eyJhbGciOiJIUzUxMiJ9... (contains allowedSystems: ["GINUMA", "INVENTORY"])
```

**Result:** ✅ **200 OK** for both requests

---

## Testing the Integration

### 1. Start All Services
```powershell
# Start Eureka Server
cd service-discovery
mvn spring-boot:run

# Start Subscription Service
cd subscription-service
mvn spring-boot:run

# Start Identity Service
cd identity-service
mvn spring-boot:run

# Start API Gateway
cd api-gateway
mvn spring-boot:run
```

### 2. Register a New Company (Creates 12-Month Trial)
```bash
POST http://localhost:8091/api/internal/subscriptions/register
Content-Type: application/json

{
  "orgId": 12345,
  "companyName": "Test Company",
  "contactEmail": "admin@test.com"
}
```

### 3. Login and Receive JWT with allowedSystems
```bash
POST http://localhost:8080/api/auth/login
Content-Type: application/json

{
  "username": "admin@test.com",
  "password": "password123"
}
```

### 4. Test Access to Ginuma System
```bash
GET http://localhost:8080/api/companies
Authorization: Bearer <JWT_TOKEN>
```

### 5. Test Access to Inventory System
```bash
GET http://localhost:8080/api/inventory/products
Authorization: Bearer <JWT_TOKEN>
```

### 6. Block Company (Super Admin)
```bash
PUT http://localhost:8091/api/superadmin/subscriptions/companies/12345/block
```

### 7. Try Login Again (Should Fail with 401)
```bash
POST http://localhost:8080/api/auth/login
Content-Type: application/json

{
  "username": "admin@test.com",
  "password": "password123"
}
```

---

## Path Mappings Reference

| URI Pattern | Required System | Description |
|-------------|----------------|-------------|
| `/api/companies/**` | GINUMA | Company management, accounting, payroll |
| `/api/inventory/**` | INVENTORY | General inventory endpoints |
| `/api/product/**` | INVENTORY | Product catalog |
| `/api/warehouse/**` | INVENTORY | Warehouse management |
| `/api/order/**` | INVENTORY | Order processing |
| `/api/supplier/**` | INVENTORY | Supplier management |

**Note:** You can extend the `isSystemAccessAllowed()` method in `JwtAuthenticationFilter` to add more path mappings as needed.

---

## Summary of Changes

| Service | File | Changes |
|---------|------|---------|
| **identity-service** | SubscriptionAccessResponse.java | New DTO for subscription API response |
| **identity-service** | UnauthorizedException.java | New exception for blocked companies |
| **identity-service** | SubscriptionExpiredException.java | New exception for expired subscriptions |
| **identity-service** | AuthService.java | Added REST call to subscription-service, subscription validation logic |
| **identity-service** | JwtTokenProvider.java | Added `allowedSystems` parameter and claim, helper method to extract claim |
| **api-gateway** | JwtAuthenticationFilter.java | Added system access control logic, path-based validation |

---

## Benefits of This Integration

1. **Centralized Subscription Management**: Single source of truth for all subscription data
2. **Real-Time Access Control**: Users are validated on every login and API request
3. **Automatic Trial Management**: 12-month trials enforced automatically
4. **Payment-Based Access**: Subscription extends automatically when payments are approved
5. **Multi-System Support**: Different subscriptions for different ERP systems (Ginuma vs Inventory)
6. **Graceful Degradation**: Backwards compatible with legacy tokens
7. **Detailed Logging**: All access denials are logged for audit purposes
8. **Clear Error Messages**: Users receive clear feedback about blocked accounts or expired subscriptions

---

## Next Steps

1. **Build and Deploy** all three services (subscription-service, identity-service, api-gateway)
2. **Test End-to-End** using the testing guide above
3. **Configure Monitoring** to track subscription validation failures
4. **Update Frontend** to handle 401 (blocked) and 403 (expired) errors gracefully
5. **Create Admin UI** for super-admin payment approval workflow
6. **Set Up Notifications** to alert companies before trial expiration
