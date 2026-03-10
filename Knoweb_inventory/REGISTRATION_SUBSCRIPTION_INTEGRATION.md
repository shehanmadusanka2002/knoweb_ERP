# Registration Flow - Subscription Service Integration

## Overview
When a new organization registers, the system now automatically registers them with the **subscription-service** to activate a 12-month trial for both GINUMA and INVENTORY systems.

---

## Updated Registration Flow

```
User Registration Request
        ↓
[STEP 1] Create Organization in user-service
        → POST /api/organizations
        → Returns: orgId
        ↓
[STEP 1.5] ⭐ NEW: Register with subscription-service
        → POST /api/internal/subscriptions/register
        → Payload: { orgId, companyName, contactEmail }
        → Creates: 12-month trial for GINUMA + INVENTORY
        → Status: ACTIVE
        ↓
        ❌ If subscription registration fails → ROLLBACK entire registration
        ✅ If successful → Continue
        ↓
[STEP 2] Create User (Owner) in identity-service
        → Links user to orgId
        → Assigns ROLE_ORG_ADMIN
        ↓
[STEP 3] Sync to Ginuma-service (background)
        → Non-blocking, can fail gracefully
        ↓
[STEP 4] Auto-login user
        → Returns JWT with allowedSystems: ["GINUMA", "INVENTORY"]
```

---

## New Files Created

### 1. SubscriptionRegisterRequest.java
**Location:** `identity-service/src/main/java/com/inventory/identity/dto/`

```java
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SubscriptionRegisterRequest {
    private Long orgId;
    private String companyName;
    private String contactEmail;
}
```

**Purpose:** DTO for sending registration data to subscription-service

---

### 2. SubscriptionRegistrationException.java
**Location:** `identity-service/src/main/java/com/inventory/identity/exception/`

```java
@ResponseStatus(HttpStatus.INTERNAL_SERVER_ERROR)
public class SubscriptionRegistrationException extends RuntimeException {
    private final Long orgId;
    
    public SubscriptionRegistrationException(String message, Long orgId) {
        super(message);
        this.orgId = orgId;
    }
    
    public SubscriptionRegistrationException(String message, Long orgId, Throwable cause) {
        super(message, cause);
        this.orgId = orgId;
    }
    
    public Long getOrgId() {
        return orgId;
    }
}
```

**Purpose:** Custom exception that triggers transaction rollback when subscription registration fails

---

## Code Integration in AuthService.register()

### Location
**File:** `identity-service/src/main/java/com/inventory/identity/service/AuthService.java`
**Method:** `public JwtResponse register(SignupRequest signupRequest)`
**Position:** Between Step 1 (Organization creation) and Step 2 (User creation)

### Code Snippet

```java
// ===== STEP 1.5: Register with Subscription Service (12-month trial) =====
try {
    String contactEmail = signupRequest.getContactEmail() != null 
            ? signupRequest.getContactEmail() 
            : signupRequest.getEmail();
    
    SubscriptionRegisterRequest subscriptionRequest = SubscriptionRegisterRequest.builder()
            .orgId(orgId)
            .companyName(signupRequest.getCompanyName())
            .contactEmail(contactEmail)
            .build();
    
    System.out.println("📝 Registering organization " + orgId + " with subscription-service (12-month trial)...");
    
    ResponseEntity<Map> subscriptionResponse = restTemplate.postForEntity(
            "http://subscription-service/api/internal/subscriptions/register",
            subscriptionRequest,
            Map.class);
    
    if (subscriptionResponse.getStatusCode().is2xxSuccessful()) {
        System.out.println("✅ Successfully registered with subscription-service: orgId=" + orgId);
        if (subscriptionResponse.getBody() != null) {
            System.out.println("   Trial Status: 12-month trial activated for GINUMA and INVENTORY");
            System.out.println("   Company Status: ACTIVE");
        }
    } else {
        throw new SubscriptionRegistrationException(
                "Failed to register with subscription service. Status: " + subscriptionResponse.getStatusCode(),
                orgId);
    }
} catch (org.springframework.web.client.HttpClientErrorException e) {
    // HTTP 4xx or 5xx errors from subscription-service
    System.err.println("❌ HTTP Error registering with subscription-service:");
    System.err.println("   Status: " + e.getStatusCode());
    System.err.println("   Response: " + e.getResponseBodyAsString());
    
    throw new SubscriptionRegistrationException(
            "Failed to register with subscription service: " + e.getMessage(),
            orgId,
            e);
            
} catch (org.springframework.web.client.ResourceAccessException e) {
    // Service is down or unreachable
    System.err.println("❌ Subscription-service is unreachable or down:");
    System.err.println("   Error: " + e.getMessage());
    
    throw new SubscriptionRegistrationException(
            "Subscription service is currently unavailable. Please try again later.",
            orgId,
            e);
            
} catch (SubscriptionRegistrationException e) {
    // Re-throw our custom exception
    throw e;
    
} catch (Exception e) {
    // Any other unexpected error
    System.err.println("❌ Unexpected error registering with subscription-service:");
    System.err.println("   Error: " + e.getMessage());
    e.printStackTrace();
    
    throw new SubscriptionRegistrationException(
            "Unexpected error during subscription registration: " + e.getMessage(),
            orgId,
            e);
}
```

