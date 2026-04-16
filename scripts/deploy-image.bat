@echo off
setlocal enabledelayedexpansion

REM Deploy to AWS EKS Script for mini-java-app
REM This script deploys the containerized application to AWS EKS

set PROJECT_NAME=mini-java-app

echo ==========================================
echo AWS EKS Deployment Script
echo Project: %PROJECT_NAME%
echo ==========================================
echo.

REM Prompt for AWS EKS configuration
set /p AWS_REGION="Enter AWS Region (e.g., us-east-1): "
set /p CLUSTER_NAME="Enter EKS Cluster Name: "
set /p IMAGE_URI="Enter Docker Image URI (full path with tag): "

echo.
echo === Optional Environment Variables ===
echo Press Enter to skip any variable you don't want to set
echo.

REM Database Configuration
set /p DATABASE_URL="Enter DATABASE_URL (or press Enter to skip): "
set /p DB_USERNAME="Enter DB_USERNAME (or press Enter to skip): "
set /p DB_PASSWORD="Enter DB_PASSWORD (or press Enter to skip): "

REM Redis Configuration
set /p REDIS_HOST="Enter REDIS_HOST (or press Enter to skip): "
set /p REDIS_PORT="Enter REDIS_PORT (or press Enter to skip): "
set /p REDIS_PASSWORD="Enter REDIS_PASSWORD (or press Enter to skip): "

REM External API Configuration
set /p EXTERNAL_API_URL="Enter EXTERNAL_API_URL (or press Enter to skip): "
set /p EXTERNAL_API_KEY="Enter EXTERNAL_API_KEY (or press Enter to skip): "

REM Payment Service Configuration
set /p PAYMENT_SERVICE_URL="Enter PAYMENT_SERVICE_URL (or press Enter to skip): "
set /p PAYMENT_SERVICE_USERNAME="Enter PAYMENT_SERVICE_USERNAME (or press Enter to skip): "
set /p PAYMENT_SERVICE_PASSWORD="Enter PAYMENT_SERVICE_PASSWORD (or press Enter to skip): "

REM AWS S3 Configuration
set /p CONFIG_S3_BUCKET="Enter CONFIG_S3_BUCKET (or press Enter to skip): "
set /p LOG_S3_BUCKET="Enter LOG_S3_BUCKET (or press Enter to skip): "
set /p UPLOAD_S3_BUCKET="Enter UPLOAD_S3_BUCKET (or press Enter to skip): "

REM Security Configuration
set /p JWT_SECRET="Enter JWT_SECRET (or press Enter to skip): "
set /p ADMIN_USERNAME="Enter ADMIN_USERNAME (or press Enter to skip): "
set /p ADMIN_PASSWORD="Enter ADMIN_PASSWORD (or press Enter to skip): "
set /p ENCRYPTION_KEY="Enter ENCRYPTION_KEY (or press Enter to skip): "

REM Monitoring Configuration
set /p MONITORING_ENDPOINT="Enter MONITORING_ENDPOINT (or press Enter to skip): "
set /p MONITORING_USERNAME="Enter MONITORING_USERNAME (or press Enter to skip): "
set /p MONITORING_PASSWORD="Enter MONITORING_PASSWORD (or press Enter to skip): "

REM RabbitMQ Configuration
set /p RABBITMQ_HOST="Enter RABBITMQ_HOST (or press Enter to skip): "
set /p RABBITMQ_PORT="Enter RABBITMQ_PORT (or press Enter to skip): "
set /p RABBITMQ_USERNAME="Enter RABBITMQ_USERNAME (or press Enter to skip): "
set /p RABBITMQ_PASSWORD="Enter RABBITMQ_PASSWORD (or press Enter to skip): "

echo.
echo ==========================================
echo Configuring kubectl for EKS
echo ==========================================

aws eks update-kubeconfig --region !AWS_REGION! --name !CLUSTER_NAME!

if !ERRORLEVEL! neq 0 (
    echo ERROR: Failed to configure kubectl for EKS cluster
    exit /b 1
)

echo.
echo Verifying cluster connectivity...
kubectl cluster-info
if !ERRORLEVEL! neq 0 (
    echo ERROR: Failed to connect to cluster
    exit /b 1
)

echo.
echo ==========================================
echo Updating Kubernetes Manifests
echo ==========================================

REM Create temporary copies of manifests
copy kubernetes\deployment.yaml kubernetes\deployment.yaml.tmp >nul
copy kubernetes\service.yaml kubernetes\service.yaml.tmp >nul
copy kubernetes\ingress.yaml kubernetes\ingress.yaml.tmp >nul
copy kubernetes\namespace.yaml kubernetes\namespace.yaml.tmp >nul

REM Replace IMAGE_URI placeholder
powershell -Command "(Get-Content kubernetes\deployment.yaml.tmp) -replace '{{IMAGE_URI}}', '!IMAGE_URI!' | Set-Content kubernetes\deployment.yaml.tmp"

