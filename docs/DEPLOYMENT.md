# Deployment Guide for mini-java-app

## Table of Contents
1. [Prerequisites](#prerequisites)
2. [Project Overview](#project-overview)
3. [Local Development Setup](#local-development-setup)
4. [Docker Deployment](#docker-deployment)
5. [Azure AKS Deployment](#azure-aks-deployment)
6. [Configuration Management](#configuration-management)
7. [Troubleshooting](#troubleshooting)
8. [Security Considerations](#security-considerations)
9. [Technology-Specific Notes](#technology-specific-notes)

---

## Prerequisites

### Required Tools
- **Java Development Kit (JDK) 11** or higher
- **Maven 3.6+** for building the application
- **Docker 20.10+** for containerization
- **Azure CLI 2.40+** for Azure operations
- **kubectl 1.24+** for Kubernetes management
- **Git** for version control

### Azure Requirements
- Active Azure subscription
- Azure Container Registry (ACR) or Docker Hub account
- Azure Kubernetes Service (AKS) cluster
- Appropriate Azure RBAC permissions:
  - Contributor role on Resource Group
  - AcrPush role on Azure Container Registry
  - Azure Kubernetes Service Cluster User Role

### External Services
This application requires the following external services:
- **MySQL Database** (version 8.0+)
- **Redis Cache** (version 6.0+)
- **Azure Blob Storage** (for configuration and file storage)
- **RabbitMQ** (optional, for messaging)
- **External APIs** (as configured)

---

## Project Overview

### Technology Stack
- **Language**: Java 11
- **Framework**: Spring Boot 2.7.0
- **Build Tool**: Maven
- **Package Type**: JAR
- **Application Port**: 8080
- **Context Path**: /mini-app

### Application Architecture
```
mini-java-app/
├── src/
│   ├── main/
│   │   ├── java/com/test/
│   │   │   ├── MiniApp.java          # Main application class
│   │   │   └── DatabaseService.java  # Database service
│   │   └── resources/
│   │       └── application.properties # Configuration
├── pom.xml                            # Maven configuration
├── Dockerfile                         # Multi-stage Docker build
├── docker-compose.yml                 # Local Docker setup
├── kubernetes/                        # Kubernetes manifests
│   ├── namespace.yaml
│   ├── deployment.yaml
│   ├── service.yaml
│   └── ingress.yaml
└── scripts/                           # Deployment scripts
    ├── build-push.sh
    ├── build-push.bat
    ├── deploy-image.sh
    └── deploy-image.bat
```

### Key Features
- Containerized Java application with Azure Blob Storage integration
- Externalized configuration via environment variables
- MySQL database connectivity
- Redis caching support
- External API integrations
- Azure Monitor compatible logging (stdout/stderr)
- Kubernetes-ready with health probes

---

## Local Development Setup

### 1. Clone the Repository
```bash
git clone <repository-url>
cd mini-java-app-component
```

### 2. Build the Application Locally
```bash
# Using Maven
mvn clean package -DskipTests

# The JAR file will be created in target/mini-java-app-1.0.0.jar
```

### 3. Run Locally (Without Docker)
```bash
# Set required environment variables
export DB_HOST=localhost
export DB_PORT=3306
export DB_NAME=mini_app_db
export DB_USERNAME=root
export DB_PASSWORD=password123
export REDIS_HOST=localhost
export REDIS_PORT=6379

# Run the application
java -jar target/mini-java-app-1.0.0.jar
```

### 4. Run with Docker Compose
```bash
# Build and start the application
docker-compose up --build

# Access the application
curl http://localhost:8080/mini-app

# Stop the application
docker-compose down
```

---

## Docker Deployment

### Build Docker Image

#### Linux/macOS
```bash
cd mini-java-app-component
chmod +x scripts/build-push.sh
./scripts/build-push.sh
```

#### Windows
```cmd
cd mini-java-app-component
scripts\build-push.bat
```

### Script Workflow
1. **Select Registry Type**: Choose between Azure ACR or Docker Hub
2. **Provide Credentials**: Enter registry credentials
3. **Specify Image Tag**: Enter a tag (default: latest)
4. **Build Image**: Multi-stage Docker build
5. **Push Image**: Push to selected registry

### Manual Docker Build
```bash
# Build the image
docker build -t mini-java-app:latest .

# Tag for registry
docker tag mini-java-app:latest myregistry.azurecr.io/mini-java-app:v1.0.0

# Push to registry
docker push myregistry.azurecr.io/mini-java-app:v1.0.0
```

---

## Azure AKS Deployment

### Prerequisites
1. **Create AKS Cluster** (if not exists)
```bash
# Create resource group
az group create --name myResourceGroup --location eastus

# Create AKS cluster
az aks create \
  --resource-group myResourceGroup \
  --name myAKSCluster \
  --node-count 2 \
  --enable-addons monitoring \
  --generate-ssh-keys
```

2. **Create Azure Container Registry** (if using ACR)
```bash
# Create ACR
az acr create \
  --resource-group myResourceGroup \
  --name myregistry \
  --sku Standard

# Attach ACR to AKS
az aks update \
  --resource-group myResourceGroup \
  --name myAKSCluster \
  --attach-acr myregistry
```

### Deploy to AKS

#### Linux/macOS
```bash
chmod +x scripts/deploy-image.sh
./scripts/deploy-image.sh
```

#### Windows
```cmd
scripts\deploy-image.bat
```

### Deployment Script Workflow
1. **Azure Configuration**: Enter Resource Group and AKS Cluster name
2. **Image URI**: Provide full Docker image URI
3. **Environment Variables**: Configure all required environment variables:
   - Database credentials (DB_HOST, DB_PORT, DB_NAME, DB_USERNAME, DB_PASSWORD)
   - Redis configuration (REDIS_HOST, REDIS_PORT, REDIS_PASSWORD)
   - External API settings (EXTERNAL_API_URL, EXTERNAL_API_KEY)
   - Payment service credentials
   - Azure Blob Storage connection string
   - Security keys (JWT_SECRET, ADMIN credentials, ENCRYPTION_KEY)
   - Monitoring endpoints
   - RabbitMQ configuration
4. **kubectl Configuration**: Automatically configures kubectl for AKS
5. **Manifest Application**: Applies Kubernetes manifests in order
6. **Rollout Verification**: Waits for deployment to complete

### Manual Kubernetes Deployment
```bash
# Get AKS credentials
az aks get-credentials --resource-group myResourceGroup --name myAKSCluster

# Update deployment.yaml with your image URI
sed -i 's|{{IMAGE_URI}}|myregistry.azurecr.io/mini-java-app:v1.0.0|g' kubernetes/deployment.yaml

# Update environment variables in deployment.yaml
# Edit kubernetes/deployment.yaml and replace {{PLACEHOLDER}} values

# Apply manifests
kubectl apply -f kubernetes/namespace.yaml
kubectl apply -f kubernetes/deployment.yaml
kubectl apply -f kubernetes/service.yaml
kubectl apply -f kubernetes/ingress.yaml

# Verify deployment
kubectl get pods -n mini-java-app
kubectl get svc -n mini-java-app
kubectl get ingress -n mini-java-app
```

### Verify Deployment
```bash
# Check pod status
kubectl get pods -n mini-java-app

# View logs
kubectl logs -f deployment/mini-java-app -n mini-java-app

# Describe deployment
kubectl describe deployment mini-java-app -n mini-java-app

# Check service endpoints
kubectl get svc mini-java-app-service -n mini-java-app

# Check ingress
kubectl get ingress mini-java-app-ingress -n mini-java-app
```

---

## Configuration Management

### Environment Variables

#### Required Variables
| Variable | Description | Example |
|----------|-------------|---------|
| `DB_HOST` | Database hostname | `mysql.database.azure.com` |
| `DB_PORT` | Database port | `3306` |
| `DB_NAME` | Database name | `mini_app_db` |
| `DB_USERNAME` | Database username | `dbadmin` |
| `DB_PASSWORD` | Database password | `SecurePassword123!` |
| `REDIS_HOST` | Redis hostname | `redis.cache.azure.com` |
| `REDIS_PORT` | Redis port | `6379` |

#### Optional Variables
| Variable | Description | Default |
|----------|-------------|---------|
| `SERVER_PORT` | Application port | `8080` |
| `SERVER_CONTEXT_PATH` | Context path | `/mini-app` |
| `LOG_LEVEL` | Logging level | `INFO` |
| `ENVIRONMENT` | Environment name | `production` |
| `AZURE_STORAGE_CONNECTION_STRING` | Azure Blob Storage | - |
| `EXTERNAL_API_URL` | External API endpoint | - |
| `PAYMENT_SERVICE_URL` | Payment service URL | - |
| `JWT_SECRET` | JWT secret key | - |
| `RABBITMQ_HOST` | RabbitMQ hostname | `localhost` |

### Kubernetes Secrets (Recommended)
For sensitive data, use Kubernetes Secrets instead of plain environment variables:

```bash
# Create secret for database credentials
kubectl create secret generic db-credentials \
  --from-literal=username=dbadmin \
  --from-literal=password=SecurePassword123! \
  -n mini-java-app

# Create secret for Azure Storage
kubectl create secret generic azure-storage \
  --from-literal=connection-string="DefaultEndpointsProtocol=https;..." \
  -n mini-java-app

# Update deployment.yaml to use secrets
# Replace env values with secretKeyRef
```

### Azure Key Vault Integration (Best Practice)
```bash
# Install Azure Key Vault Provider for Secrets Store CSI Driver
helm repo add csi-secrets-store-provider-azure https://azure.github.io/secrets-store-csi-driver-provider-azure/charts
helm install csi csi-secrets-store-provider-azure/csi-secrets-store-provider-azure

# Create SecretProviderClass
# Reference secrets from Azure Key Vault in your deployment
```

---

## Troubleshooting

### Common Issues

#### 1. Pod CrashLoopBackOff
**Symptoms**: Pods continuously restart
```bash
# Check pod logs
kubectl logs <pod-name> -n mini-java-app

# Common causes:
# - Missing environment variables
# - Database connection failure
# - Invalid configuration
```

**Solutions**:
- Verify all required environment variables are set
- Check database connectivity from within the pod
- Review application logs for specific errors

#### 2. Image Pull Errors
**Symptoms**: `ErrImagePull` or `ImagePullBackOff`
```bash
# Check image pull status
kubectl describe pod <pod-name> -n mini-java-app
```

**Solutions**:
- Verify image URI is correct
- Ensure AKS has access to ACR (attach ACR to AKS)
- Check image exists in registry: `az acr repository show-tags --name myregistry --repository mini-java-app`

#### 3. Database Connection Failures
**Symptoms**: Application logs show connection errors
```bash
# Test database connectivity from pod
kubectl exec -it <pod-name> -n mini-java-app -- /bin/sh
# Inside pod:
# telnet $DB_HOST $DB_PORT
```

**Solutions**:
- Verify database firewall rules allow AKS IP ranges
- Check database credentials are correct
- Ensure database is accessible from AKS cluster

#### 4. Service Not Accessible
**Symptoms**: Cannot access application via service or ingress
```bash
# Check service endpoints
kubectl get endpoints mini-java-app-service -n mini-java-app

# Check ingress status
kubectl describe ingress mini-java-app-ingress -n mini-java-app
```

**Solutions**:
- Verify pods are running and ready
- Check service selector matches pod labels
- Ensure ingress controller is installed and configured
- Verify DNS records for ingress hostname

#### 5. High Memory Usage / OOMKilled
**Symptoms**: Pods killed due to out-of-memory
```bash
# Check resource usage
kubectl top pods -n mini-java-app
```

**Solutions**:
- Increase memory limits in deployment.yaml
- Adjust JVM heap size: `-Xmx512m -Xms256m`
- Review application for memory leaks

### Debugging Commands
```bash
# Get pod details
kubectl describe pod <pod-name> -n mini-java-app

# View real-time logs
kubectl logs -f <pod-name> -n mini-java-app

# Execute commands in pod
kubectl exec -it <pod-name> -n mini-java-app -- /bin/bash

# Check events
kubectl get events -n mini-java-app --sort-by='.lastTimestamp'

# Port forward for local testing
kubectl port-forward svc/mini-java-app-service 8080:80 -n mini-java-app
```

---

## Security Considerations

### 1. Container Security
- **Non-root User**: Application runs as non-root user `appuser`
- **Read-only Filesystem**: Consider adding `readOnlyRootFilesystem: true`
- **Security Context**: Review and apply appropriate security contexts

### 2. Secrets Management
- **Never commit secrets** to version control
- Use **Kubernetes Secrets** for sensitive data
- Integrate with **Azure Key Vault** for production
- Rotate secrets regularly

### 3. Network Security
- **Network Policies**: Implement Kubernetes Network Policies
- **Private Endpoints**: Use Azure Private Link for database/storage
- **TLS/SSL**: Enable HTTPS on ingress with valid certificates
- **Firewall Rules**: Restrict database access to AKS IP ranges

### 4. Image Security
- **Scan Images**: Use Azure Defender for container registries
- **Minimal Base Images**: Use distroless or alpine images
- **Regular Updates**: Keep base images and dependencies updated
- **Image Signing**: Sign images with Docker Content Trust

### 5. RBAC and Access Control
- **Least Privilege**: Grant minimum required permissions
- **Service Accounts**: Use dedicated service accounts for pods
- **Azure AD Integration**: Enable Azure AD authentication for AKS
- **Audit Logging**: Enable Azure Monitor for audit trails

---

## Technology-Specific Notes

### Java 11 Considerations
- **JVM Memory**: Container-aware JVM settings are configured
- **Garbage Collection**: Using default G1GC, suitable for most workloads
- **Startup Time**: Java applications have longer startup times (60s initial delay)
- **Heap Size**: Configured for 512Mi-1Gi memory limits

### Spring Boot Specifics
- **Actuator Endpoints**: Health checks use TCP probes (Spring Boot Actuator not fully configured)
- **Profiles**: Set `SPRING_PROFILES_ACTIVE=production` for production
- **Graceful Shutdown**: Spring Boot handles SIGTERM gracefully
- **External Configuration**: All configuration externalized via environment variables

### Maven Build Optimization
- **Dependency Caching**: Multi-stage build caches Maven dependencies
- **Build Time**: Initial build ~3-5 minutes, cached builds ~1-2 minutes
- **Offline Mode**: Not used to ensure latest dependency resolution

### Azure Integration
- **Blob Storage**: Application integrates with Azure Blob Storage for configuration
- **Managed Identity**: Consider using Azure Managed Identity for authentication
- **Application Insights**: Integrate Azure Application Insights for monitoring
- **Log Analytics**: Logs automatically captured by Azure Monitor Container Insights

### Performance Tuning
```yaml
# Recommended resource limits for production
resources:
  requests:
    cpu: "500m"      # 0.5 CPU cores
    memory: "768Mi"  # 768 MB
  limits:
    cpu: "1000m"     # 1 CPU core
    memory: "1.5Gi"  # 1.5 GB
```

### Scaling Recommendations
```bash
# Horizontal Pod Autoscaler (HPA)
kubectl autoscale deployment mini-java-app \
  --cpu-percent=70 \
  --min=2 \
  --max=10 \
  -n mini-java-app

# Cluster Autoscaler
# Enable in AKS cluster settings for automatic node scaling
```

---

## Monitoring and Observability

### Azure Monitor Integration
```bash
# Enable Container Insights
az aks enable-addons \
  --resource-group myResourceGroup \
  --name myAKSCluster \
  --addons monitoring
```

### Useful Queries (Log Analytics)
```kusto
// View application logs
ContainerLog
| where ContainerName == "mini-java-app"
| project TimeGenerated, LogEntry
| order by TimeGenerated desc

// Monitor pod restarts
KubePodInventory
| where Namespace == "mini-java-app"
| summarize RestartCount=sum(ContainerRestartCount) by Name
```

### Prometheus Metrics (Optional)
```bash
# Install Prometheus
helm repo add prometheus-community https://prometheus-community.github.io/helm-charts
helm install prometheus prometheus-community/kube-prometheus-stack
```

---

## Rollback Procedures

### Rollback Deployment
```bash
# View rollout history
kubectl rollout history deployment/mini-java-app -n mini-java-app

# Rollback to previous version
kubectl rollout undo deployment/mini-java-app -n mini-java-app

# Rollback to specific revision
kubectl rollout undo deployment/mini-java-app --to-revision=2 -n mini-java-app
```

### Blue-Green Deployment
```bash
# Deploy new version with different label
kubectl apply -f kubernetes/deployment-v2.yaml

# Switch service to new version
kubectl patch service mini-java-app-service -n mini-java-app \
  -p '{"spec":{"selector":{"version":"v2"}}}'

# Rollback if needed
kubectl patch service mini-java-app-service -n mini-java-app \
  -p '{"spec":{"selector":{"version":"v1"}}}'
```

---

## Additional Resources

### Documentation
- [Azure Kubernetes Service Documentation](https://docs.microsoft.com/en-us/azure/aks/)
- [Kubernetes Documentation](https://kubernetes.io/docs/)
- [Spring Boot Documentation](https://spring.io/projects/spring-boot)
- [Docker Documentation](https://docs.docker.com/)

### Support
- **Azure Support**: [Azure Support Portal](https://portal.azure.com/#blade/Microsoft_Azure_Support/HelpAndSupportBlade)
- **Kubernetes Community**: [Kubernetes Slack](https://kubernetes.slack.com/)
- **Spring Community**: [Spring Community Forums](https://spring.io/community)

---

## Conclusion

This deployment guide provides comprehensive instructions for deploying the mini-java-app to Azure AKS. Follow the steps carefully, ensure all prerequisites are met, and refer to the troubleshooting section for common issues.

For production deployments, always:
- Use Kubernetes Secrets or Azure Key Vault for sensitive data
- Enable monitoring and logging
- Implement proper backup and disaster recovery procedures
- Follow security best practices
- Test thoroughly in staging environment before production

**Happy Deploying! 🚀**
