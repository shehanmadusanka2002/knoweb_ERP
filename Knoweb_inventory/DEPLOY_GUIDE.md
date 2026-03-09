# Deploy Guide for Knoweb Inventory on Ubuntu Droplet

## Prerequisites
Ensure Docker and Docker Compose are installed on your server.
```bash
sudo apt update
sudo apt install docker.io docker-compose-v2 -y
```

## Step 1: Upload Files
Upload the entire `Knoweb_inventory` folder to `/var/www/inventory` on your server.

## Step 2: Build & Start Microservices
Navigate to the project folder on server:
```bash
cd /var/www/inventory
docker compose -f docker-compose.prod.yml up -d --build
```

## Step 3: Build Frontend
Navigate to frontend folder:
```bash
cd /var/www/inventory/inventory-frontend
npm install
npm run build
```

## Step 4: Configure Nginx
Open your configuration:
```bash
sudo nano /etc/nginx/sites-available/default
```
Copy content from `nginx_inventory.conf` into the `server` block. 
Make sure the `alias` path points to `/var/www/inventory/inventory-frontend/dist`.

Restart Nginx:
```bash
sudo systemctl restart nginx
```

## Verification
Access via: `http://YOUR_SERVER_IP/inventory`
API Gateway: `http://YOUR_SERVER_IP/inventory-api/actuator/health`
Eureka Dashboard (Internal only): `http://YOUR_SERVER_IP:8761`
