# Complete ERP Systems Documentation

**Last Updated:** March 9, 2026  
**Author:** System Documentation  
**Version:** 1.0

---

## Table of Contents

1. [System Overview](#1-system-overview)
2. [Knoweb Inventory Management System](#2-knoweb-inventory-management-system)
3. [Ginuma ERP System](#3-ginuma-erp-system)
4. [Knoweb Main (Unified Frontend)](#4-knoweb-main-unified-frontend)
5. [System Integration & SSO](#5-system-integration--sso)
6. [Database Architecture](#6-database-architecture)
7. [Authentication & Security](#7-authentication--security)
8. [API Gateway & Routing](#8-api-gateway--routing)
9. [Deployment Guide](#9-deployment-guide)
10. [Troubleshooting](#10-troubleshooting)

---

## 1. System Overview

Your workspace contains **THREE interconnected systems**:

| System | Type | Purpose | Status | Port(s) |
|--------|------|---------|--------|---------|
| **Knoweb Inventory** | Microservices | Inventory, Orders, Warehousing | ✅ Complete | 8080-8087 |
| **Ginuma ERP** | Monolithic | HR, Payroll, Accounting, CRM | 🔧 Active Dev | 8081, 5176 |
| **Knoweb Main** | Unified Frontend | SSO Portal & Unified Interface | ✅ Complete | 5173 |

### System Relationships

```
┌─────────────────────────────────────────────────────────────┐
│                    Knoweb Main Frontend                      │
│          (Unified Portal with SSO - Port 5173)              │
│    - Organization Registration & Authentication              │
│    - Dashboard Navigation                                    │
│    - Links to both Inventory & Ginuma systems               │
└──────────────┬──────────────────────────┬───────────────────┘
               │                          │
               ▼                          ▼
┌──────────────────────────┐  ┌──────────────────────────┐
│  Knoweb Inventory System │  │    Ginuma ERP System     │
│    (Microservices)       │  │     (Monolithic)         │
│  - API Gateway: 8080     │  │  - Backend: 8081         │
│  - Frontend: 5173        │  │  - Frontend: 5176        │
│  - 9 Microservices       │  │  - Single DB             │
│  - Shared Auth via SSO   │  │  - Shared Auth via SSO   │
└──────────────────────────┘  └──────────────────────────┘
```

---

## 2. Knoweb Inventory Management System

### 2.1 Architecture: **MICROSERVICES**

A distributed system with 9 independent services, API Gateway, and Service Discovery.

### 2.2 Microservices Structure

```
Knoweb_inventory/
├── api-gateway/                    # Port 8080 - Single entry point
├── service-discovery/              # Port 8761 - Eureka Server
├── identity-service/               # Port 8088 - Authentication & Authorization
├── user-service/                   # Port 8086 - User & Organization Management
├── product-service/                # Port 8081 - Product Catalog
├── inventory-service/              # Port 8082 - Stock Management
├── order-service/                  # Port 8083 - Purchase & Sales Orders
├── warehouse-service/              # Port 8084 - Warehouse Operations
├── supplier-service/               # Port 8085 - Supplier Management
├── catalog-service/                # Port 8089 - Dynamic Catalogs
├── notification-service/           # Port 8087 - Email/SMS Notifications
├── reporting-service/              # Port 8090 - Reports & Analytics
└── inventory-frontend/             # Port 5173 - React Application
```

### 2.3 Databases

Each service has its **own dedicated database** (Database-per-Service pattern):

| Service | Database | Key Tables |
|---------|----------|------------|
| identity-service | `identity_db` | users, roles, refresh_tokens, organizations |
| user-service | `user_db` | organizations, branches |
| product-service | `product_db` | products, categories, brands |
| inventory-service | `inventory_db` | inventory_items, stock_movements |
| order-service | `order_db` | purchase_orders, sales_orders, order_items |
| warehouse-service | `warehouse_db` | warehouses, warehouse_zones |
| supplier-service | `supplier_db` | suppliers, supplier_contacts |
| notification-service | `notification_db` | notifications, email_logs |
| catalog-service | `catalog_db` | custom_fields, field_mappings |
| reporting-service | `reporting_db` | reports, audit_logs |

### 2.4 Technology Stack

#### Backend
- **Framework:** Spring Boot 3.2.0 (Java 17)
- **Service Discovery:** Netflix Eureka
- **API Gateway:** Spring Cloud Gateway
- **Security:** Spring Security + JWT
- **Database:** MySQL 8.0
- **ORM:** Spring Data JPA
- **Communication:** RestTemplate (Load Balanced)
- **Build Tool:** Maven

#### Frontend
- **Framework:** React 18.3.1
- **Build Tool:** Vite 6.0.3
- **Routing:** React Router DOM 7.1.1
- **Styling:** Tailwind CSS 3.4.17
- **HTTP Client:** Axios 1.7.9
- **State Management:** Context API
- **Charts:** Recharts
- **Icons:** Lucide React

### 2.5 Key Features

#### ✅ Authentication & Authorization
- JWT-based authentication
- Role-based access control (RBAC)
- Multi-tenant organization support
- Refresh token mechanism
- Password encryption (BCrypt)

#### ✅ Product Management
- Product catalog with categories
- Brand management
- Pharmacy-specific features
- Product variants & pricing
- Barcode support

#### ✅ Inventory Management
- Real-time stock tracking
- Stock movements (IN/OUT)
- Low stock alerts
- Batch/Lot tracking
- Multiple warehouse support

#### ✅ Order Management (Purchase & Sales)
- Purchase order creation
- Sales order processing
- Order approval workflows
- Order status tracking
- Supplier management integration

#### ✅ Warehouse Management
- Multiple warehouse support
- Warehouse zones
- Stock transfers between warehouses
- Warehouse capacity management

#### ✅ Supplier Management
- Supplier directory
- Contact management
- Supplier performance tracking
- Payment terms

#### ✅ Reporting & Analytics
- Inventory reports
- Sales reports
- Purchase reports
- Audit trails
- Custom report generation

#### ✅ Notifications
- Email notifications
- System notifications
- Order status updates
- Stock alerts

### 2.6 Industry Vertical Support

The system supports multiple industry types:

| Industry | Specific Features |
|----------|-------------------|
| **PHARMACY** | Drug tracking, Expiry management, Prescription handling |
| **RETAIL** | POS integration, Customer loyalty, Multi-store |
| **MANUFACTURING** | Bill of Materials, Production orders, Raw materials |
| **ECOMMERCE** | Online catalog, Order fulfillment, Shipping integration |
| **HEALTHCARE** | Medical supplies, Equipment tracking, Regulatory compliance |
| **CONSTRUCTION** | Project materials, Equipment rental, Site tracking |
| **FOOD_BEVERAGE** | Recipe management, Expiry tracking, Temperature monitoring |
| **LOGISTICS** | Fleet management, Route optimization, Delivery tracking |
| **GENERAL** | Standard inventory features |

### 2.7 API Gateway Routes

All requests go through `http://localhost:8080`

**Public Routes (No Auth Required):**
- `POST /api/auth/login` - User login
- `POST /api/auth/register` - Organization registration
- `POST /api/auth/refresh` - Token refresh
- `POST /api/organizations` - Organization creation
- `GET /api/organizations/logo/**` - Logo access
- `GET /uploads/**` - Static file access

**Protected Routes (JWT Required):**
- `/api/users/**` - User management
- `/api/products/**` - Product operations
- `/api/inventory/**` - Inventory operations
- `/api/orders/**` - Order management
- `/api/warehouses/**` - Warehouse operations
- `/api/suppliers/**` - Supplier management
- `/api/organizations/**` - Organization details
- `/api/branches/**` - Branch management
- `/api/notifications/**` - Notifications
- `/api/reports/**` - Reports & analytics
- `/api/catalog/**` - Catalog management

**Ginuma Integration Routes:**
- `/api/companies/**` - Forward to Ginuma
- `/api/employees/**` - Forward to Ginuma
- `/api/superadmin/**` - Forward to Ginuma
- `/api/{companyId}/departments/**` - Forward to Ginuma
- `/api/{companyId}/designations/**` - Forward to Ginuma

---

## 3. Ginuma ERP System

### 3.1 Architecture: **MONOLITHIC**

Single Spring Boot application with all modules integrated.

### 3.2 Project Structure

```
Ginuma_new_updates/
├── ginum-backend-main/             # Port 8081 - Spring Boot Backend
│   └── src/main/java/com/example/GinumApps/
│       ├── controller/             # REST Controllers
│       ├── service/                # Business Logic
│       ├── repository/             # Data Access Layer
│       ├── model/                  # Entity Classes
│       ├── dto/                    # Data Transfer Objects
│       ├── enums/                  # Enumerations
│       ├── exception/              # Exception Handling
│       └── config/                 # Configuration Classes
└── ginum-frontend-main/            # Port 5176 - React Frontend
    └── src/
        ├── components/             # Reusable Components
        ├── pages/                  # Page Components
        ├── services/               # API Services
        ├── context/                # React Context
        ├── utils/                  # Utilities
        └── routes/                 # Routing Configuration
```

### 3.3 Database: Single Database

Database: `ginum_apps` (MySQL)

**Core Tables:**
- `company_tbl` - Company master data
- `department` - Organizational departments
- `designation` - Job positions
- `employee` - Employee records
- `app_user` - System users
- `employee_salary` - Salary information
- `payroll` - Payroll records
- `payroll_deduction` - Deductions
- `account` - Chart of accounts
- `journal_entry` - Accounting entries
- `item` - Product/Service items
- `customer` - Customer master
- `supplier` - Supplier master
- `sales_order` - Sales orders
- `purchase_order` - Purchase orders
- `quotation` - Sales quotations
- `project` - Project management
- `country` - Country master
- `currency` - Currency master
- `bank_account` - Bank accounts
- `money_transaction` - Cash/Bank transactions
- `aged_receivables` - AR aging
- `aged_payables` - AP aging

### 3.4 Technology Stack

#### Backend
- **Framework:** Spring Boot 3.4.2 (Java 17)
- **Security:** Spring Security + JWT
- **Database:** MySQL 8.0 (Single DB)
- **ORM:** Spring Data JPA (Hibernate)
- **API Documentation:** Springdoc OpenAPI
- **Email:** Spring Boot Mail
- **Build Tool:** Maven
- **Utilities:** Lombok

#### Frontend
- **Framework:** React 18
- **Build Tool:** Vite 6.0.1
- **Routing:** React Router v7.1.1
- **Styling:** Tailwind CSS + Material-UI + Styled Components
- **HTTP Client:** Axios
- **Charts:** Chart.js, react-chartjs-2
- **Alerts:** SweetAlert2
- **Icons:** React Icons, Lucide React, Heroicons
- **Date Picker:** react-datepicker
- **PDF Generation:** jspdf, html2canvas

### 3.5 Modules & Features

#### ✅ Super Admin Module
- Company registration approval
- Subscription package management
- System-wide dashboard
- Company management (CRUD)
- Organization sync with Knoweb Inventory

**Key API Endpoints:**
- `GET /api/superadmin/companies` - List all companies
- `POST /api/superadmin/companies/approve/{id}` - Approve company
- `POST /api/superadmin/companies/sync` - Sync organization from Inventory
- `PUT /api/superadmin/companies/{id}/privilege` - Set privileges

#### ✅ Company Management
- Company profile
- Company registration
- Logo upload (stored as BLOB)
- BR report upload
- Company settings
- Multi-currency support
- Tax configuration (VAT, TIN)

**Company Categories:**
- Education and EdTech
- Finance
- Creative and Design
- Real Estate and Property Management
- Construction and Engineering
- Hospitality and Tourism
- IT and Technology
- Marketing and E-Commerce
- Manufacturing and Logistics
- Healthcare and Life Sciences
- Professional Services

#### ✅ Human Resources (HR)
**Department Management:**
- Create/Update/Delete departments
- Department hierarchy
- Active/Inactive status

**Designation Management:**
- Job titles and positions
- Designation levels
- Salary grades

**Employee Management:**
- Employee onboarding
- Personal information
- Emergency contacts
- Document management
- Employment history
- Department & designation assignment

**Payroll Management:**
- Salary structure
- Payroll processing
- Payroll items (earnings/deductions)
- Payroll deductions
- Payroll reports

#### ⚠️ Accounting Module (Partial)
**Chart of Accounts:**
- Account creation (Assets, Liabilities, Equity, Income, Expenses)
- Account hierarchy
- Account groups

**Journal Entries:**
- Manual journal entries
- Debit/Credit validation
- Posting to ledger

**Accounts Receivable:**
- Customer invoices
- Payment tracking
- Aged receivables

**Accounts Payable:**
- Supplier bills
- Payment processing
- Aged payables

**Bank & Cash:**
- Bank account management
- Cash transactions
- Bank reconciliation

#### ⚠️ Inventory Module (Partial)
- Item master
- Item categories
- Stock tracking
- Purchase orders
- Sales orders

#### ⚠️ CRM Module (Partial)
- Customer management
- Quotation management
- Sales pipeline

#### ⚠️ Project Management (Partial)
- Project creation
- Task management
- Time tracking
- Project costing

### 3.6 Authentication & Roles

**Roles:**
- `ROLE_SUPER_ADMIN` - System administrator
  - Full access to all companies
  - Company approval/rejection
  - Package management
  
- `ROLE_COMPANY` - Company administrator
  - Access to own company data only
  - Employee management
  - Payroll processing
  - Accounting operations

**Authentication Flow:**
1. User registers company (through Knoweb Inventory)
2. Organization auto-syncs to Ginuma
3. Super admin approves company
4. Company users can login
5. JWT token issued
6. Token stored in sessionStorage
7. Token sent in Authorization header

### 3.7 API Endpoints (Ginuma-specific)

**Company Management:**
- `GET /api/companies/{companyId}` - Get company profile
- `POST /api/companies/{companyId}/logo` - Upload company logo
- `DELETE /api/companies/{companyId}/logo` - Delete logo
- `GET /api/companies/{id}/brReport` - Download BR report

**Departments:**
- `GET /api/{companyId}/departments` - List departments
- `POST /api/{companyId}/departments` - Create department
- `PUT /api/{companyId}/departments/{id}` - Update department
- `DELETE /api/{companyId}/departments/{id}` - Delete department

**Designations:**
- `GET /api/{companyId}/designations` - List designations
- `POST /api/{companyId}/designations` - Create designation
- `PUT /api/{companyId}/designations/{id}` - Update designation
- `DELETE /api/{companyId}/designations/{id}` - Delete designation

**Employees:**
- `GET /api/employees/{companyId}` - List employees
- `POST /api/employees/{companyId}` - Add employee
- `PUT /api/employees/{companyId}/{id}` - Update employee
- `DELETE /api/employees/{companyId}/{id}` - Delete employee

**Payroll:**
- `GET /api/companies/{companyId}/payroll` - List payroll records
- `POST /api/companies/{companyId}/payroll` - Process payroll

**Accounts:**
- `GET /api/companies/{companyId}/accounts` - Chart of accounts
- `POST /api/companies/{companyId}/accounts` - Create account

**Journal Entries:**
- `GET /api/companies/{companyId}/journal-entries` - List entries
- `POST /api/companies/{companyId}/journal-entries` - Create entry

---

## 4. Knoweb Main (Unified Frontend)

### 4.1 Purpose

**Unified SSO Portal** that provides:
1. Single registration point
2. Centralized authentication
3. Dashboard with links to both systems
4. Organization management
5. User profile management

### 4.2 Project Structure

```
knoweb main/
├── src/
│   ├── components/
│   │   ├── Auth/              # Login, Register components
│   │   ├── Dashboard/         # Main dashboard
│   │   ├── Navigation/        # Navbar, Sidebar
│   │   └── Profile/           # User profile
│   ├── context/
│   │   └── AuthContext.tsx    # Authentication state
│   ├── services/
│   │   └── api.ts             # API client
│   ├── pages/
│   │   ├── Login.tsx
│   │   ├── Register.tsx
│   │   ├── Dashboard.tsx
│   │   └── Profile.tsx
│   └── App.tsx
├── public/
├── package.json
├── vite.config.ts
├── tsconfig.json
├── DEPLOYMENT.md
├── SSO_INTEGRATION_GUIDE.md
└── COMPLETE_SYSTEM_DOCUMENTATION.md
```

### 4.3 Features

#### ✅ Single Sign-On (SSO)
- Register once, access both systems
- Shared authentication token
- Session management across systems
- Automatic token refresh

#### ✅ Organization Registration
- Company information
- Contact details
- Tax registration (VAT, TIN)
- Industry type selection
- Logo upload
- Address details

#### ✅ User Authentication
- Email/password login
- JWT token management
- Remember me functionality
- Logout across all systems

#### ✅ Unified Dashboard
- Quick access to Inventory system
- Quick access to Ginuma ERP
- Organization overview
- User statistics
- Navigation hub

#### ✅ Profile Management
- User profile editing
- Company logo update
- Contact information
- Organization details

### 4.4 Technology Stack

- **Framework:** React 18 + TypeScript
- **Build Tool:** Vite 6.0.1
- **Routing:** React Router v7
- **HTTP Client:** Axios
- **Styling:** Tailwind CSS + Custom CSS
- **Icons:** Lucide React, Heroicons

### 4.5 Integration with Backend Systems

**API Endpoints Used:**
- `POST /api/auth/register` → identity-service
- `POST /api/auth/login` → identity-service
- `POST /api/auth/refresh` → identity-service
- `GET /api/organizations/{id}` → user-service
- `POST /api/organizations/logo/upload` → user-service

**Data Flow:**
```
1. User registers in Knoweb Main
   ↓
2. Organization created in user-service
   ↓
3. User created in identity-service
   ↓
4. Auto-sync triggered to Ginuma
   ↓
5. Company created in Ginuma database
   ↓
6. User can access both systems
```

---

## 5. System Integration & SSO

### 5.1 Organization Sync Flow

When a new organization registers:

```
┌────────────────────────────────────────────────────────────────────┐
│                     New Organization Registration                   │
│                     (via Knoweb Main or Inventory)                  │
└─────────────────────────────┬──────────────────────────────────────┘
                              │
                              ▼
                    ┌──────────────────┐
                    │  identity-service │
                    │  /api/auth/register│
                    └──────────┬─────────┘
                              │
        ┌─────────────────────┴─────────────────────┐
        │                                           │
        ▼                                           ▼
┌──────────────┐                           ┌──────────────┐
│ user-service │                           │ Auto-Sync to │
│ Create Org   │                           │ Ginuma       │
│ (user_db)    │                           │ (ginum_apps) │
└──────────────┘                           └──────────────┘
        │                                           │
        │                                           ▼
        │                                   ┌──────────────┐
        │                                   │ Company Data │
        │                                   │ - ID matches │
        │                                   │ - Logo synced│
        │                                   │ - Category   │
        └───────────────────────────────────┤ - Status:    │
                                            │   Pending    │
                                            └──────────────┘
```

**Sync Process:**
1. **Organization Created** in user-service (user_db)
2. **User Created** in identity-service with orgId
3. **Auto-Sync Triggered** by identity-service
4. **POST Request** to `ginuma-service/api/superadmin/companies/sync`
5. **Company Created** in Ginuma with matching company_id = orgId
6. **Logo Downloaded** from Knoweb Inventory (if exists)
7. **Industry Type Mapped** to Company Category
8. **Status Set** to Pending (awaits super admin approval)

### 5.2 Authentication Flow (SSO)

**Login Process:**

```
1. User enters credentials in Knoweb Main
   ↓
2. POST /api/auth/login → identity-service
   ↓
3. identity-service validates credentials
   ↓
4. Fetch organization details from user-service
   ↓
5. Generate JWT token with:
   - userId
   - email
   - orgId
   - tenantId
   - branchId
   - industryType
   - roles
   - companyLogo (base64)
   ↓
6. Return token + refreshToken + user data
   ↓
7. Frontend stores in sessionStorage:
   - auth_token
   - companyId
   - companyLogo
   - tenantId
   - role
   ↓
8. User can access:
   - Knoweb Inventory (localhost:5173)
   - Ginuma ERP (localhost:5176)
   - Both use same session data
```

**Cross-System Authentication:**
- Both frontends read from the same sessionStorage
- API Gateway validates JWT for all requests
- Token contains orgId which maps to companyId in Ginuma
- No need to login separately

### 5.3 Shared Data Elements

**Organization/Company Relationship:**

| Knoweb Inventory | Ginuma ERP | Relationship |
|------------------|------------|--------------|
| Organization (ID: 47) | Company (ID: 47) | Same ID, synced |
| organizations table (user_db) | company_tbl (ginum_apps) | 1:1 mapping |
| orgId in JWT | companyId in session | Direct match |
| Organization name | Company name | Synced |
| Industry type | Company category | Mapped |
| Logo (logoUrl) | Logo (BLOB) | Downloaded & stored |

**User Data Sharing:**
- JWT token contains orgId
- Both systems use orgId/companyId for data filtering
- Users see their organization's data only (multi-tenancy)
- Roles determine access level

### 5.4 Industry Type to Company Category Mapping

| Knoweb Inventory Industry | Ginuma Company Category |
|---------------------------|------------------------|
| PHARMACY | Healthcare and Life Sciences |
| RETAIL | Marketing and E-Commerce |
| MANUFACTURING | Manufacturing and Logistics |
| ECOMMERCE | Marketing and E-Commerce |
| HEALTHCARE | Healthcare and Life Sciences |
| CONSTRUCTION | Construction and Engineering |
| FOOD_BEVERAGE | Hospitality and Tourism |
| LOGISTICS | Manufacturing and Logistics |
| GENERAL | Professional Services |

---

## 6. Database Architecture

### 6.1 Knoweb Inventory Databases

**10 Separate Databases** (Microservices Pattern):

```sql
-- Identity & Authentication
CREATE DATABASE identity_db;      -- users, roles, refresh_tokens, organizations
CREATE DATABASE user_db;          -- organizations, branches, user profiles

-- Core Business
CREATE DATABASE product_db;       -- products, categories, brands
CREATE DATABASE inventory_db;     -- inventory_items, stock_movements
CREATE DATABASE order_db;         -- purchase_orders, sales_orders
CREATE DATABASE warehouse_db;     -- warehouses, zones, stock_locations
CREATE DATABASE supplier_db;      -- suppliers, contacts, payment_terms

-- Support Services
CREATE DATABASE notification_db;  -- notifications, email_logs
CREATE DATABASE catalog_db;       -- custom_fields, field_mappings
CREATE DATABASE reporting_db;     -- reports, audit_logs, analytics
```

### 6.2 Ginuma ERP Database

**Single Database** (Monolithic Pattern):

```sql
CREATE DATABASE ginum_apps;

-- Key Tables:
-- Company & Setup
-- - company_tbl, country, currency, subscription_package

-- HR & Payroll
-- - department, designation, employee, app_user
-- - employee_salary, payroll, payroll_item, payroll_deduction

-- Accounting
-- - account, journal_entry, money_transaction
-- - bank_account, aged_receivables, aged_payables

-- Inventory & Sales
-- - item, customer, supplier
-- - sales_order, purchase_order, quotation

-- Project Management
-- - project, project_task, time_entry
```

### 6.3 Key Database Relationships

**identity_db.users ←→ identity_db.organizations:**
- User has orgId (FK to organizations.id)
- Multi-tenant isolation

**user_db.organizations → ginum_apps.company_tbl:**
- organizations.id = company_tbl.company_id
- Synced via API

**ginum_apps.company_tbl → ginum_apps.employee:**
- employee.company_id (FK to company_tbl)
- Company-specific HR data

**ginum_apps.company_tbl → ginum_apps.account:**
- account.company_id (FK to company_tbl)
- Company-specific chart of accounts

---

## 7. Authentication & Security

### 7.1 JWT Token Structure

**Token Payload:**
```json
{
  "sub": "user@example.com",
  "userId": 123,
  "orgId": 47,
  "tenantId": "TENANT-ABC123",
  "branchId": 1,
  "iat": 1709999999,
  "exp": 1710003599
}
```

**Token Generation:**
- Issuer: identity-service
- Algorithm: HS256
- Secret: Configured in application.properties
- Expiry: 1 hour
- Refresh Token: 7 days

### 7.2 Security Configuration

**API Gateway (Knoweb Inventory):**
- All requests go through gateway (8080)
- JWT validation via JwtAuthenticationFilter
- Public routes: /api/auth/**, /uploads/**, /api/organizations/logo/**
- Protected routes: All others require valid JWT

**Ginuma Backend:**
- No direct external access (only via API Gateway)
- JWT validation in controllers
- Role-based access via @PreAuthorize
- Session-based company filtering

### 7.3 Password Security

- **Hashing:** BCrypt with strength 10
- **Storage:** Hashed in identity_db.users.password
- **Validation:** Spring Security handles comparison
- **Reset:** Token-based password reset flow

### 7.4 Multi-Tenancy Security

**Knoweb Inventory:**
- Each request includes orgId from JWT
- Repositories filter by orgId automatically
- Users see only their organization's data

**Ginuma ERP:**
- CompanyId stored in sessionStorage
- All API calls include companyId in path
- Database queries filter by company_id
- Super admin can access all companies

---

## 8. API Gateway & Routing

### 8.1 Spring Cloud Gateway Configuration

**Gateway Config (GatewayConfig.java):**

```java
@Configuration
public class GatewayConfig {
    @Bean
    public RouteLocator customRouteLocator(RouteLocatorBuilder builder) {
        return builder.routes()
            // Public routes (no JWT needed)
            .route("auth-public", r -> r.path("/api/auth/**")
                .uri("lb://identity-service"))
            
            .route("logo-upload", r -> r.path("/api/organizations/logo/**")
                .uri("lb://user-service"))
            
            .route("static-files", r -> r.path("/uploads/**")
                .uri("lb://user-service"))
                
            // Protected routes (JWT required)
            .route("users", r -> r.path("/api/users/**")
                .filters(f -> f.filter(jwtAuthenticationFilter))
                .uri("lb://user-service"))
            
            .route("products", r -> r.path("/api/products/**")
                .filters(f -> f.filter(jwtAuthenticationFilter))
                .uri("lb://product-service"))
                
            // Ginuma routes
            .route("ginuma-companies", r -> r.path("/api/companies/**")
                .filters(f -> f.filter(jwtAuthenticationFilter))
                .uri("lb://ginuma-service"))
            
            .route("ginuma-departments", r -> r.path("/api/*/departments/**")
                .filters(f -> f.filter(jwtAuthenticationFilter))
                .uri("lb://ginuma-service"))
            
            .build();
    }
}
```

### 8.2 Service Discovery

**Eureka Server (service-discovery):**
- Port: 8761
- Dashboard: http://localhost:8761
- Registers all microservices
- Enables load-balanced routing

**Registered Services:**
- IDENTITY-SERVICE
- USER-SERVICE
- PRODUCT-SERVICE
- INVENTORY-SERVICE
- ORDER-SERVICE
- WAREHOUSE-SERVICE
- SUPPLIER-SERVICE
- NOTIFICATION-SERVICE
- CATALOG-SERVICE
- REPORTING-SERVICE
- GINUMA-SERVICE

### 8.3 Load Balancing

**RestTemplate Configuration:**
```java
@Bean
@LoadBalanced
public RestTemplate restTemplate() {
    return new RestTemplate();
}
```

- Automatic load balancing via Ribbon
- Service names resolved via Eureka
- Example: `http://user-service/api/organizations/1`

---

## 9. Deployment Guide

### 9.1 Prerequisites

**Software Requirements:**
- Java 17+
- Node.js 18+
- MySQL 8.0+
- Maven 3.8+
- Git

**Environment Setup:**
```bash
# Verify Java
java -version

# Verify Node
node -version
npm -version

# Verify Maven
mvn -version

# Verify MySQL
mysql --version
```

### 9.2 Database Setup

**Step 1: Create Databases**

```sql
-- Knoweb Inventory Databases
CREATE DATABASE identity_db;
CREATE DATABASE user_db;
CREATE DATABASE product_db;
CREATE DATABASE inventory_db;
CREATE DATABASE order_db;
CREATE DATABASE warehouse_db;
CREATE DATABASE supplier_db;
CREATE DATABASE notification_db;
CREATE DATABASE catalog_db;
CREATE DATABASE reporting_db;

-- Ginuma ERP Database
CREATE DATABASE ginum_apps;
```

**Step 2: Configure Database Credentials**

Update `application.properties` in each service:

```properties
spring.datasource.url=jdbc:mysql://localhost:3306/database_name
spring.datasource.username=root
spring.datasource.password=your_password
spring.jpa.hibernate.ddl-auto=update
```

### 9.3 Backend Deployment (Knoweb Inventory)

**Start Order (Important!):**

```bash
# 1. Service Discovery (MUST START FIRST)
cd Knoweb_inventory/service-discovery
mvn spring-boot:run
# Wait for: http://localhost:8761

# 2. Core Services (in parallel)
cd Knoweb_inventory/identity-service
mvn spring-boot:run   # Port 8088

cd Knoweb_inventory/user-service
mvn spring-boot:run   # Port 8086

# 3. Business Services (in parallel)
cd Knoweb_inventory/product-service
mvn spring-boot:run   # Port 8081

cd Knoweb_inventory/inventory-service
mvn spring-boot:run   # Port 8082

cd Knoweb_inventory/order-service
mvn spring-boot:run   # Port 8083

cd Knoweb_inventory/warehouse-service
mvn spring-boot:run   # Port 8084

cd Knoweb_inventory/supplier-service
mvn spring-boot:run   # Port 8085

# 4. Support Services
cd Knoweb_inventory/notification-service
mvn spring-boot:run   # Port 8087

cd Knoweb_inventory/catalog-service
mvn spring-boot:run   # Port 8089

cd Knoweb_inventory/reporting-service
mvn spring-boot:run   # Port 8090

# 5. API Gateway (MUST START LAST)
cd Knoweb_inventory/api-gateway
mvn spring-boot:run   # Port 8080
```

**Verify Services:**
- Eureka Dashboard: http://localhost:8761
- Should show all services as "UP"

### 9.4 Backend Deployment (Ginuma ERP)

```bash
cd Ginuma_new_updates/ginum-backend-main
mvn clean package -DskipTests
mvn spring-boot:run    # Port 8081
```

**Note:** Register Ginuma as `GINUMA-SERVICE` in Eureka (add to application.properties):
```properties
eureka.client.service-url.defaultZone=http://localhost:8761/eureka/
spring.application.name=ginuma-service
```

### 9.5 Frontend Deployment

**Knoweb Inventory Frontend:**
```bash
cd Knoweb_inventory/inventory-frontend
npm install
npm run dev    # Port 5173
```

**Ginuma Frontend:**
```bash
cd Ginuma_new_updates/ginum-frontend-main
npm install
npm run dev    # Port 5176
```

**Knoweb Main (SSO Portal):**
```bash
cd knoweb main
npm install
npm run dev    # Port 5173 (or different if conflict)
```

### 9.6 Production Build

**Frontend:**
```bash
# Build for production
npm run build

# Output in dist/ folder
# Deploy to web server (Nginx, Apache, etc.)
```

**Backend:**
```bash
# Create JAR files
mvn clean package -DskipTests

# Run JAR
java -jar target/service-name-0.0.1-SNAPSHOT.jar

# With specific profile
java -jar -Dspring.profiles.active=prod target/service-name.jar
```

### 9.7 Docker Deployment (Optional)

See `DEPLOY_GUIDE.md` and `docker-compose.yml` files in Knoweb_inventory folder.

---

## 10. Troubleshooting

### 10.1 Common Issues

#### Issue: Services not registering with Eureka

**Solution:**
1. Ensure Eureka server started first
2. Check `eureka.client.service-url.defaultZone` in application.properties
3. Verify network connectivity to port 8761
4. Check service logs for registration errors

#### Issue: 404 Not Found for API requests

**Solution:**
1. Verify API Gateway is running (port 8080)
2. Check route configuration in GatewayConfig.java
3. Ensure service is registered in Eureka
4. Check JWT token is included in request headers
5. Review Gateway logs for routing errors

#### Issue: JWT Token Invalid

**Solution:**
1. Verify token hasn't expired
2. Check JWT secret matches between services
3. Refresh token using /api/auth/refresh
4. Clear sessionStorage and login again
5. Verify Authorization header format: `Bearer <token>`

#### Issue: Organization not syncing to Ginuma

**Solution:**
1. Check identity-service logs for sync errors
2. Verify Ginuma service is registered in Eureka
3. Check API Gateway has routes for /api/superadmin/**
4. Ensure RestTemplate is LoadBalanced
5. Check database connectivity
6. Review CompanyService.syncFromOrganization() logs

#### Issue: Company Logo not displaying

**Solution:**
1. Verify /uploads/** route in API Gateway
2. Check user-service WebMvcConfig for static resource serving
3. Ensure logo file exists in uploads/logos/ folder
4. Check sessionStorage for companyLogo value
5. Verify frontend is using correct API Base URL
6. For Ginuma: Check if logo bytes exist in company_tbl.company_logo

#### Issue: CORS Errors

**Solution:**
1. Check CorsConfig in API Gateway
2. Add frontend origin to allowed origins list
3. Verify cors configuration allows credentials
4. Check browser console for exact error
5. Ensure preflight OPTIONS requests are handled

#### Issue: Database Connection Failed

**Solution:**
1. Verify MySQL is running
2. Check database credentials in application.properties
3. Ensure database exists: `SHOW DATABASES;`
4. Check MySQL user permissions
5. Verify port 3306 is not blocked by firewall

#### Issue: Port Already in Use

**Solution:**
```bash
# Windows - Find and kill process
netstat -ano | findstr :8080
taskkill /PID <process_id> /F

# Linux/Mac
lsof -ti:8080 | xargs kill -9
```

### 10.2 Debugging Tips

**Enable Debug Logging:**
```properties
# application.properties
logging.level.root=DEBUG
logging.level.com.inventory=DEBUG
logging.level.com.example.GinumApps=DEBUG
logging.level.org.springframework.cloud.gateway=DEBUG
```

**Check Service Health:**
```bash
# Actuator endpoints (if enabled)
curl http://localhost:8080/actuator/health
curl http://localhost:8088/actuator/health
```

**View Eureka Registry:**
```bash
curl http://localhost:8761/eureka/apps
```

**Test JWT Token:**
```bash
# Decode JWT (jwt.io)
# Or use command line:
echo "<token>" | cut -d. -f2 | base64 -d
```

**Database Queries:**
```sql
-- Check organizations
SELECT * FROM user_db.organizations;

-- Check users
SELECT * FROM identity_db.users;

-- Check companies in Ginuma
SELECT * FROM ginum_apps.company_tbl;

-- Verify sync (matching IDs)
SELECT o.id, o.name, c.company_id, c.company_name 
FROM user_db.organizations o
LEFT JOIN ginum_apps.company_tbl c ON o.id = c.company_id;
```

### 10.3 Performance Optimization

**Database:**
- Add indexes on frequently queried columns (orgId, companyId, userId)
- Use database connection pooling (HikariCP)
- Optimize N+1 queries with JOIN FETCH

**API Gateway:**
- Enable response caching for static content
- Configure rate limiting
- Use Redis for distributed caching

**Frontend:**
- Lazy load components and routes
- Implement pagination for large datasets
- Use React.memo for expensive components
- Optimize image sizes (compress logos)

---

## 11. Key Files & Configuration

### 11.1 Important Configuration Files

**Knoweb Inventory:**
```
api-gateway/src/main/resources/application.properties
api-gateway/src/main/java/com/inventory/gateway/config/
  - GatewayConfig.java          # Route definitions
  - CorsConfig.java             # CORS settings
  - JwtAuthenticationFilter.java # JWT validation

identity-service/src/main/resources/application.properties
identity-service/src/main/java/com/inventory/identity/
  - service/AuthService.java    # Login, register, token generation
  - config/SecurityConfig.java  # Security settings
  - filter/JwtTokenProvider.java # JWT generation

user-service/src/main/resources/application.properties
user-service/src/main/java/com/inventory/user/
  - model/Organization.java     # Organization entity
  - controller/OrganizationController.java # Org APIs
  - config/WebMvcConfig.java    # Static resource serving
```

**Ginuma ERP:**
```
ginum-backend-main/src/main/resources/application.properties
ginum-backend-main/src/main/java/com/example/GinumApps/
  - service/CompanyService.java # Sync logic, company operations
  - controller/CompanyController.java # Company APIs
  - model/Company.java          # Company entity
  - dto/CompanyResponseDto.java # Response structure
```

**Frontends:**
```
inventory-frontend/src/
  - context/AuthContext.jsx     # Auth state management
  - services/authService.js     # API calls
  - components/Sidebar.jsx      # Navigation with logo

ginum-frontend-main/src/
  - context/AuthContext.tsx     # Auth state
  - utils/api.ts                # Axios instance
  - pages/CompanyProfile/       # Profile page

knoweb main/src/
  - context/AuthContext.tsx     # Shared auth
  - pages/Dashboard.tsx         # SSO portal
  - SSO_INTEGRATION_GUIDE.md    # SSO documentation
```

### 11.2 Environment Variables

Create `.env` files in frontend projects:

```env
# inventory-frontend/.env
VITE_API_BASE_URL=http://localhost:8080
VITE_GINUMA_URL=http://localhost:5176

# ginum-frontend-main/.env
VITE_API_URL=http://localhost:8080
VITE_INVENTORY_URL=http://localhost:5173

# knoweb main/.env
VITE_API_BASE_URL=http://localhost:8080
VITE_INVENTORY_URL=http://localhost:5173
VITE_GINUMA_URL=http://localhost:5176
```

---

## 12. Future Enhancements

### 12.1 Knoweb Inventory

- [ ] Real-time notifications via WebSocket
- [ ] Advanced search with Elasticsearch
- [ ] Batch operations for inventory
- [ ] Mobile app (React Native)
- [ ] Barcode scanning integration
- [ ] Automated reordering
- [ ] Multi-language support

### 12.2 Ginuma ERP

- [ ] Complete accounting module
- [ ] Financial statement generation
- [ ] Budget management
- [ ] Expense management
- [ ] Leave management
- [ ] Attendance tracking
- [ ] Performance appraisals
- [ ] Training management
- [ ] Asset management
- [ ] Document management system

### 12.3 Integration

- [ ] Bidirectional sync (Ginuma → Inventory)
- [ ] Real-time inventory sync from Ginuma sales
- [ ] Consolidated reporting across systems
- [ ] Unified notification system
- [ ] Shared customer database
- [ ] Cross-system dashboards

---

## 13. Support & Resources

### 13.1 Documentation Files

**In Workspace:**
- `AUTO_SYNC_FIX_SUMMARY.md` - Auto-sync troubleshooting
- `Knoweb_inventory/README.md` - Inventory system setup
- `Knoweb_inventory/SETUP-GUIDE.md` - Detailed setup
- `Knoweb_inventory/DEPLOY_GUIDE.md` - Deployment instructions
- `knoweb main/SSO_INTEGRATION_GUIDE.md` - SSO implementation
- `knoweb main/DEPLOYMENT.md` - Deployment guide
- `knoweb main/COMPLETE_SYSTEM_DOCUMENTATION.md` - System overview

### 13.2 Technology Documentation

**Spring Boot:**
- https://spring.io/projects/spring-boot
- https://docs.spring.io/spring-boot/docs/current/reference/html/

**Spring Cloud:**
- https://spring.io/projects/spring-cloud
- https://spring.io/projects/spring-cloud-gateway
- https://spring.io/projects/spring-cloud-netflix

**React:**
- https://react.dev/
- https://reactrouter.com/

**Vite:**
- https://vitejs.dev/

**MySQL:**
- https://dev.mysql.com/doc/

---

## 14. Appendix

### 14.1 Port Reference Table

| Service | Port | URL |
|---------|------|-----|
| **Service Discovery** | 8761 | http://localhost:8761 |
| **API Gateway** | 8080 | http://localhost:8080 |
| **Identity Service** | 8088 | (via Gateway) |
| **User Service** | 8086 | (via Gateway) |
| **Product Service** | 8081 | (via Gateway) |
| **Inventory Service** | 8082 | (via Gateway) |
| **Order Service** | 8083 | (via Gateway) |
| **Warehouse Service** | 8084 | (via Gateway) |
| **Supplier Service** | 8085 | (via Gateway) |
| **Notification Service** | 8087 | (via Gateway) |
| **Catalog Service** | 8089 | (via Gateway) |
| **Reporting Service** | 8090 | (via Gateway) |
| **Ginuma Backend** | 8081 | (via Gateway as ginuma-service) |
| **Inventory Frontend** | 5173 | http://localhost:5173 |
| **Ginuma Frontend** | 5176 | http://localhost:5176 |
| **Knoweb Main** | 5173 | http://localhost:5173 |

### 14.2 Database Schema Summary

**Total Databases: 11**

**Knoweb Inventory: 10 databases**
- identity_db (~5 tables)
- user_db (~3 tables)
- product_db (~10 tables)
- inventory_db (~5 tables)
- order_db (~8 tables)
- warehouse_db (~6 tables)
- supplier_db (~4 tables)
- notification_db (~3 tables)
- catalog_db (~5 tables)
- reporting_db (~5 tables)

**Ginuma ERP: 1 database**
- ginum_apps (~50+ tables)

### 14.3 API Endpoint Count

**Knoweb Inventory: ~150+ endpoints** (across 10 services)
**Ginuma ERP: ~80+ endpoints** (single service)
**Total: ~230+ REST API endpoints**

---

## 15. Conclusion

This documentation covers the **complete architecture** of your integrated ERP systems:

1. **Knoweb Inventory** - Modern microservices-based inventory management
2. **Ginuma ERP** - Comprehensive monolithic HR and accounting system
3. **Knoweb Main** - Unified SSO portal connecting both systems

**Key Achievements:**
✅ Multi-tenant architecture  
✅ Single Sign-On (SSO) across systems  
✅ Automatic organization synchronization  
✅ Shared authentication via JWT  
✅ API Gateway for unified access  
✅ Microservices with service discovery  
✅ Industry-specific features  
✅ Role-based access control  
✅ Scalable and maintainable design  

**System Status:** Production-ready with ongoing feature development

---

**Document Version:** 1.0  
**Last Updated:** March 9, 2026  
**Maintained By:** Development Team

For questions or updates, refer to individual service README files or contact the development team.
