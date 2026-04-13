#!/bin/bash

# Deploy to Azure AKS Script for mini-java-app
# This script deploys the application to Azure Kubernetes Service

set -e
set -o pipefail

PROJECT_NAME="mini-java-app"

echo "=========================================="
echo "Azure AKS Deployment Script"
echo "Project: $PROJECT_NAME"
echo "=========================================="
echo ""

# Prompt for Azure AKS details
read -p "Enter Azure Resource Group name: " RESOURCE_GROUP
read -p "Enter AKS Cluster name: " CLUSTER_NAME
read -p "Enter Docker image URI (e.g., myregistry.azurecr.io/mini-java-app:latest): " IMAGE_URI

if [ -z "$RESOURCE_GROUP" ] || [ -z "$CLUSTER_NAME" ] || [ -z "$IMAGE_URI" ]; then
    echo "ERROR: All fields are required."
    exit 1
fi

echo ""
echo "--- Environment Variables Configuration ---"
echo "Please provide values for the following environment variables."
echo "Press Enter to skip optional variables."
echo ""

# Database Configuration
read -p "Enter DB_HOST (database hostname): " DB_HOST
read -p "Enter DB_PORT (default: 3306): " DB_PORT
DB_PORT=${DB_PORT:-3306}
read -p "Enter DB_NAME (database name): " DB_NAME
read -p "Enter DB_USERNAME (database username): " DB_USERNAME
read -sp "Enter DB_PASSWORD (database password): " DB_PASSWORD
echo ""

# Redis Configuration
read -p "Enter REDIS_HOST (Redis hostname): " REDIS_HOST
read -p "Enter REDIS_PORT (default: 6379): " REDIS_PORT
REDIS_PORT=${REDIS_PORT:-6379}
read -sp "Enter REDIS_PASSWORD (Redis password, optional): " REDIS_PASSWORD
echo ""

# External API Configuration
read -p "Enter EXTERNAL_API_URL (external API URL, optional): " EXTERNAL_API_URL
read -p "Enter EXTERNAL_API_KEY (external API key, optional): " EXTERNAL_API_KEY

# Payment Service Configuration
read -p "Enter PAYMENT_SERVICE_URL (payment service URL, optional): " PAYMENT_SERVICE_URL
read -p "Enter PAYMENT_SERVICE_USERNAME (payment service username, optional): " PAYMENT_SERVICE_USERNAME
read -sp "Enter PAYMENT_SERVICE_PASSWORD (payment service password, optional): " PAYMENT_SERVICE_PASSWORD
echo ""

# Azure Blob Storage Configuration
read -p "Enter AZURE_STORAGE_CONNECTION_STRING (Azure Storage connection string, optional): " AZURE_STORAGE_CONNECTION_STRING

# Security Configuration
read -sp "Enter JWT_SECRET (JWT secret key, optional): " JWT_SECRET
echo ""
read -p "Enter ADMIN_USERNAME (admin username, optional): " ADMIN_USERNAME
read -sp "Enter ADMIN_PASSWORD (admin password, optional): " ADMIN_PASSWORD
echo ""
read -sp "Enter ENCRYPTION_KEY (encryption key, optional): " ENCRYPTION_KEY
echo ""

# Monitoring Configuration
read -p "Enter MONITORING_ENDPOINT (monitoring endpoint, optional): " MONITORING_ENDPOINT
read -p "Enter MONITORING_USERNAME (monitoring username, optional): " MONITORING_USERNAME
read -sp "Enter MONITORING_PASSWORD (monitoring password, optional): " MONITORING_PASSWORD
echo ""

# Messaging Configuration
read -p "Enter RABBITMQ_HOST (RabbitMQ hostname, optional): " RABBITMQ_HOST
read -p "Enter RABBITMQ_PORT (default: 5672): " RABBITMQ_PORT
RABBITMQ_PORT=${RABBITMQ_PORT:-5672}
read -p "Enter RABBITMQ_USERNAME (RabbitMQ username, optional): " RABBITMQ_USERNAME
read -sp "Enter RABBITMQ_PASSWORD (RabbitMQ password, optional): " RABBITMQ_PASSWORD
echo ""

echo ""
echo "=========================================="
echo "Configuring kubectl for AKS..."
echo "=========================================="

az aks get-credentials --resource-group "$RESOURCE_GROUP" --name "$CLUSTER_NAME" --overwrite-existing

if [ $? -ne 0 ]; then
    echo "ERROR: Failed to get AKS credentials."
    exit 1
fi

echo ""
echo "Verifying cluster connectivity..."
kubectl cluster-info

if [ $? -ne 0 ]; then
    echo "ERROR: Cannot connect to Kubernetes cluster."
    exit 1
fi

echo ""
echo "=========================================="
echo "Updating Kubernetes manifests..."
echo "=========================================="