REM Set default values for empty variables
if "!DATABASE_URL!"=="" set DATABASE_URL=jdbc:mysql://mysql-host:3306/mini_app_db
if "!DB_USERNAME!"=="" set DB_USERNAME=root
if "!DB_PASSWORD!"=="" set DB_PASSWORD=password123
if "!REDIS_HOST!"=="" set REDIS_HOST=redis-host
if "!REDIS_PORT!"=="" set REDIS_PORT=6379
if "!EXTERNAL_API_URL!"=="" set EXTERNAL_API_URL=http://api.example.com:8080/v1
if "!PAYMENT_SERVICE_URL!"=="" set PAYMENT_SERVICE_URL=https://payment.internal.company.com/process
if "!CONFIG_S3_BUCKET!"=="" set CONFIG_S3_BUCKET=app-config-bucket
if "!LOG_S3_BUCKET!"=="" set LOG_S3_BUCKET=app-logs-bucket
if "!UPLOAD_S3_BUCKET!"=="" set UPLOAD_S3_BUCKET=app-uploads-bucket
if "!MONITORING_ENDPOINT!"=="" set MONITORING_ENDPOINT=http://monitoring.internal.company.com:9090/metrics
if "!RABBITMQ_HOST!"=="" set RABBITMQ_HOST=rabbitmq.internal.company.com
if "!RABBITMQ_PORT!"=="" set RABBITMQ_PORT=5672

REM Replace environment variable placeholders
powershell -Command "(Get-Content kubernetes\deployment.yaml.tmp) -replace '{{DATABASE_URL}}', '!DATABASE_URL!' | Set-Content kubernetes\deployment.yaml.tmp"
powershell -Command "(Get-Content kubernetes\deployment.yaml.tmp) -replace '{{DB_USERNAME}}', '!DB_USERNAME!' | Set-Content kubernetes\deployment.yaml.tmp"
powershell -Command "(Get-Content kubernetes\deployment.yaml.tmp) -replace '{{DB_PASSWORD}}', '!DB_PASSWORD!' | Set-Content kubernetes\deployment.yaml.tmp"
powershell -Command "(Get-Content kubernetes\deployment.yaml.tmp) -replace '{{REDIS_HOST}}', '!REDIS_HOST!' | Set-Content kubernetes\deployment.yaml.tmp"
powershell -Command "(Get-Content kubernetes\deployment.yaml.tmp) -replace '{{REDIS_PORT}}', '!REDIS_PORT!' | Set-Content kubernetes\deployment.yaml.tmp"
powershell -Command "(Get-Content kubernetes\deployment.yaml.tmp) -replace '{{REDIS_PASSWORD}}', '!REDIS_PASSWORD!' | Set-Content kubernetes\deployment.yaml.tmp"
powershell -Command "(Get-Content kubernetes\deployment.yaml.tmp) -replace '{{EXTERNAL_API_URL}}', '!EXTERNAL_API_URL!' | Set-Content kubernetes\deployment.yaml.tmp"
powershell -Command "(Get-Content kubernetes\deployment.yaml.tmp) -replace '{{EXTERNAL_API_KEY}}', '!EXTERNAL_API_KEY!' | Set-Content kubernetes\deployment.yaml.tmp"
powershell -Command "(Get-Content kubernetes\deployment.yaml.tmp) -replace '{{PAYMENT_SERVICE_URL}}', '!PAYMENT_SERVICE_URL!' | Set-Content kubernetes\deployment.yaml.tmp"
powershell -Command "(Get-Content kubernetes\deployment.yaml.tmp) -replace '{{PAYMENT_SERVICE_USERNAME}}', '!PAYMENT_SERVICE_USERNAME!' | Set-Content kubernetes\deployment.yaml.tmp"
powershell -Command "(Get-Content kubernetes\deployment.yaml.tmp) -replace '{{PAYMENT_SERVICE_PASSWORD}}', '!PAYMENT_SERVICE_PASSWORD!' | Set-Content kubernetes\deployment.yaml.tmp"
powershell -Command "(Get-Content kubernetes\deployment.yaml.tmp) -replace '{{CONFIG_S3_BUCKET}}', '!CONFIG_S3_BUCKET!' | Set-Content kubernetes\deployment.yaml.tmp"
powershell -Command "(Get-Content kubernetes\deployment.yaml.tmp) -replace '{{LOG_S3_BUCKET}}', '!LOG_S3_BUCKET!' | Set-Content kubernetes\deployment.yaml.tmp"
powershell -Command "(Get-Content kubernetes\deployment.yaml.tmp) -replace '{{UPLOAD_S3_BUCKET}}', '!UPLOAD_S3_BUCKET!' | Set-Content kubernetes\deployment.yaml.tmp"
powershell -Command "(Get-Content kubernetes\deployment.yaml.tmp) -replace '{{JWT_SECRET}}', '!JWT_SECRET!' | Set-Content kubernetes\deployment.yaml.tmp"
powershell -Command "(Get-Content kubernetes\deployment.yaml.tmp) -replace '{{ADMIN_USERNAME}}', '!ADMIN_USERNAME!' | Set-Content kubernetes\deployment.yaml.tmp"
powershell -Command "(Get-Content kubernetes\deployment.yaml.tmp) -replace '{{ADMIN_PASSWORD}}', '!ADMIN_PASSWORD!' | Set-Content kubernetes\deployment.yaml.tmp"
powershell -Command "(Get-Content kubernetes\deployment.yaml.tmp) -replace '{{ENCRYPTION_KEY}}', '!ENCRYPTION_KEY!' | Set-Content kubernetes\deployment.yaml.tmp"
powershell -Command "(Get-Content kubernetes\deployment.yaml.tmp) -replace '{{MONITORING_ENDPOINT}}', '!MONITORING_ENDPOINT!' | Set-Content kubernetes\deployment.yaml.tmp"
powershell -Command "(Get-Content kubernetes\deployment.yaml.tmp) -replace '{{MONITORING_USERNAME}}', '!MONITORING_USERNAME!' | Set-Content kubernetes\deployment.yaml.tmp"
powershell -Command "(Get-Content kubernetes\deployment.yaml.tmp) -replace '{{MONITORING_PASSWORD}}', '!MONITORING_PASSWORD!' | Set-Content kubernetes\deployment.yaml.tmp"
powershell -Command "(Get-Content kubernetes\deployment.yaml.tmp) -replace '{{RABBITMQ_HOST}}', '!RABBITMQ_HOST!' | Set-Content kubernetes\deployment.yaml.tmp"
powershell -Command "(Get-Content kubernetes\deployment.yaml.tmp) -replace '{{RABBITMQ_PORT}}', '!RABBITMQ_PORT!' | Set-Content kubernetes\deployment.yaml.tmp"
powershell -Command "(Get-Content kubernetes\deployment.yaml.tmp) -replace '{{RABBITMQ_USERNAME}}', '!RABBITMQ_USERNAME!' | Set-Content kubernetes\deployment.yaml.tmp"
powershell -Command "(Get-Content kubernetes\deployment.yaml.tmp) -replace '{{RABBITMQ_PASSWORD}}', '!RABBITMQ_PASSWORD!' | Set-Content kubernetes\deployment.yaml.tmp"
powershell -Command "(Get-Content kubernetes\deployment.yaml.tmp) -replace '{{AWS_REGION}}', '!AWS_REGION!' | Set-Content kubernetes\deployment.yaml.tmp"