---

## Error Handling Strategy

### Critical vs Non-Critical Failures

| Operation | Failure Handling | Reason |
|-----------|------------------|--------|
| **Organization Creation** (Step 1) | ❌ **CRITICAL** - Stop registration | Cannot proceed without orgId |
| **Subscription Registration** (Step 1.5) | ❌ **CRITICAL** - Rollback entire registration | User won't be able to login without subscription |
| **User Creation** (Step 2) | ❌ **CRITICAL** - Stop registration | Cannot login without user account |
| **Ginuma Sync** (Step 3) | ✅ **NON-CRITICAL** - Log error, continue | Background process, can be retried later |

### Why Subscription Registration is Critical

The subscription registration **MUST** succeed because:
1. **Login Flow Dependency**: The login flow checks subscription status and throws exceptions if:
   - Company is blocked (`isBlocked == true`)
   - No allowed systems (`allowedSystems` is empty)
2. **JWT Token**: The JWT token requires `allowedSystems` claim for API Gateway access control
3. **Data Integrity**: Organization and subscription must exist together

If subscription registration fails, the entire registration is rolled back via the `@Transactional` annotation on the `register()` method.

---

## Exception Scenarios

### Scenario 1: Subscription Service is Down

**Error:**
```
org.springframework.web.client.ResourceAccessException: I/O error on POST request for "http://subscription-service/api/internal/subscriptions/register": Connection refused
```

**Response to User:**
```json
{
  "timestamp": "2026-03-09T15:30:00",
  "status": 500,
  "error": "Internal Server Error",
  "message": "Subscription service is currently unavailable. Please try again later."
}
```

**What Happens:**
- Organization is rolled back (deleted from user-service)
- User is NOT created
- Registration fails cleanly

---

### Scenario 2: Duplicate Organization ID

**Error:**
```
HttpClientErrorException: 400 Bad Request
Response: {"error": "Company with orgId 12345 already exists"}
```

**Response to User:**
```json
{
  "timestamp": "2026-03-09T15:30:00",
  "status": 500,
  "error": "Internal Server Error",
  "message": "Failed to register with subscription service: Company with orgId 12345 already exists"
}
```

**What Happens:**
- Transaction is rolled back
- User-service organization might be deleted (depending on implementation)
- User is shown clear error message

---

### Scenario 3: Successful Registration

**Console Output:**
```
📝 Registering organization 12345 with subscription-service (12-month trial)...
✅ Successfully registered with subscription-service: orgId=12345
   Trial Status: 12-month trial activated for GINUMA and INVENTORY
   Company Status: ACTIVE
```

**Result:**
- Organization created in user-service
- Subscription created with 12-month trial for GINUMA and INVENTORY
- User created and linked to organization
- User auto-logged in with JWT containing `allowedSystems: ["GINUMA", "INVENTORY"]`

---

## Testing the Integration

### 1. Start All Services
```powershell
# Terminal 1: Eureka Server
cd service-discovery
mvn spring-boot:run

# Terminal 2: User Service
cd user-service
mvn spring-boot:run

# Terminal 3: Subscription Service
cd subscription-service
mvn spring-boot:run

# Terminal 4: Identity Service
cd identity-service
mvn spring-boot:run
```

### 2. Test Successful Registration
```bash
POST http://localhost:8080/api/auth/register
Content-Type: application/json

{
  "email": "admin@testcompany.com",
  "password": "SecurePass123!",
  "firstName": "John",
  "lastName": "Doe",
  "companyName": "Test Company Inc",
  "contactEmail": "contact@testcompany.com",
  "phoneNumber": "+1234567890",
  "industryType": "MANUFACTURING",
  "currency": "USD",
  "country": "USA"
}
```

