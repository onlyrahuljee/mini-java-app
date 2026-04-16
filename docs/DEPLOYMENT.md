# Deployment Guide for mini-java-app

## Table of Contents
1. [Overview](#overview)
2. [Prerequisites](#prerequisites)
3. [Local Development Setup](#local-development-setup)
4. [Building and Pushing Docker Images](#building-and-pushing-docker-images)
5. [AWS EKS Deployment](#aws-eks-deployment)
6. [Configuration Management](#configuration-management)
7. [Monitoring and Health Checks](#monitoring-and-health-checks)
8. [Troubleshooting](#troubleshooting)
9. [Scaling and Management](#scaling-and-management)
10. [Security Considerations](#security-considerations)

---

## Overview

This guide provides comprehensive instructions for deploying the **mini-java-app** Spring Boot application to AWS EKS (Elastic Kubernetes Service). The application is containerized using Docker and deployed using Kubernetes manifests optimized for AWS EKS.

### Technology Stack
- **Framework**: Spring Boot 2.7.0
- **Java Version**: 11
- **Build Tool**: Maven
- **Base Image**: Amazon Corretto 11
- **Container Runtime**: Docker
- **Orchestration**: Kubernetes (AWS EKS)
- **Health Checks**: Spring Boot Actuator

### Application Details
- **Application Port**: 8080
- **Health Endpoint**: `/actuator/health`
- **Context Path**: `/mini-app`
- **Package Type**: JAR

---

## Prerequisites

### Required Tools

#### 1. Docker
- **Version**: 20.10 or higher
- **Installation**: [Docker Installation Guide](https://docs.docker.com/get-docker/)
- **Verification**:
  ```bash
  docker --version
  docker ps
  ```

#### 2. AWS CLI
- **Version**: 2.x or higher
- **Installation**: [AWS CLI Installation Guide](https://docs.aws.amazon.com/cli/latest/userguide/getting-started-install.html)
- **Configuration**:
  ```bash
  aws configure
  # Enter AWS Access Key ID, Secret Access Key, Region, and Output format
  ```
- **Verification**:
  ```bash
  aws --version
  aws sts get-caller-identity
  ```

#### 3. kubectl
- **Version**: 1.24 or higher
- **Installation**: [kubectl Installation Guide](https://kubernetes.io/docs/tasks/tools/)
- **Verification**:
  ```bash
  kubectl version --client
  ```

#### 4. eksctl (Optional but Recommended)
- **Version**: Latest
- **Installation**: [eksctl Installation Guide](https://eksctl.io/introduction/#installation)
- **Verification**:
  ```bash
  eksctl version
  ```

#### 5. Maven (for local builds)
- **Version**: 3.8 or higher
- **Installation**: [Maven Installation Guide](https://maven.apache.org/install.html)
- **Verification**:
  ```bash
  mvn --version
  ```

### AWS Prerequisites

#### IAM Permissions
Your AWS user/role must have the following permissions:
- **ECR**: `ecr:GetAuthorizationToken`, `ecr:CreateRepository`, `ecr:PutImage`, `ecr:BatchCheckLayerAvailability`
- **EKS**: `eks:DescribeCluster`, `eks:ListClusters`, `eks:UpdateKubeconfig`
- **EC2**: `ec2:DescribeInstances`, `ec2:DescribeSecurityGroups`, `ec2:DescribeSubnets`
- **IAM**: `iam:GetRole`, `iam:PassRole`

#### EKS Cluster Requirements
- **Kubernetes Version**: 1.24 or higher
- **Node Group**: At least 2 nodes with minimum 2 vCPU and 4GB RAM each
- **AWS Load Balancer Controller**: Installed for Ingress support
- **VPC**: Properly configured with public and private subnets

---

## Local Development Setup

### 1. Clone the Repository
```bash
cd /path/to/mini-java-app
```

### 2. Build the Application Locally
```bash
mvn clean package -DskipTests
```

### 3. Run with Docker Compose
```bash
# Build and start the application
docker-compose up --build

# Run in detached mode
docker-compose up -d

# View logs
docker-compose logs -f

# Stop the application
docker-compose down
```

### 4. Access the Application
- **Application URL**: http://localhost:8080/mini-app
- **Health Check**: http://localhost:8080/actuator/health
- **Actuator Info**: http://localhost:8080/actuator/info

### 5. Environment Variables for Local Development
Create a `.env` file in the project root:
```env
DATABASE_URL=jdbc:mysql://localhost:3306/mini_app_db
DB_USERNAME=root
DB_PASSWORD=password123
REDIS_HOST=localhost
REDIS_PORT=6379
AWS_REGION=us-east-1
```

---

## Building and Pushing Docker Images

### Option 1: Using build-push.sh (Linux/macOS)

#### Step 1: Make the script executable
```bash
chmod +x scripts/build-push.sh
```

#### Step 2: Run the script
```bash
./scripts/build-push.sh
```

#### Step 3: Follow the prompts
1. Enter image tag (default: `latest`)
2. Select registry type:
   - **1**: AWS ECR
   - **2**: Docker Hub
3. Provide registry-specific details

#### AWS ECR Example
```
Enter image tag (default: latest): v1.0.0
Select Docker Registry:
1. AWS ECR (Elastic Container Registry)
2. Docker Hub
Enter choice (1 or 2): 1

Enter AWS Region (e.g., us-east-1): us-east-1
Enter AWS Account ID: 123456789012
Enter ECR Repository Name (default: mini-java-app): mini-java-app
```

#### Docker Hub Example
```
Enter image tag (default: latest): v1.0.0
Select Docker Registry:
1. AWS ECR (Elastic Container Registry)
2. Docker Hub
Enter choice (1 or 2): 2

Enter Docker Hub Username: myusername
Enter Docker Hub Password/Token: ********
Enter Repository Name (default: mini-java-app): mini-java-app
```

### Option 2: Using build-push.bat (Windows)

#### Step 1: Run the script
```cmd
scripts\build-push.bat
```

#### Step 2: Follow the same prompts as the Linux version

### Manual Docker Build and Push

#### Build the Image
```bash
docker build -t mini-java-app:latest .
```

#### Tag for ECR
```bash
docker tag mini-java-app:latest 123456789012.dkr.ecr.us-east-1.amazonaws.com/mini-java-app:latest
```

#### Login to ECR
```bash
aws ecr get-login-password --region us-east-1 | docker login --username AWS --password-stdin 123456789012.dkr.ecr.us-east-1.amazonaws.com
```

#### Create ECR Repository (if not exists)
```bash
aws ecr create-repository --repository-name mini-java-app --region us-east-1
```

#### Push to ECR
```bash
docker push 123456789012.dkr.ecr.us-east-1.amazonaws.com/mini-java-app:latest
```

---

## AWS EKS Deployment

### Prerequisites for EKS Deployment

#### 1. Create EKS Cluster (if not exists)
```bash
eksctl create cluster \
  --name mini-java-app-cluster \
  --region us-east-1 \
  --nodegroup-name standard-workers \
  --node-type t3.medium \
  --nodes 2 \
  --nodes-min 2 \
  --nodes-max 4 \
  --managed
```

#### 2. Install AWS Load Balancer Controller
```bash
# Create IAM policy
curl -o iam_policy.json https://raw.githubusercontent.com/kubernetes-sigs/aws-load-balancer-controller/v2.4.7/docs/install/iam_policy.json

aws iam create-policy \
  --policy-name AWSLoadBalancerControllerIAMPolicy \
  --policy-document file://iam_policy.json

# Create IAM service account
eksctl create iamserviceaccount \
  --cluster=mini-java-app-cluster \
  --namespace=kube-system \
  --name=aws-load-balancer-controller \
  --attach-policy-arn=arn:aws:iam::123456789012:policy/AWSLoadBalancerControllerIAMPolicy \
  --override-existing-serviceaccounts \
  --approve

# Install the controller using Helm
helm repo add eks https://aws.github.io/eks-charts
helm repo update

helm install aws-load-balancer-controller eks/aws-load-balancer-controller \
  -n kube-system \
  --set clusterName=mini-java-app-cluster \
  --set serviceAccount.create=false \
  --set serviceAccount.name=aws-load-balancer-controller
```

### Deployment Using deploy-image.sh (Linux/macOS)

#### Step 1: Make the script executable
```bash
chmod +x scripts/deploy-image.sh
```

#### Step 2: Run the deployment script
```bash
./scripts/deploy-image.sh
```

#### Step 3: Provide deployment details
```
Enter AWS Region (e.g., us-east-1): us-east-1
Enter EKS Cluster Name: mini-java-app-cluster
Enter Docker Image URI (full path with tag): 123456789012.dkr.ecr.us-east-1.amazonaws.com/mini-java-app:v1.0.0
```

#### Step 4: Configure environment variables
The script will prompt for optional environment variables. Press Enter to skip any variable:
- Database configuration (DATABASE_URL, DB_USERNAME, DB_PASSWORD)
- Redis configuration (REDIS_HOST, REDIS_PORT, REDIS_PASSWORD)
- External API configuration
- Payment service configuration
- AWS S3 buckets
- Security credentials
- Monitoring endpoints
- RabbitMQ configuration

### Deployment Using deploy-image.bat (Windows)

#### Step 1: Run the deployment script
```cmd
scripts\deploy-image.bat
```

#### Step 2: Follow the same prompts as the Linux version

### Manual Kubernetes Deployment

#### Step 1: Configure kubectl
```bash
aws eks update-kubeconfig --region us-east-1 --name mini-java-app-cluster
```

#### Step 2: Verify cluster connectivity
```bash
kubectl cluster-info
kubectl get nodes
```

#### Step 3: Update deployment manifest
Edit `kubernetes/deployment.yaml` and replace `{{IMAGE_URI}}` with your actual image URI:
```yaml
image: 123456789012.dkr.ecr.us-east-1.amazonaws.com/mini-java-app:v1.0.0
```

#### Step 4: Update environment variables
Replace all `{{PLACEHOLDER}}` values in `kubernetes/deployment.yaml` with actual values.

#### Step 5: Apply Kubernetes manifests
```bash
# Create namespace
kubectl apply -f kubernetes/namespace.yaml

# Deploy application
kubectl apply -f kubernetes/deployment.yaml

# Create service
kubectl apply -f kubernetes/service.yaml

# Create ingress
kubectl apply -f kubernetes/ingress.yaml
```

#### Step 6: Wait for deployment
```bash
kubectl rollout status deployment/mini-java-app -n mini-java-app
```

#### Step 7: Verify deployment
```bash
kubectl get pods -n mini-java-app
kubectl get svc -n mini-java-app
kubectl get ingress -n mini-java-app
```

---

## Configuration Management

### Environment Variables

The application uses the following environment variables:

#### Server Configuration
- `SERVER_PORT`: Application port (default: 8080)
- `SERVER_HOST`: Server host (default: 0.0.0.0)
- `SERVER_CONTEXT_PATH`: Application context path (default: /mini-app)

#### Database Configuration
- `DATABASE_URL`: JDBC connection URL
- `DB_USERNAME`: Database username
- `DB_PASSWORD`: Database password
- `DB_DRIVER`: JDBC driver class
- `DB_POOL_MAX_CONNECTIONS`: Maximum connection pool size
- `DB_POOL_TIMEOUT`: Connection timeout in milliseconds

#### Redis Configuration
- `REDIS_HOST`: Redis server host
- `REDIS_PORT`: Redis server port
- `REDIS_PASSWORD`: Redis password
- `REDIS_DATABASE`: Redis database number

#### External Services
- `EXTERNAL_API_URL`: External API base URL
- `EXTERNAL_API_KEY`: API authentication key
- `PAYMENT_SERVICE_URL`: Payment service endpoint
- `PAYMENT_SERVICE_USERNAME`: Payment service username
- `PAYMENT_SERVICE_PASSWORD`: Payment service password

#### AWS S3 Configuration
- `CONFIG_S3_BUCKET`: S3 bucket for configuration files
- `LOG_S3_BUCKET`: S3 bucket for logs
- `UPLOAD_S3_BUCKET`: S3 bucket for uploads
- `AWS_REGION`: AWS region

#### Security
- `JWT_SECRET`: JWT signing secret
- `ADMIN_USERNAME`: Admin username
- `ADMIN_PASSWORD`: Admin password
- `ENCRYPTION_KEY`: Encryption key for sensitive data

#### Monitoring
- `MONITORING_ENDPOINT`: Monitoring service endpoint
- `MONITORING_USERNAME`: Monitoring service username
- `MONITORING_PASSWORD`: Monitoring service password

#### Messaging
- `RABBITMQ_HOST`: RabbitMQ server host
- `RABBITMQ_PORT`: RabbitMQ server port
- `RABBITMQ_USERNAME`: RabbitMQ username
- `RABBITMQ_PASSWORD`: RabbitMQ password

### Using Kubernetes Secrets

For sensitive data, use Kubernetes Secrets instead of plain environment variables:

#### Create a secret
```bash
kubectl create secret generic mini-java-app-secrets \
  --from-literal=db-password=mypassword \
  --from-literal=jwt-secret=mysecret \
  -n mini-java-app
```

#### Reference in deployment
```yaml
env:
- name: DB_PASSWORD
  valueFrom:
    secretKeyRef:
      name: mini-java-app-secrets
      key: db-password
```

### Using ConfigMaps

For non-sensitive configuration:

#### Create a ConfigMap
```bash
kubectl create configmap mini-java-app-config \
  --from-literal=database-url=jdbc:mysql://mysql-host:3306/mini_app_db \
  --from-literal=redis-host=redis-host \
  -n mini-java-app
```

#### Reference in deployment
```yaml
env:
- name: DATABASE_URL
  valueFrom:
    configMapKeyRef:
      name: mini-java-app-config
      key: database-url
```

---

## Monitoring and Health Checks

### Spring Boot Actuator Endpoints

The application exposes the following actuator endpoints:

- **Health Check**: `/actuator/health`
  - Returns application health status
  - Used by Kubernetes liveness and readiness probes

- **Info**: `/actuator/info`
  - Returns application information

### Kubernetes Health Probes

#### Liveness Probe
Checks if the application is running:
```yaml
livenessProbe:
  httpGet:
    path: /actuator/health
    port: 8080
  initialDelaySeconds: 60
  periodSeconds: 10
  timeoutSeconds: 5
  failureThreshold: 3
```

#### Readiness Probe
Checks if the application is ready to serve traffic:
```yaml
readinessProbe:
  httpGet:
    path: /actuator/health
    port: 8080
  initialDelaySeconds: 30
  periodSeconds: 10
  timeoutSeconds: 5
  failureThreshold: 3
```

### Viewing Logs

#### View pod logs
```bash
kubectl logs -f deployment/mini-java-app -n mini-java-app
```

#### View logs for a specific pod
```bash
kubectl logs -f <pod-name> -n mini-java-app
```

#### View previous container logs
```bash
kubectl logs <pod-name> -n mini-java-app --previous
```

### Monitoring with CloudWatch

#### Enable Container Insights
```bash
aws eks update-cluster-config \
  --region us-east-1 \
  --name mini-java-app-cluster \
  --logging '{"clusterLogging":[{"types":["api","audit","authenticator","controllerManager","scheduler"],"enabled":true}]}'
```

#### Install CloudWatch agent
```bash
kubectl apply -f https://raw.githubusercontent.com/aws-samples/amazon-cloudwatch-container-insights/latest/k8s-deployment-manifest-templates/deployment-mode/daemonset/container-insights-monitoring/quickstart/cwagent-fluentd-quickstart.yaml
```

---

## Troubleshooting

### Common Issues and Solutions

#### 1. Pods Not Starting

**Symptom**: Pods stuck in `Pending` or `CrashLoopBackOff` state

**Diagnosis**:
```bash
kubectl describe pod <pod-name> -n mini-java-app
kubectl logs <pod-name> -n mini-java-app
```

**Common Causes**:
- Insufficient cluster resources
- Image pull errors
- Configuration errors
- Health check failures

**Solutions**:
- Check node capacity: `kubectl top nodes`
- Verify image URI is correct
- Check environment variables
- Increase `initialDelaySeconds` for health probes

#### 2. Image Pull Errors

**Symptom**: `ErrImagePull` or `ImagePullBackOff`

**Diagnosis**:
```bash
kubectl describe pod <pod-name> -n mini-java-app
```

**Solutions**:
- Verify image exists in ECR: `aws ecr describe-images --repository-name mini-java-app --region us-east-1`
- Check ECR permissions
- Ensure nodes have IAM role with ECR access
- Verify image URI format

#### 3. Service Not Accessible

**Symptom**: Cannot access application through ingress

**Diagnosis**:
```bash
kubectl get ingress -n mini-java-app
kubectl describe ingress mini-java-app-ingress -n mini-java-app
```

**Solutions**:
- Verify AWS Load Balancer Controller is installed
- Check ingress annotations
- Verify security groups allow traffic
- Check ALB target group health

#### 4. Database Connection Errors

**Symptom**: Application logs show database connection failures

**Solutions**:
- Verify `DATABASE_URL` is correct
- Check database credentials
- Ensure database is accessible from EKS cluster
- Verify security groups allow traffic on database port

#### 5. High Memory Usage

**Symptom**: Pods being OOMKilled

**Diagnosis**:
```bash
kubectl top pods -n mini-java-app
```

**Solutions**:
- Increase memory limits in deployment.yaml
- Adjust JVM heap size: `-Xmx512m -Xms256m`
- Review application for memory leaks

### Debugging Commands

#### Get pod details
```bash
kubectl get pods -n mini-java-app -o wide
```

#### Describe pod
```bash
kubectl describe pod <pod-name> -n mini-java-app
```

#### Execute commands in pod
```bash
kubectl exec -it <pod-name> -n mini-java-app -- /bin/sh
```

#### Check events
```bash
kubectl get events -n mini-java-app --sort-by='.lastTimestamp'
```

#### Check resource usage
```bash
kubectl top pods -n mini-java-app
kubectl top nodes
```

---

## Scaling and Management

### Horizontal Pod Autoscaling

#### Create HPA
```bash
kubectl autoscale deployment mini-java-app \
  --cpu-percent=70 \
  --min=2 \
  --max=10 \
  -n mini-java-app
```

#### View HPA status
```bash
kubectl get hpa -n mini-java-app
```

### Manual Scaling

#### Scale up
```bash
kubectl scale deployment mini-java-app --replicas=5 -n mini-java-app
```

#### Scale down
```bash
kubectl scale deployment mini-java-app --replicas=2 -n mini-java-app
```

### Rolling Updates

#### Update image
```bash
kubectl set image deployment/mini-java-app \
  mini-java-app=123456789012.dkr.ecr.us-east-1.amazonaws.com/mini-java-app:v2.0.0 \
  -n mini-java-app
```

#### Check rollout status
```bash
kubectl rollout status deployment/mini-java-app -n mini-java-app
```

#### View rollout history
```bash
kubectl rollout history deployment/mini-java-app -n mini-java-app
```

### Rollback

#### Rollback to previous version
```bash
kubectl rollout undo deployment/mini-java-app -n mini-java-app
```

#### Rollback to specific revision
```bash
kubectl rollout undo deployment/mini-java-app --to-revision=2 -n mini-java-app
```

### Cluster Management

#### Update cluster
```bash
eksctl upgrade cluster --name mini-java-app-cluster --region us-east-1
```

#### Scale node group
```bash
eksctl scale nodegroup --cluster=mini-java-app-cluster --name=standard-workers --nodes=4 --region us-east-1
```

---

## Security Considerations

### 1. Container Security

- **Non-root User**: Application runs as non-root user `appuser`
- **Read-only Root Filesystem**: Consider adding `readOnlyRootFilesystem: true`
- **Security Context**: Drop unnecessary capabilities

### 2. Network Security

- **Network Policies**: Implement Kubernetes Network Policies to restrict pod-to-pod communication
- **Security Groups**: Configure AWS security groups to allow only necessary traffic
- **Private Subnets**: Deploy worker nodes in private subnets

### 3. Secrets Management

- **AWS Secrets Manager**: Use AWS Secrets Manager for sensitive data
- **Kubernetes Secrets**: Encrypt secrets at rest
- **IAM Roles**: Use IAM roles for service accounts (IRSA)

### 4. Image Security

- **Image Scanning**: Enable ECR image scanning
- **Vulnerability Management**: Regularly update base images
- **Image Signing**: Consider using Docker Content Trust

### 5. Access Control

- **RBAC**: Implement Kubernetes RBAC policies
- **IAM Policies**: Follow principle of least privilege
- **Pod Security Standards**: Enforce pod security standards

### 6. Monitoring and Auditing

- **CloudTrail**: Enable AWS CloudTrail for API auditing
- **EKS Audit Logs**: Enable Kubernetes audit logs
- **CloudWatch Logs**: Centralize application logs

---

## Additional Resources

### Documentation
- [Spring Boot Documentation](https://docs.spring.io/spring-boot/docs/current/reference/html/)
- [AWS EKS Documentation](https://docs.aws.amazon.com/eks/)
- [Kubernetes Documentation](https://kubernetes.io/docs/)
- [Docker Documentation](https://docs.docker.com/)

### Tools
- [kubectl Cheat Sheet](https://kubernetes.io/docs/reference/kubectl/cheatsheet/)
- [eksctl Documentation](https://eksctl.io/)
- [AWS CLI Reference](https://docs.aws.amazon.com/cli/latest/reference/)

### Support
For issues or questions, please contact the development team or refer to the project repository.

---

## Conclusion

This deployment guide provides comprehensive instructions for deploying the mini-java-app Spring Boot application to AWS EKS. Follow the steps carefully and refer to the troubleshooting section for common issues. For production deployments, ensure all security considerations are addressed and monitoring is properly configured.