echo Manifests updated successfully

echo.
echo ==========================================
echo Deploying to EKS Cluster
echo ==========================================

echo Creating namespace...
kubectl apply -f kubernetes\namespace.yaml.tmp

echo.
echo Deploying application...
kubectl apply -f kubernetes\deployment.yaml.tmp

echo.
echo Creating service...
kubectl apply -f kubernetes\service.yaml.tmp

echo.
echo Creating ingress...
kubectl apply -f kubernetes\ingress.yaml.tmp

echo.
echo ==========================================
echo Waiting for Deployment Rollout
echo ==========================================

kubectl rollout status deployment/mini-java-app -n mini-java-app --timeout=5m

if !ERRORLEVEL! neq 0 (
    echo ERROR: Deployment rollout failed or timed out
    echo Rolling back deployment...
    kubectl rollout undo deployment/mini-java-app -n mini-java-app
    del /q kubernetes\*.tmp
    exit /b 1
)

echo.
echo ==========================================
echo Verifying Deployment
echo ==========================================

kubectl get pods,svc,ingress -n mini-java-app

echo.
echo ==========================================
echo Deployment Complete!
echo ==========================================

REM Get ingress URL
for /f "tokens=*" %%i in ('kubectl get ingress mini-java-app-ingress -n mini-java-app -o jsonpath^="{.status.loadBalancer.ingress[0].hostname}" 2^>nul') do set INGRESS_URL=%%i
if "!INGRESS_URL!"=="" set INGRESS_URL=Pending...

echo.
echo Application Details:
echo   Namespace: mini-java-app
echo   Deployment: mini-java-app
echo   Service: mini-java-app-service
echo   Ingress URL: !INGRESS_URL!
echo.
echo Health Check: http://!INGRESS_URL!/actuator/health
echo.
echo To view logs: kubectl logs -f deployment/mini-java-app -n mini-java-app
echo To view pods: kubectl get pods -n mini-java-app
echo.

REM Clean up temporary files
del /q kubernetes\*.tmp

echo ==========================================

endlocal
