#!/bin/bash

# Deploy to AWS EKS Script for mini-java-app
# This script deploys the containerized application to AWS EKS

set -e
set -o pipefail

PROJECT_NAME="mini-java-app"

echo "=========================================="
echo "AWS EKS Deployment Script"
echo "Project: $PROJECT_NAME"
echo "=========================================="
echo ""

# Prompt for AWS EKS configuration
read -p "Enter AWS Region (e.g., us-east-1): " AWS_REGION
read -p "Enter EKS Cluster Name: " CLUSTER_NAME
read -p "Enter Docker Image URI (full path with tag): " IMAGE_URI

echo ""
echo "=== Optional Environment Variables ==="
echo "Press Enter to skip any variable you don't want to set"
echo ""

# Database Configuration
read -p "Enter DATABASE_URL (or press Enter to skip): " DATABASE_URL
read -p "Enter DB_USERNAME (or press Enter to skip): " DB_USERNAME
read -sp "Enter DB_PASSWORD (or press Enter to skip): " DB_PASSWORD
echo ""

# Redis Configuration
read -p "Enter REDIS_HOST (or press Enter to skip): " REDIS_HOST
read -p "Enter REDIS_PORT (or press Enter to skip): " REDIS_PORT
read -sp "Enter REDIS_PASSWORD (or press Enter to skip): " REDIS_PASSWORD
echo ""

# External API Configuration
read -p "Enter EXTERNAL_API_URL (or press Enter to skip): " EXTERNAL_API_URL
read -p "Enter EXTERNAL_API_KEY (or press Enter to skip): " EXTERNAL_API_KEY

# Payment Service Configuration
read -p "Enter PAYMENT_SERVICE_URL (or press Enter to skip): " PAYMENT_SERVICE_URL
read -p "Enter PAYMENT_SERVICE_USERNAME (or press Enter to skip): " PAYMENT_SERVICE_USERNAME
read -sp "Enter PAYMENT_SERVICE_PASSWORD (or press Enter to skip): " PAYMENT_SERVICE_PASSWORD
echo ""

# AWS S3 Configuration
read -p "Enter CONFIG_S3_BUCKET (or press Enter to skip): " CONFIG_S3_BUCKET
read -p "Enter LOG_S3_BUCKET (or press Enter to skip): " LOG_S3_BUCKET
read -p "Enter UPLOAD_S3_BUCKET (or press Enter to skip): " UPLOAD_S3_BUCKET

# Security Configuration
read -sp "Enter JWT_SECRET (or press Enter to skip): " JWT_SECRET
echo ""
read -p "Enter ADMIN_USERNAME (or press Enter to skip): " ADMIN_USERNAME
read -sp "Enter ADMIN_PASSWORD (or press Enter to skip): " ADMIN_PASSWORD
echo ""
read -sp "Enter ENCRYPTION_KEY (or press Enter to skip): " ENCRYPTION_KEY
echo ""

# Monitoring Configuration
read -p "Enter MONITORING_ENDPOINT (or press Enter to skip): " MONITORING_ENDPOINT
read -p "Enter MONITORING_USERNAME (or press Enter to skip): " MONITORING_USERNAME
read -sp "Enter MONITORING_PASSWORD (or press Enter to skip): " MONITORING_PASSWORD
echo ""

# RabbitMQ Configuration
read -p "Enter RABBITMQ_HOST (or press Enter to skip): " RABBITMQ_HOST
read -p "Enter RABBITMQ_PORT (or press Enter to skip): " RABBITMQ_PORT
read -p "Enter RABBITMQ_USERNAME (or press Enter to skip): " RABBITMQ_USERNAME
read -sp "Enter RABBITMQ_PASSWORD (or press Enter to skip): " RABBITMQ_PASSWORD
echo ""

echo ""
echo "=========================================="
echo "Configuring kubectl for EKS"
echo "=========================================="

aws eks update-kubeconfig --region $AWS_REGION --name $CLUSTER_NAME

if [ $? -ne 0 ]; then
    echo "ERROR: Failed to configure kubectl for EKS cluster"
    exit 1
fi

echo ""
echo "Verifying cluster connectivity..."
kubectl cluster-info || exit 1

echo ""
echo "=========================================="
echo "Updating Kubernetes Manifests"
echo "=========================================="

# Create temporary copies of manifests
cp kubernetes/deployment.yaml kubernetes/deployment.yaml.tmp
cp kubernetes/service.yaml kubernetes/service.yaml.tmp
cp kubernetes/ingress.yaml kubernetes/ingress.yaml.tmp
cp kubernetes/namespace.yaml kubernetes/namespace.yaml.tmp

# Replace IMAGE_URI placeholder
sed -i "s|{{IMAGE_URI}}|$IMAGE_URI|g" kubernetes/deployment.yaml.tmp

# Replace environment variable placeholders
sed -i "s|{{DATABASE_URL}}|${DATABASE_URL:-jdbc:mysql://mysql-host:3306/mini_app_db}|g" kubernetes/deployment.yaml.tmp
sed -i "s|{{DB_USERNAME}}|${DB_USERNAME:-root}|g" kubernetes/deployment.yaml.tmp
sed -i "s|{{DB_PASSWORD}}|${DB_PASSWORD:-password123}|g" kubernetes/deployment.yaml.tmp

sed -i "s|{{REDIS_HOST}}|${REDIS_HOST:-redis-host}|g" kubernetes/deployment.yaml.tmp
sed -i "s|{{REDIS_PORT}}|${REDIS_PORT:-6379}|g" kubernetes/deployment.yaml.tmp
sed -i "s|{{REDIS_PASSWORD}}|${REDIS_PASSWORD:-}|g" kubernetes/deployment.yaml.tmp

