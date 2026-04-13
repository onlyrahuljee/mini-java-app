@echo off
setlocal enabledelayedexpansion

REM Build and Push Script for mini-java-app
REM Supports Azure ACR and Docker Hub registries

set PROJECT_NAME=mini-java-app

echo ==========================================
echo Docker Build and Push Script
echo Project: %PROJECT_NAME%
echo ==========================================
echo.

REM Sanitize project name for Docker tag (lowercase, hyphenate)
set IMAGE_NAME=%PROJECT_NAME%
for %%i in (A B C D E F G H I J K L M N O P Q R S T U V W X Y Z) do (
    set IMAGE_NAME=!IMAGE_NAME:%%i=%%i!
)
set IMAGE_NAME=%IMAGE_NAME: =-%
set IMAGE_NAME=%IMAGE_NAME%
powershell -Command "$name='%IMAGE_NAME%'; $name=$name.ToLower(); $name=$name -replace '[^a-z0-9]+','-'; $name=$name.Trim('-'); Write-Host $name" > temp_name.txt
set /p IMAGE_NAME=<temp_name.txt
del temp_name.txt

echo Select registry type:
echo 1. Azure Container Registry (ACR)
echo 2. Docker Hub
set /p REGISTRY_CHOICE="Enter choice (1 or 2): "

if "!REGISTRY_CHOICE!"=="1" (
    REM Azure ACR
    echo.
    echo --- Azure Container Registry (ACR) ---
    set /p ACR_NAME="Enter ACR name (e.g., myregistry): "
    set /p IMAGE_TAG="Enter image tag (default: latest): "
    if "!IMAGE_TAG!"=="" set IMAGE_TAG=latest
    
    REM Sanitize tag
    powershell -Command "$tag='!IMAGE_TAG!'; $tag=$tag.ToLower(); $tag=$tag -replace '[^a-z0-9.-]+','-'; $tag=$tag.Trim('-'); if ($tag -eq '') {$tag='latest'}; Write-Host $tag" > temp_tag.txt
    set /p IMAGE_TAG=<temp_tag.txt
    del temp_tag.txt
    
    set FULL_IMAGE_NAME=!ACR_NAME!.azurecr.io/!IMAGE_NAME!:!IMAGE_TAG!
    
    echo.
    echo Logging into Azure ACR...
    az acr login --name !ACR_NAME!
    
    if !ERRORLEVEL! neq 0 (
        echo ERROR: ACR login failed. Please check your Azure credentials.
        exit /b 1
    )
    
) else if "!REGISTRY_CHOICE!"=="2" (
    REM Docker Hub
    echo.
    echo --- Docker Hub ---
    set /p DOCKER_USERNAME="Enter Docker Hub username: "
    set /p DOCKER_PASSWORD="Enter Docker Hub password/token: "
    set /p IMAGE_TAG="Enter image tag (default: latest): "
    if "!IMAGE_TAG!"=="" set IMAGE_TAG=latest
    
    REM Sanitize tag
    powershell -Command "$tag='!IMAGE_TAG!'; $tag=$tag.ToLower(); $tag=$tag -replace '[^a-z0-9.-]+','-'; $tag=$tag.Trim('-'); if ($tag -eq '') {$tag='latest'}; Write-Host $tag" > temp_tag.txt
    set /p IMAGE_TAG=<temp_tag.txt
    del temp_tag.txt
    
    set FULL_IMAGE_NAME=!DOCKER_USERNAME!/!IMAGE_NAME!:!IMAGE_TAG!
    
    echo.
    echo Logging into Docker Hub...
    echo !DOCKER_PASSWORD! | docker login --username !DOCKER_USERNAME! --password-stdin
    
    if !ERRORLEVEL! neq 0 (
        echo ERROR: Docker Hub login failed. Please check your credentials.
        exit /b 1
    )
    
) else (
    echo ERROR: Invalid choice. Please select 1 or 2.
    exit /b 1
)

echo.
echo ==========================================
echo Building Docker image...
echo Image: !FULL_IMAGE_NAME!
echo ==========================================

docker build -t "!FULL_IMAGE_NAME!" .

if !ERRORLEVEL! neq 0 (
    echo ERROR: Docker build failed.
    exit /b 1
)

echo.
echo ==========================================
echo Pushing Docker image...
echo ==========================================

docker push "!FULL_IMAGE_NAME!"

if !ERRORLEVEL! neq 0 (
    echo ERROR: Docker push failed.
    exit /b 1
)

echo.
echo ==========================================
echo SUCCESS!
echo ==========================================
echo Image pushed: !FULL_IMAGE_NAME!
echo.
echo Next steps:
echo 1. Update kubernetes/deployment.yaml with image: !FULL_IMAGE_NAME!
echo 2. Run deploy-image.bat to deploy to Azure AKS
echo ==========================================

endlocal
