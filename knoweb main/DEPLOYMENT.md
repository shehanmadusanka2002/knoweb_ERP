# Deployment Guide for Template Website

This guide walks you through deploying your React + Spring Boot application to a Digital Ocean Droplet using GitHub Actions.

## Prerequisites

1.  **Digital Ocean Droplet**: Ubuntu 22.04 or similar.
2.  **Domain Name** (Optional but recommended): Pointed to your Droplet's IP.
3.  **GitHub Repository**: Push this code to a new repo.

## Step 1: Server Setup (Digital Ocean)

SSH into your droplet:
```bash
ssh root@your_droplet_ip
```

### 1. Install Java 17, Node.js, Nginx, and MySQL
```bash
sudo apt update
sudo apt install -y openjdk-17-jre-headless nginx mysql-server unzip
```

### 2. Configure MySQL Database
```bash
sudo mysql
```
Inside MySQL prompt:
```sql
CREATE DATABASE centralized_db;
CREATE USER 'template_user'@'localhost' IDENTIFIED BY 'your_strong_password';
GRANT ALL PRIVILEGES ON centralized_db.* TO 'template_user'@'localhost';
FLUSH PRIVILEGES;
EXIT;
```
*Note: Update `src/main/resources/application.properties` or set environment variables in the systemd service later with these credentials.*

### 3. Setup Backend Service (Systemd)
Create a service file to keep your Java app running.
```bash
sudo nano /etc/systemd/system/template-backend.service
```
Paste this content (adjust formatting as needed):
```ini
[Unit]
Description=Template Website Backend
After=syslog.target network.target

[Service]
User=root
ExecStart=/usr/bin/java -jar /var/www/template-website/backend/app.jar
SuccessExitStatus=143
Restart=always
RestartSec=5
# Environment variables from your .env
Environment="DB_HOST=localhost"
Environment="DB_PORT=3306"
Environment="DB_USER=template_user"
Environment="DB_PASSWORD=your_strong_password"
Environment="CENTRAL_DB_NAME=centralized_db"
Environment="SERVER_PORT=8082"
Environment="STRIPE_SECRET_KEY=sk_test_..."

[Install]
WantedBy=multi-user.target
```
Save and exit (Ctrl+X, Y, Enter).

Enable the service:
```bash
sudo systemctl enable template-backend
```

### 4. Configure Nginx (Reverse Proxy)
Create an Nginx config for your site.
```bash
sudo nano /etc/nginx/sites-available/template-website
```
Paste this content:
```nginx
server {
    listen 80;
    server_name your_domain_or_ip;

    # Frontend (React)
    location / {
        root /var/www/template-website/frontend;
        index index.html;
        try_files $uri $uri/ /index.html;
    }

    # Backend API Proxy
    location /api {
        proxy_pass http://localhost:8082;
        proxy_set_header Host $host;
        proxy_set_header X-Real-IP $remote_addr;
    }
}
```
Enable the site:
```bash
sudo ln -s /etc/nginx/sites-available/template-website /etc/nginx/sites-enabled/
sudo rm /etc/nginx/sites-enabled/default  # Remove default if not needed
sudo nginx -t  # Test config
sudo systemctl restart nginx
```

### 5. Create Directory Structure & Permissions
```bash
sudo mkdir -p /var/www/template-website/backend
sudo mkdir -p /var/www/template-website/frontend
sudo chown -R root:root /var/www/template-website
sudo chmod -R 755 /var/www/template-website
```

## Step 2: GitHub Repository Setup

1.  Initialize Git locally (if not done):
    ```bash
    git init
    git add .
    git commit -m "Initial commit"
    ```
2.  Create a repo on GitHub.
3.  Push your code:
    ```bash
    git remote add origin https://github.com/yourusername/your-repo.git
    git push -u origin main
    ```

## Step 3: Configure GitHub Secrets

Go to your GitHub Repository -> **Settings** -> **Secrets and variables** -> **Actions** -> **New repository secret**.

Add the following secrets:

1.  **SSH_HOST**: Your Droplet's IP address (e.g., `192.168.1.1`).
2.  **SSH_USERNAME**: `root` (or another user you created).
3.  **SSH_KEY**: Your **Private** SSH Key. 
    - Can be generated on your local machine with `ssh-keygen -t rsa -b 4096`.
    - Add the **Public** key (`id_rsa.pub`) to `~/.ssh/authorized_keys` on your Droplet.
    - Copy the **Private** key (`id_rsa`) content here.

## Step 4: Deploy

Push a change to the `main` branch. GitHub Actions will:
1.  Build the Spring Boot JAR.
2.  Build the React Frontend.
3.  SCP the files to your Droplet.
4.  Restart the backend service and Nginx.

---
**Troubleshooting:**
- Check backend logs: `sudo journalctl -u template-backend -f`
- Check Nginx logs: `sudo tail -f /var/log/nginx/error.log`