# Create temporary directory for updated manifests
TEMP_DIR=$(mktemp -d)
cp -r kubernetes/* "$TEMP_DIR/"

# Update IMAGE_URI placeholder
sed -i "s|{{IMAGE_URI}}|$IMAGE_URI|g" "$TEMP_DIR/deployment.yaml"

# Update environment variable placeholders
sed -i "s|{{DB_HOST}}|${DB_HOST:-localhost}|g" "$TEMP_DIR/deployment.yaml"
sed -i "s|{{DB_PORT}}|${DB_PORT:-3306}|g" "$TEMP_DIR/deployment.yaml"
sed -i "s|{{DB_NAME}}|${DB_NAME:-mini_app_db}|g" "$TEMP_DIR/deployment.yaml"
sed -i "s|{{DB_USERNAME}}|${DB_USERNAME:-root}|g" "$TEMP_DIR/deployment.yaml"
sed -i "s|{{DB_PASSWORD}}|${DB_PASSWORD:-password123}|g" "$TEMP_DIR/deployment.yaml"

sed -i "s|{{REDIS_HOST}}|${REDIS_HOST:-localhost}|g" "$TEMP_DIR/deployment.yaml"
sed -i "s|{{REDIS_PORT}}|${REDIS_PORT:-6379}|g" "$TEMP_DIR/deployment.yaml"
sed -i "s|{{REDIS_PASSWORD}}|${REDIS_PASSWORD:-}|g" "$TEMP_DIR/deployment.yaml"

sed -i "s|{{EXTERNAL_API_URL}}|${EXTERNAL_API_URL:-http://api.example.com:8080/v1}|g" "$TEMP_DIR/deployment.yaml"
sed -i "s|{{EXTERNAL_API_KEY}}|${EXTERNAL_API_KEY:-}|g" "$TEMP_DIR/deployment.yaml"

sed -i "s|{{PAYMENT_SERVICE_URL}}|${PAYMENT_SERVICE_URL:-https://payment.internal.company.com/process}|g" "$TEMP_DIR/deployment.yaml"
sed -i "s|{{PAYMENT_SERVICE_USERNAME}}|${PAYMENT_SERVICE_USERNAME:-}|g" "$TEMP_DIR/deployment.yaml"
sed -i "s|{{PAYMENT_SERVICE_PASSWORD}}|${PAYMENT_SERVICE_PASSWORD:-}|g" "$TEMP_DIR/deployment.yaml"

sed -i "s|{{AZURE_STORAGE_CONNECTION_STRING}}|${AZURE_STORAGE_CONNECTION_STRING:-}|g" "$TEMP_DIR/deployment.yaml"

sed -i "s|{{JWT_SECRET}}|${JWT_SECRET:-}|g" "$TEMP_DIR/deployment.yaml"
sed -i "s|{{ADMIN_USERNAME}}|${ADMIN_USERNAME:-}|g" "$TEMP_DIR/deployment.yaml"
sed -i "s|{{ADMIN_PASSWORD}}|${ADMIN_PASSWORD:-}|g" "$TEMP_DIR/deployment.yaml"
sed -i "s|{{ENCRYPTION_KEY}}|${ENCRYPTION_KEY:-}|g" "$TEMP_DIR/deployment.yaml"

sed -i "s|{{MONITORING_ENDPOINT}}|${MONITORING_ENDPOINT:-}|g" "$TEMP_DIR/deployment.yaml"
sed -i "s|{{MONITORING_USERNAME}}|${MONITORING_USERNAME:-}|g" "$TEMP_DIR/deployment.yaml"
sed -i "s|{{MONITORING_PASSWORD}}|${MONITORING_PASSWORD:-}|g" "$TEMP_DIR/deployment.yaml"

sed -i "s|{{RABBITMQ_HOST}}|${RABBITMQ_HOST:-localhost}|g" "$TEMP_DIR/deployment.yaml"
sed -i "s|{{RABBITMQ_PORT}}|${RABBITMQ_PORT:-5672}|g" "$TEMP_DIR/deployment.yaml"
sed -i "s|{{RABBITMQ_USERNAME}}|${RABBITMQ_USERNAME:-}|g" "$TEMP_DIR/deployment.yaml"
sed -i "s|{{RABBITMQ_PASSWORD}}|${RABBITMQ_PASSWORD:-}|g" "$TEMP_DIR/deployment.yaml"

echo "Manifests updated successfully."

echo ""
echo "=========================================="
echo "Applying Kubernetes manifests..."
echo "=========================================="

# Apply namespace
echo "Creating namespace..."
kubectl apply -f "$TEMP_DIR/namespace.yaml"

# Apply deployment
echo "Creating deployment..."
kubectl apply -f "$TEMP_DIR/deployment.yaml"

# Apply service
echo "Creating service..."
kubectl apply -f "$TEMP_DIR/service.yaml"

# Apply ingress
echo "Creating ingress..."
kubectl apply -f "$TEMP_DIR/ingress.yaml"

echo ""
echo "=========================================="
echo "Waiting for deployment rollout..."
echo "=========================================="

kubectl rollout status deployment/$PROJECT_NAME -n $PROJECT_NAME --timeout=5m

if [ $? -ne 0 ]; then
    echo "WARNING: Deployment rollout did not complete successfully."
    echo "Check pod status with: kubectl get pods -n $PROJECT_NAME"
fi

echo ""
echo "=========================================="
echo "Deployment Status"
echo "=========================================="

kubectl get pods,svc,ingress -n $PROJECT_NAME

echo ""
echo "=========================================="
echo "SUCCESS!"
echo "=========================================="
echo "Application deployed to Azure AKS."
echo ""
echo "Access your application:"
echo "- Internal: http://mini-java-app-service.$PROJECT_NAME.svc.cluster.local"
echo "- External: Check ingress address above"
echo ""
echo "Useful commands:"
echo "- View pods: kubectl get pods -n $PROJECT_NAME"
echo "- View logs: kubectl logs -f deployment/$PROJECT_NAME -n $PROJECT_NAME"
echo "- Describe deployment: kubectl describe deployment $PROJECT_NAME -n $PROJECT_NAME"
echo "=========================================="

# Cleanup temporary directory
rm -rf "$TEMP_DIR"
