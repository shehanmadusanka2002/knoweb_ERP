# Superadmin Authentication System Setup Guide

## Prerequisites

1. **MySQL Database Server**
   - Install MySQL (XAMPP includes MySQL)
   - Default MySQL credentials: user=`root`, password=`` (empty)
   - MySQL should be running on localhost:3306

2. **Node.js**
   - Required for backend server
   - npm should be available

## Quick Setup

### 1. Start MySQL
- If using XAMPP: Start Apache and MySQL from XAMPP Control Panel
- If using standalone MySQL: Start MySQL service

### 2. Install Backend Dependencies
```bash
cd "d:\ERP New Update\template-website\template-website\backend"
npm install
```

### 3. Configure Environment (Optional)
Edit `.env` file to change default settings:
- Database credentials
- JWT secret
- Superadmin credentials

### 4. Start Backend Server
```bash
npm start
```

The server will:
- Create database `centralized_db` if not exists
- Create users table automatically
- Create superadmin user with default credentials

### 5. Start Frontend Server
```bash
cd "d:\ERP New Update\template-website\template-website"
npm run dev
```

## Default Credentials

**Superadmin Login:**
- Email: `superadmin@knoweb.com`
- Password: `SuperAdmin123!`

## Usage

1. Open http://localhost:5173 (frontend)
2. Click "Login" button
3. Use superadmin credentials
4. Access superadmin dashboard

## API Endpoints

- `POST /api/auth/login` - User login
- `GET /api/auth/profile` - Get user profile
- `GET /api/auth/superadmin/dashboard` - Superadmin dashboard data
- `POST /api/auth/logout` - User logout

## Database Structure

### Users Table
```sql
CREATE TABLE users (
  id INT AUTO_INCREMENT PRIMARY KEY,
  email VARCHAR(255) UNIQUE NOT NULL,
  password VARCHAR(255) NOT NULL,
  role ENUM('superadmin', 'admin', 'user') DEFAULT 'user',
  first_name VARCHAR(100) DEFAULT '',
  last_name VARCHAR(100) DEFAULT '',
  is_active BOOLEAN DEFAULT true,
  created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
  updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
);
```

## Troubleshooting

### Backend Server Won't Start
1. Check if MySQL is running
2. Verify database credentials in `.env`
3. Ensure port 3000 is available

### Database Connection Failed
1. Start MySQL server
2. Check MySQL is running on localhost:3306
3. Verify username/password in `.env`

### Frontend Can't Connect to Backend
1. Ensure backend server is running on port 3000
2. Check CORS configuration
3. Verify API endpoints are accessible

## Security Notes

- Change JWT_SECRET in production
- Change default superadmin password
- Use environment variables for sensitive data
- Implement rate limiting for production