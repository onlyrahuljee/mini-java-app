@echo off
setlocal enabledelayedexpansion

REM Deploy to Azure AKS Script for mini-java-app
REM This script deploys the application to Azure Kubernetes Service

set PROJECT_NAME=mini-java-app

echo ==========================================
echo Azure AKS Deployment Script
echo Project: %PROJECT_NAME%
echo ==========================================
echo.

REM Prompt for Azure AKS details
set /p RESOURCE_GROUP="Enter Azure Resource Group name: "
set /p CLUSTER_NAME="Enter AKS Cluster name: "
set /p IMAGE_URI="Enter Docker image URI (e.g., myregistry.azurecr.io/mini-java-app:latest): "

if "!RESOURCE_GROUP!"=="" (
    echo ERROR: Resource Group is required.
    exit /b 1
)
if "!CLUSTER_NAME!"=="" (
    echo ERROR: Cluster name is required.
    exit /b 1
)
if "!IMAGE_URI!"=="" (
    echo ERROR: Image URI is required.
    exit /b 1
)

echo.
echo --- Environment Variables Configuration ---
echo Please provide values for the following environment variables.
echo Press Enter to skip optional variables.
echo.

REM Database Configuration
set /p DB_HOST="Enter DB_HOST (database hostname): "
set /p DB_PORT="Enter DB_PORT (default 3306): "
if "!DB_PORT!"=="" set DB_PORT=3306
set /p DB_NAME="Enter DB_NAME (database name): "
set /p DB_USERNAME="Enter DB_USERNAME (database username): "
set /p DB_PASSWORD="Enter DB_PASSWORD (database password): "

REM Redis Configuration
set /p REDIS_HOST="Enter REDIS_HOST (Redis hostname): "
set /p REDIS_PORT="Enter REDIS_PORT (default 6379): "
if "!REDIS_PORT!"=="" set REDIS_PORT=6379
set /p REDIS_PASSWORD="Enter REDIS_PASSWORD (Redis password, optional): "

REM External API Configuration
set /p EXTERNAL_API_URL="Enter EXTERNAL_API_URL (external API URL, optional): "
set /p EXTERNAL_API_KEY="Enter EXTERNAL_API_KEY (external API key, optional): "

REM Payment Service Configuration
set /p PAYMENT_SERVICE_URL="Enter PAYMENT_SERVICE_URL (payment service URL, optional): "
set /p PAYMENT_SERVICE_USERNAME="Enter PAYMENT_SERVICE_USERNAME (payment service username, optional): "
set /p PAYMENT_SERVICE_PASSWORD="Enter PAYMENT_SERVICE_PASSWORD (payment service password, optional): "

REM Azure Blob Storage Configuration
set /p AZURE_STORAGE_CONNECTION_STRING="Enter AZURE_STORAGE_CONNECTION_STRING (Azure Storage connection string, optional): "

REM Security Configuration
set /p JWT_SECRET="Enter JWT_SECRET (JWT secret key, optional): "
set /p ADMIN_USERNAME="Enter ADMIN_USERNAME (admin username, optional): "
set /p ADMIN_PASSWORD="Enter ADMIN_PASSWORD (admin password, optional): "
set /p ENCRYPTION_KEY="Enter ENCRYPTION_KEY (encryption key, optional): "

REM Monitoring Configuration
set /p MONITORING_ENDPOINT="Enter MONITORING_ENDPOINT (monitoring endpoint, optional): "
set /p MONITORING_USERNAME="Enter MONITORING_USERNAME (monitoring username, optional): "
set /p MONITORING_PASSWORD="Enter MONITORING_PASSWORD (monitoring password, optional): "

REM Messaging Configuration
set /p RABBITMQ_HOST="Enter RABBITMQ_HOST (RabbitMQ hostname, optional): "
set /p RABBITMQ_PORT="Enter RABBITMQ_PORT (default 5672): "
if "!RABBITMQ_PORT!"=="" set RABBITMQ_PORT=5672
set /p RABBITMQ_USERNAME="Enter RABBITMQ_USERNAME (RabbitMQ username, optional): "
set /p RABBITMQ_PASSWORD="Enter RABBITMQ_PASSWORD (RabbitMQ password, optional): "

echo.
echo ==========================================
echo Configuring kubectl for AKS...
echo ==========================================

az aks get-credentials --resource-group "!RESOURCE_GROUP!" --name "!CLUSTER_NAME!" --overwrite-existing

if !ERRORLEVEL! neq 0 (
    echo ERROR: Failed to get AKS credentials.
    exit /b 1
)

echo.
echo Verifying cluster connectivity...
kubectl cluster-info

if !ERRORLEVEL! neq 0 (
    echo ERROR: Cannot connect to Kubernetes cluster.
    exit /b 1
)

echo.
echo ==========================================
echo Updating Kubernetes manifests...
echo ==========================================