sed -i "s|{{EXTERNAL_API_URL}}|${EXTERNAL_API_URL:-http://api.example.com:8080/v1}|g" kubernetes/deployment.yaml.tmp
sed -i "s|{{EXTERNAL_API_KEY}}|${EXTERNAL_API_KEY:-}|g" kubernetes/deployment.yaml.tmp

sed -i "s|{{PAYMENT_SERVICE_URL}}|${PAYMENT_SERVICE_URL:-https://payment.internal.company.com/process}|g" kubernetes/deployment.yaml.tmp
sed -i "s|{{PAYMENT_SERVICE_USERNAME}}|${PAYMENT_SERVICE_USERNAME:-}|g" kubernetes/deployment.yaml.tmp
sed -i "s|{{PAYMENT_SERVICE_PASSWORD}}|${PAYMENT_SERVICE_PASSWORD:-}|g" kubernetes/deployment.yaml.tmp

sed -i "s|{{CONFIG_S3_BUCKET}}|${CONFIG_S3_BUCKET:-app-config-bucket}|g" kubernetes/deployment.yaml.tmp
sed -i "s|{{LOG_S3_BUCKET}}|${LOG_S3_BUCKET:-app-logs-bucket}|g" kubernetes/deployment.yaml.tmp
sed -i "s|{{UPLOAD_S3_BUCKET}}|${UPLOAD_S3_BUCKET:-app-uploads-bucket}|g" kubernetes/deployment.yaml.tmp

sed -i "s|{{JWT_SECRET}}|${JWT_SECRET:-}|g" kubernetes/deployment.yaml.tmp
sed -i "s|{{ADMIN_USERNAME}}|${ADMIN_USERNAME:-}|g" kubernetes/deployment.yaml.tmp
sed -i "s|{{ADMIN_PASSWORD}}|${ADMIN_PASSWORD:-}|g" kubernetes/deployment.yaml.tmp
sed -i "s|{{ENCRYPTION_KEY}}|${ENCRYPTION_KEY:-}|g" kubernetes/deployment.yaml.tmp

sed -i "s|{{MONITORING_ENDPOINT}}|${MONITORING_ENDPOINT:-http://monitoring.internal.company.com:9090/metrics}|g" kubernetes/deployment.yaml.tmp
sed -i "s|{{MONITORING_USERNAME}}|${MONITORING_USERNAME:-}|g" kubernetes/deployment.yaml.tmp
sed -i "s|{{MONITORING_PASSWORD}}|${MONITORING_PASSWORD:-}|g" kubernetes/deployment.yaml.tmp

sed -i "s|{{RABBITMQ_HOST}}|${RABBITMQ_HOST:-rabbitmq.internal.company.com}|g" kubernetes/deployment.yaml.tmp
sed -i "s|{{RABBITMQ_PORT}}|${RABBITMQ_PORT:-5672}|g" kubernetes/deployment.yaml.tmp
sed -i "s|{{RABBITMQ_USERNAME}}|${RABBITMQ_USERNAME:-}|g" kubernetes/deployment.yaml.tmp
sed -i "s|{{RABBITMQ_PASSWORD}}|${RABBITMQ_PASSWORD:-}|g" kubernetes/deployment.yaml.tmp

sed -i "s|{{AWS_REGION}}|${AWS_REGION}|g" kubernetes/deployment.yaml.tmp

echo "Manifests updated successfully"

echo ""
echo "=========================================="
echo "Deploying to EKS Cluster"
echo "=========================================="

echo "Creating namespace..."
kubectl apply -f kubernetes/namespace.yaml.tmp

echo ""
echo "Deploying application..."
kubectl apply -f kubernetes/deployment.yaml.tmp

echo ""
echo "Creating service..."
kubectl apply -f kubernetes/service.yaml.tmp

echo ""
echo "Creating ingress..."
kubectl apply -f kubernetes/ingress.yaml.tmp

echo ""
echo "=========================================="
echo "Waiting for Deployment Rollout"
echo "=========================================="

kubectl rollout status deployment/mini-java-app -n mini-java-app --timeout=5m

if [ $? -ne 0 ]; then
    echo "ERROR: Deployment rollout failed or timed out"
    echo "Rolling back deployment..."
    kubectl rollout undo deployment/mini-java-app -n mini-java-app
    rm -f kubernetes/*.tmp
    exit 1
fi

echo ""
echo "=========================================="
echo "Verifying Deployment"
echo "=========================================="

kubectl get pods,svc,ingress -n mini-java-app

echo ""
echo "=========================================="
echo "Deployment Complete!"
echo "=========================================="

# Get ingress URL
INGRESS_URL=$(kubectl get ingress mini-java-app-ingress -n mini-java-app -o jsonpath='{.status.loadBalancer.ingress[0].hostname}' 2>/dev/null || echo "Pending...")

echo ""
echo "Application Details:"
echo "  Namespace: mini-java-app"
echo "  Deployment: mini-java-app"
echo "  Service: mini-java-app-service"
echo "  Ingress URL: $INGRESS_URL"
echo ""
echo "Health Check: http://$INGRESS_URL/actuator/health"
echo ""
echo "To view logs: kubectl logs -f deployment/mini-java-app -n mini-java-app"
echo "To view pods: kubectl get pods -n mini-java-app"
echo ""

# Clean up temporary files
rm -f kubernetes/*.tmp

echo "=========================================="