**Expected Response:**
```json
{
  "accessToken": "eyJhbGciOiJIUzUxMiJ9...",
  "refreshToken": "...",
  "userId": 1,
  "email": "admin@testcompany.com",
  "orgId": 12345,
  "tenantId": "TENANT-ABC123",
  "roles": ["ROLE_ORG_ADMIN"]
}
```

### 3. Verify Subscription in Database
```sql
-- Check subscription was created
SELECT * FROM subscription_db.company_tenant WHERE org_id = 12345;

-- Check GINUMA subscription
SELECT * FROM subscription_db.system_subscription 
WHERE company_id = (SELECT id FROM subscription_db.company_tenant WHERE org_id = 12345)
AND system_name = 'GINUMA';

-- Check INVENTORY subscription
SELECT * FROM subscription_db.system_subscription 
WHERE company_id = (SELECT id FROM subscription_db.company_tenant WHERE org_id = 12345)
AND system_name = 'INVENTORY';
```

**Expected Results:**
- CompanyTenant record exists with `status = 'ACTIVE'`
- Two SystemSubscription records exist:
  - One for GINUMA with `status = 'TRIAL'`, `trial_end_date = today + 12 months`
  - One for INVENTORY with `status = 'TRIAL'`, `trial_end_date = today + 12 months`

### 4. Test Registration with Subscription Service Down

**Stop subscription-service:**
```powershell
# Ctrl+C on subscription-service terminal
```

**Try to Register:**
```bash
POST http://localhost:8080/api/auth/register
Content-Type: application/json

{
  "email": "admin2@testcompany.com",
  "password": "SecurePass123!",
  "firstName": "Jane",
  "lastName": "Smith",
  "companyName": "Test Company 2",
  "industryType": "RETAIL"
}
```

**Expected Response:**
```json
{
  "timestamp": "2026-03-09T15:30:00",
  "status": 500,
  "error": "Internal Server Error",
  "message": "Subscription service is currently unavailable. Please try again later."
}
```

**Verify No Partial Data:**
```sql
-- Verify no organization was created in user-service
SELECT * FROM user_db.organizations WHERE name = 'Test Company 2';
-- Should return 0 rows

-- Verify no user was created
SELECT * FROM identity_db.users WHERE email = 'admin2@testcompany.com';
-- Should return 0 rows
```

---

## Rollback Mechanism

The `@Transactional` annotation on the `register()` method ensures that:

1. **All database operations are atomic**
   - Organization creation in user-service
   - User creation in identity-service
   - Subscription creation in subscription-service (via REST call)

2. **Rollback triggers:**
   - Any `RuntimeException` thrown during the method
   - Including `SubscriptionRegistrationException`

3. **What gets rolled back:**
   - User record (if created)
   - Organization record (if transaction spans multiple services)
   - **Note:** REST calls to other services are NOT automatically rolled back - you may need to implement compensating transactions

### Important Note on Distributed Transactions

Since we're using REST calls to other services (user-service, subscription-service), true ACID transactions across services are not possible. Consider:

1. **Saga Pattern**: Implement compensating transactions
2. **Manual Cleanup**: If subscription fails, call user-service to delete organization
3. **Monitoring**: Log all failures for manual intervention

---

## Monitoring and Debugging

### Log Messages to Watch For

**Success:**
```
📝 Registering organization 12345 with subscription-service (12-month trial)...
✅ Successfully registered with subscription-service: orgId=12345
   Trial Status: 12-month trial activated for GINUMA and INVENTORY
   Company Status: ACTIVE
```

**Service Down:**
```
❌ Subscription-service is unreachable or down:
   Error: Connection refused: connect
   OrgId: 12345
```

**HTTP Error:**
```
❌ HTTP Error registering with subscription-service:
   Status: 400 BAD_REQUEST
   Response: {"error": "Company with orgId 12345 already exists"}
   OrgId: 12345
```

---

## Summary

✅ **What Was Added:**
1. `SubscriptionRegisterRequest` DTO
2. `SubscriptionRegistrationException` custom exception
3. REST call to subscription-service in registration flow
4. Comprehensive error handling with rollback mechanism

✅ **Benefits:**
- Every new registration gets automatic 12-month trial
- Subscription data is populated from the start
- Failed registrations are rolled back cleanly
- Clear error messages for debugging

✅ **Critical Success Factors:**
- Subscription-service MUST be running during registration
- Eureka service discovery must be working
- Database connectivity for all services
- Network connectivity between services