REM Create temporary directory for updated manifests
set TEMP_DIR=%TEMP%\k8s-deploy-%RANDOM%
mkdir "!TEMP_DIR!"
xcopy /E /I /Q kubernetes "!TEMP_DIR!"

REM Update IMAGE_URI placeholder using PowerShell
powershell -Command "(Get-Content '!TEMP_DIR!\deployment.yaml') -replace '{{IMAGE_URI}}', '!IMAGE_URI!' | Set-Content '!TEMP_DIR!\deployment.yaml'"

REM Update environment variable placeholders
if not "!DB_HOST!"=="" powershell -Command "(Get-Content '!TEMP_DIR!\deployment.yaml') -replace '{{DB_HOST}}', '!DB_HOST!' | Set-Content '!TEMP_DIR!\deployment.yaml'"
if not "!DB_PORT!"=="" powershell -Command "(Get-Content '!TEMP_DIR!\deployment.yaml') -replace '{{DB_PORT}}', '!DB_PORT!' | Set-Content '!TEMP_DIR!\deployment.yaml'"
if not "!DB_NAME!"=="" powershell -Command "(Get-Content '!TEMP_DIR!\deployment.yaml') -replace '{{DB_NAME}}', '!DB_NAME!' | Set-Content '!TEMP_DIR!\deployment.yaml'"
if not "!DB_USERNAME!"=="" powershell -Command "(Get-Content '!TEMP_DIR!\deployment.yaml') -replace '{{DB_USERNAME}}', '!DB_USERNAME!' | Set-Content '!TEMP_DIR!\deployment.yaml'"
if not "!DB_PASSWORD!"=="" powershell -Command "(Get-Content '!TEMP_DIR!\deployment.yaml') -replace '{{DB_PASSWORD}}', '!DB_PASSWORD!' | Set-Content '!TEMP_DIR!\deployment.yaml'"

if not "!REDIS_HOST!"=="" powershell -Command "(Get-Content '!TEMP_DIR!\deployment.yaml') -replace '{{REDIS_HOST}}', '!REDIS_HOST!' | Set-Content '!TEMP_DIR!\deployment.yaml'"
if not "!REDIS_PORT!"=="" powershell -Command "(Get-Content '!TEMP_DIR!\deployment.yaml') -replace '{{REDIS_PORT}}', '!REDIS_PORT!' | Set-Content '!TEMP_DIR!\deployment.yaml'"
if not "!REDIS_PASSWORD!"=="" powershell -Command "(Get-Content '!TEMP_DIR!\deployment.yaml') -replace '{{REDIS_PASSWORD}}', '!REDIS_PASSWORD!' | Set-Content '!TEMP_DIR!\deployment.yaml'"

if not "!EXTERNAL_API_URL!"=="" powershell -Command "(Get-Content '!TEMP_DIR!\deployment.yaml') -replace '{{EXTERNAL_API_URL}}', '!EXTERNAL_API_URL!' | Set-Content '!TEMP_DIR!\deployment.yaml'"
if not "!EXTERNAL_API_KEY!"=="" powershell -Command "(Get-Content '!TEMP_DIR!\deployment.yaml') -replace '{{EXTERNAL_API_KEY}}', '!EXTERNAL_API_KEY!' | Set-Content '!TEMP_DIR!\deployment.yaml'"

if not "!PAYMENT_SERVICE_URL!"=="" powershell -Command "(Get-Content '!TEMP_DIR!\deployment.yaml') -replace '{{PAYMENT_SERVICE_URL}}', '!PAYMENT_SERVICE_URL!' | Set-Content '!TEMP_DIR!\deployment.yaml'"
if not "!PAYMENT_SERVICE_USERNAME!"=="" powershell -Command "(Get-Content '!TEMP_DIR!\deployment.yaml') -replace '{{PAYMENT_SERVICE_USERNAME}}', '!PAYMENT_SERVICE_USERNAME!' | Set-Content '!TEMP_DIR!\deployment.yaml'"
if not "!PAYMENT_SERVICE_PASSWORD!"=="" powershell -Command "(Get-Content '!TEMP_DIR!\deployment.yaml') -replace '{{PAYMENT_SERVICE_PASSWORD}}', '!PAYMENT_SERVICE_PASSWORD!' | Set-Content '!TEMP_DIR!\deployment.yaml'"

if not "!AZURE_STORAGE_CONNECTION_STRING!"=="" powershell -Command "(Get-Content '!TEMP_DIR!\deployment.yaml') -replace '{{AZURE_STORAGE_CONNECTION_STRING}}', '!AZURE_STORAGE_CONNECTION_STRING!' | Set-Content '!TEMP_DIR!\deployment.yaml'"

