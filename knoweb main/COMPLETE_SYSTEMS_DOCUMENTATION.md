# Complete Systems Documentation
## Two Integrated ERP Systems

**Document Version:** 1.0  
**Last Updated:** March 4, 2026  
**Author:** System Integration Team

---

## Table of Contents

1. [Overview](#overview)
2. [System Architecture](#system-architecture)
3. [Ginuma ERP System](#ginuma-erp-system)
4. [Knoweb Inventory Management System](#knoweb-inventory-management-system)
5. [Integration Between Systems](#integration-between-systems)
6. [Setup and Installation](#setup-and-installation)
7. [API Documentation](#api-documentation)
8. [Database Schemas](#database-schemas)
9. [Authentication & Security](#authentication--security)
10. [Troubleshooting](#troubleshooting)

---

## Overview

### System Landscape

This enterprise platform consists of **two integrated ERP systems**:

1. **Ginuma ERP System** - Multi-tenant company management platform
2. **Knoweb Inventory Management System** - Microservices-based inventory and operations platform

### Key Features

**Ginuma ERP:**
- Multi-tenant company registration and management
- Subscription package management
- Financial accounting (Chart of Accounts, Journal Entries)
- Company approval workflow
- User authentication and authorization
- Company profile management with industry categorization

**Knoweb Inventory:**
- Microservices architecture (12 services)
- Multi-industry support (Pharmacy, Retail, Manufacturing)
- Real-time inventory tracking
- Order management
- Warehouse operations
- Supplier management
- Catalog management with JSON-based flexible attributes
- Advanced reporting and analytics

### Technology Stack

| Component | Ginuma | Knoweb Inventory |
|-----------|--------|------------------|
| Backend | Spring Boot 3.x | Spring Boot 3.x |
| Frontend | React 18 + Vite | React 18 + Vite |
| Database | MySQL 8.0 (ginum_apps) | MySQL 8.0 (multiple databases) |
| Security | JWT + Spring Security | JWT + Spring Security |
| Service Discovery | N/A | Eureka (Netflix OSS) |
| API Gateway | N/A | Spring Cloud Gateway |
| ORM | Spring Data JPA | Spring Data JPA |
| Build Tool | Maven | Maven |
| UI Framework | Tailwind CSS | Tailwind CSS |

---

## System Architecture

### High-Level Architecture

```
┌─────────────────────────────────────────────────────────────┐
│                        Client Layer                          │
├─────────────────────┬───────────────────────────────────────┤
│  Ginuma Frontend    │    Knoweb Inventory Frontend          │
│  (React + Vite)     │    (React + Vite)                     │
│  Port: 5173         │    Port: 5174                         │
└──────────┬──────────┴──────────────┬────────────────────────┘
           │                         │
           ▼                         ▼
┌──────────────────────┐  ┌──────────────────────────────────┐
│   Ginuma Backend     │  │   API Gateway (Port 8080)        │
│   Port: 8081         │  │   Routes to 10 microservices     │
│   (Monolithic)       │  └──────────┬───────────────────────┘
└──────────┬───────────┘             │
           │                         │
           │         ┌───────────────┴──────────────┐
           │         │                              │
           ▼         ▼                              ▼
    ┌────────────────────────┐         ┌─────────────────────┐
    │  ginum_apps Database   │         │ Service Discovery   │
    │  (MySQL)               │         │ (Eureka - Port 8761)│
    └────────────────────────┘         └─────────────────────┘
           ▲                                      │
           │                                      ▼
           │                    ┌──────────────────────────────┐
           └────────────────────┤  Identity Service (8088)     │
                                │  (Shared Authentication)     │
                                └──────────────────────────────┘
                                           │
                    ┌──────────────────────┼──────────────────┐
                    ▼                      ▼                  ▼
        ┌────────────────────┐ ┌────────────────┐ ┌──────────────┐
        │ Product Service    │ │ Inventory Svc  │ │ Order Svc    │
        │ (8081)             │ │ (8082)         │ │ (8083)       │
        └────────────────────┘ └────────────────┘ └──────────────┘
                    │                      │                  │
                    ▼                      ▼                  ▼
        ┌────────────────────┐ ┌────────────────┐ ┌──────────────┐
        │ product_db         │ │ inventory_db   │ │ order_db     │
        └────────────────────┘ └────────────────┘ └──────────────┘

        ... (7 more microservices with dedicated databases)
```

### Integration Flow

```
User Registration Flow:
1. User registers via Identity Service (port 8088)
2. Organization created in user_db.organizations
3. Identity Service calls Ginuma sync API
4. Ginuma creates company record in ginum_apps.company_tbl
5. User can now access both systems with single JWT token
```

---

## Ginuma ERP System

### Architecture

**Type:** Monolithic Spring Boot Application  
**Port:** 8081  
**Database:** ginum_apps (MySQL)  
**Frontend Port:** 5173

### Key Features

#### 1. Multi-Tenant Company Management
- Company registration with detailed profile
- Industry type categorization (IT, Manufacturing, Retail, Services, etc.)
- VAT and TIN registration tracking
- Multiple address support (Registered, Factory)
- Company logo upload
- Subscription package assignment

#### 2. User Management
- Role-based access control (SUPER_ADMIN, COMPANY)
- JWT authentication
- User profile management
- Password encryption (BCrypt)

#### 3. Financial Management
- **Chart of Accounts** - Multi-level account hierarchy (up to 5 levels)
- **Journal Entries** - Double-entry bookkeeping
- **Account Types**: Asset, Liability, Equity, Income, Expense
- **Reports**: Trial Balance, Financial Statements

#### 4. System Administration
- Company approval workflow
- Subscription package management
- Country and currency master data
- Email notifications

### Database Schema (ginum_apps)

#### Core Tables

**company_tbl**
```sql
CREATE TABLE company_tbl (
    company_id INT PRIMARY KEY,
    company_name VARCHAR(100) NOT NULL,
    email VARCHAR(30) NOT NULL UNIQUE,
    phone_no VARCHAR(15),
    mobile_no VARCHAR(15),
    company_registered_address VARCHAR(200) NOT NULL,
    company_factory_address VARCHAR(200),
    company_reg_no VARCHAR(20),
    vat_no VARCHAR(20),
    tin_no VARCHAR(20),
    is_vat_registered BOOLEAN NOT NULL,
    company_category VARCHAR(50),
    password VARCHAR(255) NOT NULL,
    role VARCHAR(50) NOT NULL,
    status BOOLEAN NOT NULL,
    date_joined DATE,
    subscription_expiry_date DATE,
    company_logo VARCHAR(255),
    website_url VARCHAR(255),
    country_id BIGINT,
    currency_id INT,
    package_id INT,
    FOREIGN KEY (country_id) REFERENCES country_tbl(id),
    FOREIGN KEY (currency_id) REFERENCES currency_tbl(id),
    FOREIGN KEY (package_id) REFERENCES subscription_package(subscription_package_id)
);
```

**account_tbl** (Chart of Accounts)
```sql
CREATE TABLE account_tbl (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    company_id INT NOT NULL,
    account_code VARCHAR(20) NOT NULL UNIQUE,
    account_name VARCHAR(200) NOT NULL,
    account_type VARCHAR(50) NOT NULL,
    parent_account_id BIGINT,
    level INT NOT NULL,
    is_active BOOLEAN DEFAULT TRUE,
    balance DECIMAL(15,2) DEFAULT 0,
    FOREIGN KEY (company_id) REFERENCES company_tbl(company_id),
    FOREIGN KEY (parent_account_id) REFERENCES account_tbl(id)
);
```

**journal_entry_tbl**
```sql
CREATE TABLE journal_entry_tbl (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    company_id INT NOT NULL,
    entry_number VARCHAR(50) NOT NULL,
    entry_date DATE NOT NULL,
    description TEXT,
    total_debit DECIMAL(15,2),
    total_credit DECIMAL(15,2),
    status VARCHAR(20),
    created_by VARCHAR(100),
    created_at TIMESTAMP,
    FOREIGN KEY (company_id) REFERENCES company_tbl(company_id)
);
```

#### Supporting Tables
- `subscription_package` - Package definitions (Basic, Pro, Enterprise)
- `country_tbl` - Country master data
- `currency_tbl` - Currency master data
- `br_report_tbl` - Business registration reports
- `app_notification_tbl` - System notifications

### API Endpoints

**Base URL:** `http://localhost:8081`

#### Authentication
```http
POST /api/auth/login
POST /api/auth/register
POST /api/auth/refresh
```

#### Company Management
```http
GET    /api/companies/{id}
PUT    /api/companies/{id}
GET    /api/companies/all
PATCH  /api/companies/{id}/approve
PATCH  /api/companies/{id}/reject
POST   /api/superadmin/companies/sync/{orgId}
```

#### Chart of Accounts
```http
GET    /api/accounts
POST   /api/accounts
PUT    /api/accounts/{id}
DELETE /api/accounts/{id}
GET    /api/accounts/by-type/{type}
GET    /api/accounts/hierarchy
```

#### Journal Entries
```http
GET    /api/journal-entries
POST   /api/journal-entries
GET    /api/journal-entries/{id}
PUT    /api/journal-entries/{id}
DELETE /api/journal-entries/{id}
POST   /api/journal-entries/{id}/post
```

#### Reports
```http
GET    /api/reports/trial-balance
GET    /api/reports/balance-sheet
GET    /api/reports/income-statement
```

### Frontend Structure

```
ginum-frontend-main/
├── src/
│   ├── components/
│   │   ├── Auth/
│   │   │   ├── Login.jsx
│   │   │   └── Register.jsx
│   │   ├── Company/
│   │   │   ├── CompanyProfile.jsx
│   │   │   ├── CompanyList.jsx
│   │   │   └── CompanyApproval.jsx
│   │   ├── Accounting/
│   │   │   ├── ChartOfAccounts.jsx
│   │   │   ├── JournalEntry.jsx
│   │   │   └── Reports.jsx
│   │   └── Layout/
│   │       ├── Header.jsx
│   │       ├── Sidebar.jsx
│   │       └── Footer.jsx
│   ├── context/
│   │   └── AuthContext.jsx
│   ├── services/
│   │   └── api.js
│   ├── App.jsx
│   └── main.jsx
├── package.json
└── vite.config.js
```

### Configuration Files

**application.properties**
```properties
spring.application.name=ginuma-service
spring.datasource.url=jdbc:mysql://localhost:3306/ginum_apps
spring.datasource.username=root
spring.datasource.password=1234
spring.jpa.hibernate.ddl-auto=update
server.port=8081

jwt.secret=5367566B59703373367639792F423F4528482B4D6251655468576D5A7134743777217A25432A462D4A614E645267556B58703272357538782F413F4428472B4B
jwt.expiration=86400000
```

**Frontend .env**
```env
VITE_API_URL=http://localhost:8081
```

---

## Knoweb Inventory Management System

### Architecture

**Type:** Microservices Architecture  
**API Gateway Port:** 8080  
**Service Discovery Port:** 8761  
**Number of Services:** 12

### Microservices Overview

| Service | Port | Database | Purpose |
|---------|------|----------|---------|
| Service Discovery | 8761 | - | Eureka server for service registration |
| API Gateway | 8080 | - | Entry point, routing, load balancing |
| Identity Service | 8088 | user_db | Centralized authentication & authorization |
| Product Service | 8081 | product_db | Product catalog, industry-specific attributes |
| Inventory Service | 8082 | inventory_db | Stock tracking, movements, valuation |
| Order Service | 8083 | order_db | Sales orders, purchase orders |
| Warehouse Service | 8084 | warehouse_db | Location management, bins, zones |
| Supplier Service | 8085 | supplier_db | Vendor management |
| User Service | 8086 | user_db | User management (legacy) |
| Notification Service | 8087 | notification_db | Email/SMS notifications |
| Catalog Service | 8089 | catalog_db | JSON schema for flexible attributes |
| Reporting Service | 8090 | reporting_db | Analytics, audit trails |

### Key Features

#### 1. Multi-Industry Support
- **Pharmacy** - Expiry tracking, batch management, prescription requirements
- **Retail** - Size/color variants, seasonal products, POS integration
- **Manufacturing** - BOM, WIP tracking, raw materials, production orders

#### 2. Flexible Product Attributes (JSON Columns)
```json
// Pharmacy Product
{
  "activeIngredient": "Ibuprofen",
  "strength": "400mg",
  "dosageForm": "Tablet",
  "prescriptionRequired": false,
  "ndc": "12345-678-90"
}

// Retail Product
{
  "size": "M",
  "color": "Blue",
  "material": "Cotton",
  "care_instructions": "Machine wash cold"
}

// Manufacturing Product
{
  "material": "Aluminum",
  "specifications": "6061-T6",
  "finish": "Anodized",
  "tolerance": "±0.01mm"
}
```

#### 3. Advanced Inventory Features
- Real-time stock levels across multiple warehouses
- Batch/lot tracking with expiry dates
- Stock valuation (FIFO, LIFO, WAC)
- Low stock alerts
- Stock transfer between locations
- Inventory adjustments with reason codes

#### 4. Order Management
- Multi-stage order workflow (Draft → Confirmed → Shipped → Delivered)
- Order fulfillment from multiple warehouses
- Backorder handling
- Order tracking and history

#### 5. Multi-Tenancy
- Organization-based data isolation (org_id)
- Branch-level segregation (branch_id)
- Role-based permissions per organization

### Database Schemas

#### Identity Service (user_db)

**organizations**
```sql
CREATE TABLE organizations (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    name VARCHAR(200) NOT NULL,
    contact_email VARCHAR(100) NOT NULL,
    contact_phone VARCHAR(20),
    mobile_number VARCHAR(20),
    registered_address TEXT,
    factory_address TEXT,
    registration_no VARCHAR(50),
    vat_no VARCHAR(50),
    tin_no VARCHAR(50),
    is_vat_registered BOOLEAN,
    website VARCHAR(255),
    logo_url VARCHAR(255),
    industry_type VARCHAR(50),
    country VARCHAR(100),
    currency VARCHAR(10),
    is_active BOOLEAN DEFAULT TRUE,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);
```

**users**
```sql
CREATE TABLE users (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    username VARCHAR(255) UNIQUE NOT NULL,
    email VARCHAR(255) UNIQUE NOT NULL,
    password VARCHAR(255) NOT NULL,
    first_name VARCHAR(255),
    last_name VARCHAR(255),
    phone_number VARCHAR(50),
    org_id BIGINT,
    branch_id BIGINT,
    industry_type VARCHAR(50),
    is_active BOOLEAN DEFAULT TRUE,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (org_id) REFERENCES organizations(id)
);
```

**roles & permissions**
```sql
CREATE TABLE roles (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    name VARCHAR(50) UNIQUE NOT NULL,
    description VARCHAR(500)
);

CREATE TABLE permissions (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    name VARCHAR(100) UNIQUE NOT NULL,
    resource VARCHAR(50) NOT NULL,
    action VARCHAR(50) NOT NULL
);

CREATE TABLE user_roles (
    user_id BIGINT,
    role_id BIGINT,
    PRIMARY KEY (user_id, role_id)
);
```

#### Product Service (product_db)

**products**
```sql
CREATE TABLE products (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    org_id BIGINT NOT NULL,
    branch_id BIGINT,
    name VARCHAR(200) NOT NULL,
    sku VARCHAR(100) UNIQUE NOT NULL,
    description TEXT,
    industry_type VARCHAR(50),
    category VARCHAR(100),
    unit_price DECIMAL(15,2),
    cost_price DECIMAL(15,2),
    reorder_level INT,
    industry_specific_attributes JSON,
    is_active BOOLEAN DEFAULT TRUE,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_org_id (org_id),
    INDEX idx_industry_type (industry_type)
);
```

**pharmacy_products** (Industry-specific table)
```sql
CREATE TABLE pharmacy_products (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    product_id BIGINT NOT NULL,
    org_id BIGINT NOT NULL,
    active_ingredient VARCHAR(255),
    strength VARCHAR(50),
    dosage_form VARCHAR(100),
    prescription_required BOOLEAN,
    controlled_substance BOOLEAN,
    ndc VARCHAR(50),
    expiry_alert_days INT DEFAULT 90,
    FOREIGN KEY (product_id) REFERENCES products(id)
);
```

**retail_products** (Industry-specific table)
```sql
CREATE TABLE retail_products (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    product_id BIGINT NOT NULL,
    org_id BIGINT NOT NULL,
    size VARCHAR(50),
    color VARCHAR(50),
    material VARCHAR(100),
    season VARCHAR(50),
    collection VARCHAR(100),
    style_code VARCHAR(100),
    is_variant BOOLEAN DEFAULT FALSE,
    parent_product_id BIGINT,
    FOREIGN KEY (product_id) REFERENCES products(id)
);
```

**manufacturing_products**
```sql
CREATE TABLE manufacturing_products (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    product_id BIGINT NOT NULL,
    org_id BIGINT NOT NULL,
    product_type VARCHAR(50), -- RAW_MATERIAL, WIP, FINISHED_GOOD
    material VARCHAR(100),
    specifications TEXT,
    lead_time_days INT,
    moq INT,
    uom VARCHAR(20),
    is_bom_required BOOLEAN,
    FOREIGN KEY (product_id) REFERENCES products(id)
);
```

#### Inventory Service (inventory_db)

**inventory**
```sql
CREATE TABLE inventory (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    org_id BIGINT NOT NULL,
    warehouse_id BIGINT NOT NULL,
    product_id BIGINT NOT NULL,
    quantity INT NOT NULL DEFAULT 0,
    available_quantity INT NOT NULL DEFAULT 0,
    reserved_quantity INT NOT NULL DEFAULT 0,
    last_updated TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    UNIQUE KEY uk_org_warehouse_product (org_id, warehouse_id, product_id)
);
```

**batch_info**
```sql
CREATE TABLE batch_info (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    org_id BIGINT NOT NULL,
    product_id BIGINT NOT NULL,
    batch_number VARCHAR(100) NOT NULL,
    manufacture_date DATE,
    expiry_date DATE,
    quantity INT NOT NULL,
    unit_cost DECIMAL(15,2),
    batch_attributes JSON,
    UNIQUE KEY uk_org_product_batch (org_id, product_id, batch_number)
);
```

**stock_movements**
```sql
CREATE TABLE stock_movements (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    org_id BIGINT NOT NULL,
    product_id BIGINT NOT NULL,
    warehouse_id BIGINT,
    batch_number VARCHAR(100),
    movement_type VARCHAR(50), -- PURCHASE, SALE, TRANSFER, ADJUSTMENT
    quantity INT NOT NULL,
    reference_id BIGINT,
    movement_date TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    created_by VARCHAR(100),
    notes TEXT
);
```

**stock_valuation**
```sql
CREATE TABLE stock_valuation (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    org_id BIGINT NOT NULL,
    product_id BIGINT NOT NULL,
    warehouse_id BIGINT NOT NULL,
    valuation_method VARCHAR(20), -- FIFO, LIFO, WAC
    total_quantity INT,
    total_value DECIMAL(15,2),
    average_cost DECIMAL(15,2),
    calculated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);
```

#### Order Service (order_db)

**orders**
```sql
CREATE TABLE orders (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    org_id BIGINT NOT NULL,
    order_number VARCHAR(100) UNIQUE NOT NULL,
    order_type VARCHAR(20), -- SALES, PURCHASE
    customer_id BIGINT,
    supplier_id BIGINT,
    order_date DATE NOT NULL,
    expected_delivery_date DATE,
    status VARCHAR(50), -- DRAFT, CONFIRMED, PROCESSING, SHIPPED, DELIVERED, CANCELLED
    total_amount DECIMAL(15,2),
    currency VARCHAR(10),
    created_by VARCHAR(100),
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);
```

**order_items**
```sql
CREATE TABLE order_items (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    order_id BIGINT NOT NULL,
    product_id BIGINT NOT NULL,
    quantity INT NOT NULL,
    unit_price DECIMAL(15,2),
    discount_percent DECIMAL(5,2),
    tax_percent DECIMAL(5,2),
    line_total DECIMAL(15,2),
    FOREIGN KEY (order_id) REFERENCES orders(id)
);
```

### API Endpoints (via Gateway)

**Base URL:** `http://localhost:8080`

#### Authentication (Identity Service)
```http
POST /api/auth/register
POST /api/auth/login
POST /api/auth/refresh
GET  /api/auth/me
```

#### Organizations
```http
GET    /api/organizations
GET    /api/organizations/{id}
POST   /api/organizations
PUT    /api/organizations/{id}
DELETE /api/organizations/{id}
```

#### Products
```http
GET    /api/products
POST   /api/products
GET    /api/products/{id}
PUT    /api/products/{id}
DELETE /api/products/{id}
GET    /api/products/by-industry/{industryType}
GET    /api/pharmacy/expiring?days=30
GET    /api/retail/variants/{productId}
GET    /api/manufacturing/bom/{productId}
```

#### Inventory
```http
GET    /api/inventory
GET    /api/inventory/product/{productId}
POST   /api/inventory/adjustment
POST   /api/inventory/transfer
GET    /api/inventory/low-stock
GET    /api/inventory/valuation/{productId}
GET    /api/batches/expiring?days=90
```

#### Orders
```http
GET    /api/orders
POST   /api/orders
GET    /api/orders/{id}
PUT    /api/orders/{id}
PATCH  /api/orders/{id}/status
POST   /api/orders/{id}/fulfill
GET    /api/orders/customer/{customerId}
```

#### Warehouses
```http
GET    /api/warehouses
POST   /api/warehouses
GET    /api/warehouses/{id}
PUT    /api/warehouses/{id}
GET    /api/warehouses/{id}/locations
```

#### Suppliers
```http
GET    /api/suppliers
POST   /api/suppliers
GET    /api/suppliers/{id}
PUT    /api/suppliers/{id}
GET    /api/suppliers/{id}/products
```

#### Catalog (Industry Schemas)
```http
GET    /api/industry-schemas
POST   /api/industry-schemas
GET    /api/industry-schemas/{industryType}
PUT    /api/industry-schemas/{id}
```

#### Reporting
```http
GET    /api/reports/inventory-summary
GET    /api/reports/stock-movement?from={date}&to={date}
GET    /api/reports/sales-summary?period={period}
GET    /api/reports/audit-trail?entity={entity}&entityId={id}
```

### Frontend Structure

```
inventory-frontend/
├── src/
│   ├── components/
│   │   ├── Auth/
│   │   ├── Products/
│   │   │   ├── ProductList.jsx
│   │   │   ├── ProductForm.jsx
│   │   │   └── ProductDetails.jsx
│   │   ├── Inventory/
│   │   │   ├── StockLevel.jsx
│   │   │   ├── StockMovement.jsx
│   │   │   └── BatchManagement.jsx
│   │   ├── Orders/
│   │   │   ├── OrderList.jsx
│   │   │   ├── OrderForm.jsx
│   │   │   └── OrderDetails.jsx
│   │   └── Dashboard/
│   │       └── Dashboard.jsx
│   ├── context/
│   │   └── AuthContext.jsx
│   ├── services/
│   │   └── api.js
│   └── App.jsx
└── package.json
```

---

## Integration Between Systems

### 1. Organization Sync Flow

When a user registers via Identity Service:

```
┌─────────────────────────────────────────────────────────────┐
│ Step 1: User Registration                                    │
│ POST /api/auth/register (Identity Service - Port 8088)      │
│ Creates: organizations table + users table                   │
└────────────────┬────────────────────────────────────────────┘
                 │
                 ▼
┌─────────────────────────────────────────────────────────────┐
│ Step 2: Automatic Ginuma Sync                               │
│ Identity Service calls:                                      │
│ POST http://localhost:8080/api/superadmin/companies/sync    │
│ (Routes to Ginuma Backend)                                   │
└────────────────┬────────────────────────────────────────────┘
                 │
                 ▼
┌─────────────────────────────────────────────────────────────┐
│ Step 3: Ginuma Company Creation                             │
│ CompanyService.syncFromOrganization()                        │
│ Creates: company_tbl record with all organization fields    │
└────────────────┬────────────────────────────────────────────┘
                 │
                 ▼
┌─────────────────────────────────────────────────────────────┐
│ Step 4: User Can Access Both Systems                        │
│ Single JWT token works for both platforms                   │
└─────────────────────────────────────────────────────────────┘
```

### 2. Shared Authentication

**JWT Token Structure:**
```json
{
  "sub": "user@example.com",
  "userId": 23,
  "orgId": 23,
  "tenantId": "ORG23",
  "branchId": 1,
  "roles": ["ROLE_ORG_ADMIN"],
  "iat": 1709554800,
  "exp": 1709641200
}
```

**Secret Key:** Both systems use the same JWT secret for validation
```
5367566B59703373367639792F423F4528482B4D6251655468576D5A7134743777217A25432A462D4A614E645267556B58703272357538782F413F4428472B4B
```

### 3. Data Synchronization

**Fields Synced from Identity to Ginuma:**
- Organization ID → Company ID
- Name → Company Name
- Contact Email → Email
- Contact Phone → Phone No
- Mobile Number → Mobile No
- Registered Address → Company Registered Address
- Factory Address → Company Factory Address
- Registration No → Company Reg No
- VAT No → VAT No
- TIN No → TIN No
- Is VAT Registered → Is VAT Registered
- Industry Type → Company Category (mapped)

**Industry Type Mapping:**
```java
PHARMACY → HEALTHCARE
RETAIL → RETAIL
MANUFACTURING → IT_AND_TECHNOLOGY
GENERAL → IT_AND_TECHNOLOGY (default)
```

### 4. API Integration Points

**From Ginuma to Identity Service:**
```http
GET http://localhost:8080/api/organizations/{orgId}
```
Used by Ginuma to fetch organization details for sync.

**From Identity Service to Ginuma:**
```http
POST http://localhost:8080/api/superadmin/companies/sync
Body: {
  "orgId": 23,
  "orgName": "Company ABC",
  "email": "contact@companyabc.com",
  "industryType": "PHARMACY",
  "contactPhone": "0712345678",
  "mobileNumber": "0771234567",
  "registeredAddress": "123 Main St, City",
  "factoryAddress": "456 Factory Rd",
  "registrationNo": "REG12345",
  "vatNo": "VAT12345",
  "tinNo": "TIN12345",
  "isVatRegistered": true
}
```

---

## Setup and Installation

### Prerequisites

- **Java 17+** (JDK)
- **Maven 3.8+**
- **Node.js 18+** and npm
- **MySQL 8.0+**
- **Git**

### Database Setup

**Step 1: Create Databases**
```sql
-- Ginuma database
CREATE DATABASE ginum_apps;

-- Knoweb databases
CREATE DATABASE user_db;
CREATE DATABASE product_db;
CREATE DATABASE inventory_db;
CREATE DATABASE order_db;
CREATE DATABASE warehouse_db;
CREATE DATABASE supplier_db;
CREATE DATABASE notification_db;
CREATE DATABASE catalog_db;
CREATE DATABASE reporting_db;

-- Grant privileges
GRANT ALL PRIVILEGES ON *.* TO 'root'@'localhost';
FLUSH PRIVILEGES;
```

**Step 2: Verify MySQL Connection**
```bash
mysql -u root -p1234
SHOW DATABASES;
```

### Backend Installation

#### Knoweb Inventory System

**Step 1: Start Service Discovery**
```powershell
cd C:\Users\Shehan\Desktop\new_erp\Knoweb_inventory\service-discovery
mvn spring-boot:run
```
Wait for Eureka to start (port 8761).

**Step 2: Start API Gateway**
```powershell
cd C:\Users\Shehan\Desktop\new_erp\Knoweb_inventory\api-gateway
mvn spring-boot:run
```

**Step 3: Start Identity Service**
```powershell
cd C:\Users\Shehan\Desktop\new_erp\Knoweb_inventory\identity-service
mvn spring-boot:run
```

**Step 4: Start Remaining Microservices**
```powershell
# Product Service
cd C:\Users\Shehan\Desktop\new_erp\Knoweb_inventory\product-service
mvn spring-boot:run

# Inventory Service
cd C:\Users\Shehan\Desktop\new_erp\Knoweb_inventory\inventory-service
mvn spring-boot:run

# Order Service
cd C:\Users\Shehan\Desktop\new_erp\Knoweb_inventory\order-service
mvn spring-boot:run

# Warehouse Service
cd C:\Users\Shehan\Desktop\new_erp\Knoweb_inventory\warehouse-service
mvn spring-boot:run

# Supplier Service
cd C:\Users\Shehan\Desktop\new_erp\Knoweb_inventory\supplier-service
mvn spring-boot:run

# User Service
cd C:\Users\Shehan\Desktop\new_erp\Knoweb_inventory\user-service
mvn spring-boot:run

# Notification Service
cd C:\Users\Shehan\Desktop\new_erp\Knoweb_inventory\notification-service
mvn spring-boot:run

# Catalog Service
cd C:\Users\Shehan\Desktop\new_erp\Knoweb_inventory\catalog-service
mvn spring-boot:run

# Reporting Service
cd C:\Users\Shehan\Desktop\new_erp\Knoweb_inventory\reporting-service
mvn spring-boot:run
```

#### Ginuma ERP System

```powershell
cd C:\Users\Shehan\Desktop\new_erp\Ginuma_new_updates\ginum-backend-main
mvn spring-boot:run
```

**Verify all services:**
```powershell
# Check Eureka Dashboard
Start-Process "http://localhost:8761"

# Check health endpoints
Invoke-RestMethod http://localhost:8081/actuator/health  # Ginuma
Invoke-RestMethod http://localhost:8088/actuator/health  # Identity
Invoke-RestMethod http://localhost:8082/actuator/health  # Inventory
```

### Frontend Installation

#### Ginuma Frontend
```powershell
cd C:\Users\Shehan\Desktop\new_erp\Ginuma_new_updates\ginum-frontend-main
npm install
npm run dev
```
Access: http://localhost:5173

#### Knoweb Frontend
```powershell
cd C:\Users\Shehan\Desktop\new_erp\Knoweb_inventory\inventory-frontend
npm install
npm run dev
```
Access: http://localhost:5174

### Automated Startup (PowerShell)

Create `start-all-services.ps1`:
```powershell
# Start Knoweb Services
Write-Host "Starting Knoweb Inventory Services..." -ForegroundColor Green

Start-Process powershell -ArgumentList "-NoExit", "-Command", "cd 'C:\Users\Shehan\Desktop\new_erp\Knoweb_inventory\service-discovery'; mvn spring-boot:run"
Start-Sleep -Seconds 30

Start-Process powershell -ArgumentList "-NoExit", "-Command", "cd 'C:\Users\Shehan\Desktop\new_erp\Knoweb_inventory\api-gateway'; mvn spring-boot:run"
Start-Sleep -Seconds 20

Start-Process powershell -ArgumentList "-NoExit", "-Command", "cd 'C:\Users\Shehan\Desktop\new_erp\Knoweb_inventory\identity-service'; mvn spring-boot:run"
Start-Sleep -Seconds 20

$services = @(
    "product-service",
    "inventory-service",
    "order-service",
    "warehouse-service",
    "supplier-service",
    "catalog-service"
)

foreach ($service in $services) {
    Start-Process powershell -ArgumentList "-NoExit", "-Command", "cd 'C:\Users\Shehan\Desktop\new_erp\Knoweb_inventory\$service'; mvn spring-boot:run"
    Start-Sleep -Seconds 10
}

# Start Ginuma
Write-Host "Starting Ginuma ERP..." -ForegroundColor Green
Start-Process powershell -ArgumentList "-NoExit", "-Command", "cd 'C:\Users\Shehan\Desktop\new_erp\Ginuma_new_updates\ginum-backend-main'; mvn spring-boot:run"

Write-Host "All services started!" -ForegroundColor Yellow
```

---

## Authentication & Security

### Security Architecture

Both systems implement:
- JWT-based stateless authentication
- BCrypt password hashing
- Role-based access control (RBAC)
- CORS configuration
- CSRF protection (disabled for REST APIs)
- Request validation

### User Registration Flow

**Complete Flow:**
```
1. User fills registration form (Identity Service Frontend)
   - Email, Password, Organization Name
   - Contact Phone, Mobile
   - Addresses (Registered, Factory)
   - VAT/TIN details
   - Industry Type

2. POST /api/auth/register (Identity Service)
   - Validates input
   - Checks email uniqueness
   - Encrypts password (BCrypt)
   - Creates organization record
   - Creates user record
   - Assigns ROLE_ORG_ADMIN

3. Identity Service syncs to Ginuma
   - POST http://localhost:8080/api/superadmin/companies/sync
   - Creates company_tbl record with all fields

4. Returns JWT tokens
   - Access Token (24 hours)
   - Refresh Token (7 days)

5. User can now access:
   - Ginuma ERP (http://localhost:5173)
   - Knoweb Inventory (http://localhost:5174)
   With same JWT token
```

### Login Flow

```
1. POST /api/auth/login
   Body: { "username": "user@example.com", "password": "password123" }

2. Identity Service validates credentials
   - Fetches user from database
   - Compares BCrypt hash
   - Generates JWT tokens

3. Response:
   {
     "accessToken": "eyJhbGc...",
     "refreshToken": "eyJhbGc...",
     "tokenType": "Bearer",
     "userId": 23,
     "orgId": 23,
     "tenantId": "ORG23",
     "roles": ["ROLE_ORG_ADMIN"]
   }

4. Frontend stores tokens in localStorage

5. All subsequent API requests include:
   Authorization: Bearer {accessToken}
```

### Authorization

**Role Hierarchy:**
```
Ginuma:
- SUPER_ADMIN (System Administrator)
  └─ Can approve/reject companies
  └─ Manage subscription packages
  └─ View all companies
- COMPANY (Organization Admin)
  └─ Manage own company data
  └─ Manage chart of accounts
  └─ Create journal entries

Knoweb Inventory:
- ROLE_ORG_ADMIN (Organization Admin)
  └─ Full access to org data
  └─ Manage users within org
  └─ Configure settings
- ROLE_MANAGER
  └─ Approve orders
  └─ Manage inventory
  └─ View reports
- ROLE_USER
  └─ Create orders
  └─ View inventory
  └─ Basic operations
```

### Multi-Tenancy

**Data Isolation Strategy:**
```java
// Every query filters by org_id
@Query("SELECT p FROM Product p WHERE p.orgId = :orgId")
List<Product> findByOrgId(@Param("orgId") Long orgId);

// Spring Security Context provides org_id
Long orgId = SecurityContextHolder.getContext()
    .getAuthentication().getOrgId();
```

### CORS Configuration

**Ginuma Backend:**
```java
@Configuration
public class WebConfig implements WebMvcConfigurer {
    @Override
    public void addCorsMappings(CorsRegistry registry) {
        registry.addMapping("/**")
                .allowedOrigins("http://localhost:5173")
                .allowedMethods("GET", "POST", "PUT", "DELETE", "PATCH")
                .allowedHeaders("*")
                .allowCredentials(true);
    }
}
```

**API Gateway (Knoweb):**
```yaml
spring:
  cloud:
    gateway:
      globalcors:
        corsConfigurations:
          '[/**]':
            allowedOrigins: "http://localhost:5174"
            allowedMethods:
              - GET
              - POST
              - PUT
              - DELETE
            allowedHeaders: "*"
            allowCredentials: true
```

---

## Database Schemas

### Complete Schema Overview

#### Ginuma (ginum_apps)

**Tables:** 11
- `company_tbl` - Company profiles
- `account_tbl` - Chart of accounts
- `journal_entry_tbl` - Journal entries
- `journal_entry_line_tbl` - Journal entry lines
- `subscription_package` - Package definitions
- `country_tbl` - Country master
- `currency_tbl` - Currency master
- `br_report_tbl` - Business reports
- `app_notification_tbl` - Notifications
- `bank_account_tbl` - Bank accounts
- `tax_configuration_tbl` - Tax settings

#### Knoweb Inventory (9 databases)

**user_db:**
- organizations (1 table)
- users (1 table)
- roles (1 table)
- permissions (1 table)
- user_roles (junction)
- role_permissions (junction)

**product_db:**
- products (core table)
- pharmacy_products (industry-specific)
- retail_products (industry-specific)
- manufacturing_products (industry-specific)
- product_categories
- batch_info

**inventory_db:**
- inventory (stock levels)
- stock_movements (transactions)
- stock_valuation (costing)
- warehouse_locations
- bin_locations

**order_db:**
- orders (header)
- order_items (lines)
- order_status_history
- shipments
- invoices

**warehouse_db:**
- warehouses
- warehouse_zones
- warehouse_bins
- warehouse_locations

**supplier_db:**
- suppliers
- supplier_contacts
- supplier_products

**notification_db:**
- notifications
- notification_templates
- email_queue

**catalog_db:**
- industry_schemas (JSON schema definitions)
- attribute_definitions
- validation_rules

**reporting_db:**
- audit_logs
- report_definitions
- scheduled_reports

### Key Relationships

**Cross-Database Relationships:**
```
user_db.organizations.id
  → ginum_apps.company_tbl.company_id (via sync)
  → product_db.products.org_id
  → inventory_db.inventory.org_id
  → order_db.orders.org_id
  → warehouse_db.warehouses.org_id

user_db.users.org_id
  → user_db.organizations.id
```

---

## Troubleshooting

### Common Issues

#### 1. Service Won't Start

**Problem:** Port already in use
```
Error: Port 8081 is already in use
```

**Solution:**
```powershell
# Find process using port
netstat -ano | findstr :8081

# Kill process
Stop-Process -Id <PID> -Force
```

#### 2. Database Connection Failed

**Problem:** Access denied for user 'root'@'localhost'

**Solution:**
```sql
-- Reset MySQL password
ALTER USER 'root'@'localhost' IDENTIFIED BY '1234';
FLUSH PRIVILEGES;
```

#### 3. Eureka Registration Failed

**Problem:** Microservice not appearing in Eureka

**Solution:**
- Wait 30 seconds after Eureka starts
- Check application.properties:
```properties
eureka.client.service-url.defaultZone=http://localhost:8761/eureka/
eureka.instance.prefer-ip-address=true
```

#### 4. 404 Error (Company Not Found)

**Problem:** Company 404 after registration

**Solution:**
```powershell
# Manually trigger sync
Invoke-RestMethod -Uri "http://localhost:8080/api/superadmin/companies/sync/23" -Method POST
```

#### 5. CORS Error

**Problem:** CORS policy blocked request

**Solution:**
Check frontend .env matches backend CORS config:
```
VITE_API_URL=http://localhost:8081
```

#### 6. JWT Token Invalid

**Problem:** 401 Unauthorized

**Solution:**
- Check JWT secret matches in both systems
- Token may be expired (refresh token)
- Clear localStorage and re-login

#### 7. Column Size Error

**Problem:** Data too long for column 'tin_no'

**Solution:**
- Already fixed: TIN/VAT columns increased to 20 chars
- Check Company.java entity definition

### Health Checks

**Check all services:**
```powershell
# Ginuma
curl http://localhost:8081/actuator/health

# Eureka
curl http://localhost:8761/actuator/health

# API Gateway
curl http://localhost:8080/actuator/health

# Identity Service
curl http://localhost:8088/actuator/health

# All other microservices
8082, 8083, 8084, 8085, 8086, 8087, 8089, 8090
```

### Log Locations

**Console Logs:**
- Each service runs in separate terminal window
- Check terminal for stack traces

**Application Logs:**
```
Ginuma: target/logs/app.log
Microservices: target/logs/app.log (each service)
```

### Performance Optimization

**Database Indexes:**
```sql
-- Already created in schema
CREATE INDEX idx_org_id ON products(org_id);
CREATE INDEX idx_industry_type ON products(industry_type);
CREATE INDEX idx_warehouse_product ON inventory(warehouse_id, product_id);
```

**JVM Options:**
```bash
# For large datasets
java -Xmx2048m -Xms1024m -jar app.jar
```

---

## Conclusion

This document provides comprehensive coverage of both ERP systems, their integration, and operational details. For specific implementation details, refer to:

- **Ginuma:** `IMPLEMENTATION_GUIDE.md` in ginum-backend-main
- **Knoweb:** Individual service README.md files
- **API Details:** Swagger UI at respective service ports

**Support Contacts:**
- System Administrator: admin@company.com
- Technical Support: support@company.com

**Document History:**
- v1.0 (2026-03-04): Initial comprehensive documentation

---

© 2026 Ginuma & Knoweb Systems. All rights reserved.