if not "!JWT_SECRET!"=="" powershell -Command "(Get-Content '!TEMP_DIR!\deployment.yaml') -replace '{{JWT_SECRET}}', '!JWT_SECRET!' | Set-Content '!TEMP_DIR!\deployment.yaml'"
if not "!ADMIN_USERNAME!"=="" powershell -Command "(Get-Content '!TEMP_DIR!\deployment.yaml') -replace '{{ADMIN_USERNAME}}', '!ADMIN_USERNAME!' | Set-Content '!TEMP_DIR!\deployment.yaml'"
if not "!ADMIN_PASSWORD!"=="" powershell -Command "(Get-Content '!TEMP_DIR!\deployment.yaml') -replace '{{ADMIN_PASSWORD}}', '!ADMIN_PASSWORD!' | Set-Content '!TEMP_DIR!\deployment.yaml'"
if not "!ENCRYPTION_KEY!"=="" powershell -Command "(Get-Content '!TEMP_DIR!\deployment.yaml') -replace '{{ENCRYPTION_KEY}}', '!ENCRYPTION_KEY!' | Set-Content '!TEMP_DIR!\deployment.yaml'"

if not "!MONITORING_ENDPOINT!"=="" powershell -Command "(Get-Content '!TEMP_DIR!\deployment.yaml') -replace '{{MONITORING_ENDPOINT}}', '!MONITORING_ENDPOINT!' | Set-Content '!TEMP_DIR!\deployment.yaml'"
if not "!MONITORING_USERNAME!"=="" powershell -Command "(Get-Content '!TEMP_DIR!\deployment.yaml') -replace '{{MONITORING_USERNAME}}', '!MONITORING_USERNAME!' | Set-Content '!TEMP_DIR!\deployment.yaml'"
if not "!MONITORING_PASSWORD!"=="" powershell -Command "(Get-Content '!TEMP_DIR!\deployment.yaml') -replace '{{MONITORING_PASSWORD}}', '!MONITORING_PASSWORD!' | Set-Content '!TEMP_DIR!\deployment.yaml'"

if not "!RABBITMQ_HOST!"=="" powershell -Command "(Get-Content '!TEMP_DIR!\deployment.yaml') -replace '{{RABBITMQ_HOST}}', '!RABBITMQ_HOST!' | Set-Content '!TEMP_DIR!\deployment.yaml'"
if not "!RABBITMQ_PORT!"=="" powershell -Command "(Get-Content '!TEMP_DIR!\deployment.yaml') -replace '{{RABBITMQ_PORT}}', '!RABBITMQ_PORT!' | Set-Content '!TEMP_DIR!\deployment.yaml'"
if not "!RABBITMQ_USERNAME!"=="" powershell -Command "(Get-Content '!TEMP_DIR!\deployment.yaml') -replace '{{RABBITMQ_USERNAME}}', '!RABBITMQ_USERNAME!' | Set-Content '!TEMP_DIR!\deployment.yaml'"
if not "!RABBITMQ_PASSWORD!"=="" powershell -Command "(Get-Content '!TEMP_DIR!\deployment.yaml') -replace '{{RABBITMQ_PASSWORD}}', '!RABBITMQ_PASSWORD!' | Set-Content '!TEMP_DIR!\deployment.yaml'"

echo Manifests updated successfully.

echo.
echo ==========================================
echo Applying Kubernetes manifests...
echo ==========================================

REM Apply namespace
echo Creating namespace...
kubectl apply -f "!TEMP_DIR!\namespace.yaml"

REM Apply deployment
echo Creating deployment...
kubectl apply -f "!TEMP_DIR!\deployment.yaml"

REM Apply service
echo Creating service...
kubectl apply -f "!TEMP_DIR!\service.yaml"

REM Apply ingress
echo Creating ingress...
kubectl apply -f "!TEMP_DIR!\ingress.yaml"

echo.
echo ==========================================
echo Waiting for deployment rollout...
echo ==========================================

kubectl rollout status deployment/%PROJECT_NAME% -n %PROJECT_NAME% --timeout=5m

if !ERRORLEVEL! neq 0 (
    echo WARNING: Deployment rollout did not complete successfully.
    echo Check pod status with: kubectl get pods -n %PROJECT_NAME%
)

echo.
echo ==========================================
echo Deployment Status
echo ==========================================

kubectl get pods,svc,ingress -n %PROJECT_NAME%

echo.
echo ==========================================
echo SUCCESS!
echo ==========================================
echo Application deployed to Azure AKS.
echo.
echo Access your application:
echo - Internal: http://mini-java-app-service.%PROJECT_NAME%.svc.cluster.local
echo - External: Check ingress address above
echo.
echo Useful commands:
echo - View pods: kubectl get pods -n %PROJECT_NAME%
echo - View logs: kubectl logs -f deployment/%PROJECT_NAME% -n %PROJECT_NAME%
echo - Describe deployment: kubectl describe deployment %PROJECT_NAME% -n %PROJECT_NAME%
echo ==========================================

REM Cleanup temporary directory
rmdir /S /Q "!TEMP_DIR!"

endlocal
