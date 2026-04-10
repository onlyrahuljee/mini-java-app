# Mini Java App - AWS ECS Fargate Deployment Guide

## Table of Contents
1. [Prerequisites](#prerequisites)
2. [Local Development Setup](#local-development-setup)
3. [Build and Push Docker Image](#build-and-push-docker-image)
4. [AWS ECS Fargate Prerequisites](#aws-ecs-fargate-prerequisites)
5. [ECS Fargate Setup](#ecs-fargate-setup)
6. [Deployment](#deployment)
7. [Configuration Management](#configuration-management)
8. [Troubleshooting](#troubleshooting)
9. [Scaling and Management](#scaling-and-management)
10. [Security Considerations](#security-considerations)

---

## Prerequisites

### Required Software
- **Docker**: Version 20.10 or later
  - Install: https://docs.docker.com/get-docker/
- **AWS CLI**: Version 2.x
  - Install: https://docs.aws.amazon.com/cli/latest/userguide/getting-started-install.html
- **Java**: JDK 11 (for local development)
- **Maven**: 3.6+ (for local development)

### AWS Account Requirements
- Active AWS account with appropriate permissions
- IAM user with permissions for:
  - ECS (create/update clusters, services, task definitions)
  - ECR (create repositories, push images)
  - VPC (create/manage networking)
  - CloudWatch Logs (create log groups)
  - IAM (create/manage roles)
  - Application Load Balancer (optional)

---

## Local Development Setup

### 1. Clone or Navigate to Project
```bash
cd /path/to/mini-java-app
```

### 2. Build Locally with Maven
```bash
mvn clean package
```

### 3. Run with Docker Compose
```bash
# Start the application
docker-compose up -d

# View logs
docker-compose logs -f

# Stop the application
docker-compose down
```

### 4. Test the Application
```bash
# Check if application is running
curl http://localhost:8080/health

# View logs
docker-compose logs mini-java-app
```

---

## Build and Push Docker Image

### Option 1: AWS ECR (Recommended for ECS)

#### Linux/macOS
```bash
cd scripts
chmod +x build-push.sh
./build-push.sh
```

#### Windows
```cmd
cd scripts
build-push.bat
```

**Follow the prompts:**
1. Select registry type: `1` (AWS ECR)
2. Enter AWS Region: e.g., `us-east-1`
3. Enter AWS Account ID: e.g., `123456789012`
4. Enter ECR Repository Name: e.g., `mini-java-app`
5. Enter image tag: e.g., `latest` or `v1.0.0`

### Option 2: Docker Hub

```bash
./build-push.sh
```

**Follow the prompts:**
1. Select registry type: `2` (Docker Hub)
2. Enter Docker Hub username
3. Enter Docker Hub password/token
4. Enter image tag: e.g., `latest`

---

## AWS ECS Fargate Prerequisites

### 1. Configure AWS CLI
```bash
aws configure
```

Provide:
- AWS Access Key ID
- AWS Secret Access Key
- Default region (e.g., us-east-1)
- Default output format (json)

### 2. Create VPC and Networking (if not exists)

```bash
# Create VPC
VPC_ID=$(aws ec2 create-vpc \
  --cidr-block 10.0.0.0/16 \
  --query 'Vpc.VpcId' \
  --output text)

# Create Subnets (at least 2 in different AZs)
SUBNET_1=$(aws ec2 create-subnet \
  --vpc-id $VPC_ID \
  --cidr-block 10.0.1.0/24 \
  --availability-zone us-east-1a \
  --query 'Subnet.SubnetId' \
  --output text)

SUBNET_2=$(aws ec2 create-subnet \
  --vpc-id $VPC_ID \
  --cidr-block 10.0.2.0/24 \
  --availability-zone us-east-1b \
  --query 'Subnet.SubnetId' \
  --output text)

# Create Internet Gateway
IGW_ID=$(aws ec2 create-internet-gateway \
  --query 'InternetGateway.InternetGatewayId' \
  --output text)

aws ec2 attach-internet-gateway \
  --vpc-id $VPC_ID \
  --internet-gateway-id $IGW_ID

# Create Route Table
RTB_ID=$(aws ec2 create-route-table \
  --vpc-id $VPC_ID \
  --query 'RouteTable.RouteTableId' \
  --output text)

aws ec2 create-route \
  --route-table-id $RTB_ID \
  --destination-cidr-block 0.0.0.0/0 \
  --gateway-id $IGW_ID

aws ec2 associate-route-table \
  --subnet-id $SUBNET_1 \
  --route-table-id $RTB_ID

aws ec2 associate-route-table \
  --subnet-id $SUBNET_2 \
  --route-table-id $RTB_ID
```

### 3. Create Security Group

```bash
SG_ID=$(aws ec2 create-security-group \
  --group-name mini-java-app-sg \
  --description "Security group for Mini Java App" \
  --vpc-id $VPC_ID \
  --query 'GroupId' \
  --output text)

# Allow inbound traffic on port 8080
aws ec2 authorize-security-group-ingress \
  --group-id $SG_ID \
  --protocol tcp \
  --port 8080 \
  --cidr 0.0.0.0/0

# Allow inbound traffic on port 80 (if using ALB)
aws ec2 authorize-security-group-ingress \
  --group-id $SG_ID \
  --protocol tcp \
  --port 80 \
  --cidr 0.0.0.0/0
```

### 4. Create IAM Roles

#### ECS Task Execution Role
```bash
# Create trust policy
cat > ecs-task-execution-trust-policy.json << EOF
{
  "Version": "2012-10-17",
  "Statement": [
    {
      "Effect": "Allow",
      "Principal": {
        "Service": "ecs-tasks.amazonaws.com"
      },
      "Action": "sts:AssumeRole"
    }
  ]
}
EOF

# Create role
aws iam create-role \
  --role-name ecsTaskExecutionRole \
  --assume-role-policy-document file://ecs-task-execution-trust-policy.json

# Attach AWS managed policy
aws iam attach-role-policy \
  --role-name ecsTaskExecutionRole \
  --policy-arn arn:aws:iam::aws:policy/service-role/AmazonECSTaskExecutionRolePolicy
```

#### ECS Task Role (optional, for task permissions)
```bash
# Create task role
aws iam create-role \
  --role-name ecsTaskRole \
  --assume-role-policy-document file://ecs-task-execution-trust-policy.json

# Attach policies as needed (e.g., S3, DynamoDB, etc.)
```

---

## ECS Fargate Setup

### Understanding ECS Task Definition

**Key Components:**
- **Family**: Task definition name (`mini-java-app-task`)
- **Launch Type**: `FARGATE` (serverless)
- **Network Mode**: `awsvpc` (required for Fargate)
- **CPU/Memory**: Valid combinations:
  - CPU: `256` (.25 vCPU) → Memory: `512`, `1024`, `2048` MB
  - CPU: `512` (.5 vCPU) → Memory: `1024`, `2048`, `3072`, `4096` MB
  - CPU: `1024` (1 vCPU) → Memory: `2048`-`8192` MB
  - CPU: `2048` (2 vCPU) → Memory: `4096`-`16384` MB

**Container Definition:**
- Image: ECR image URI
- Port: `8080` (application port)
- Environment variables: Application configuration
- Log configuration: CloudWatch Logs

### Understanding ECS Service

**Key Components:**
- **Desired Count**: Number of tasks to run (default: 2)
- **Launch Type**: `FARGATE`
- **Network Configuration**:
  - Subnets: At least 2 in different AZs
  - Security Groups: Controls inbound/outbound traffic
  - Public IP: `ENABLED` (for internet access)
- **Deployment Configuration**:
  - Maximum Percent: 200% (allows rolling updates)
  - Minimum Healthy Percent: 50% (maintains availability)

### CloudWatch Log Group

Create log group before deployment:
```bash
aws logs create-log-group \
  --log-group-name /ecs/mini-java-app \
  --region us-east-1
```

---

## Deployment

### Deploy to AWS ECS Fargate

#### Linux/macOS
```bash
cd scripts
chmod +x deploy-image.sh
./deploy-image.sh
```

#### Windows
```cmd
cd scripts
deploy-image.bat
```

**Follow the prompts:**
1. Enter AWS Region (e.g., `us-east-1`)
2. Enter ECS Cluster Name (e.g., `mini-java-app-cluster`)
3. Enter VPC ID (e.g., `vpc-xxxxxxxxx`)
4. Enter Subnet IDs (comma-separated, e.g., `subnet-xxx,subnet-yyy`)
5. Enter Security Group ID (e.g., `sg-xxxxxxxxx`)
6. Enter ECR Image URI (e.g., `123456789.dkr.ecr.us-east-1.amazonaws.com/mini-java-app:latest`)
7. Do you need a load balancer? (y/n)
   - If `y`: Script will create ALB and Target Group automatically
   - If `n`: Service will run without load balancer

**What the script does:**
1. Creates ECS cluster (if doesn't exist)
2. Creates Application Load Balancer and Target Group (if requested)
3. Creates CloudWatch Log Group
4. Registers task definition
5. Creates or updates ECS service
6. Waits for service to become stable
7. Displays deployment summary

### Verify Deployment

```bash
# Check service status
aws ecs describe-services \
  --cluster mini-java-app-cluster \
  --services mini-java-app-service \
  --region us-east-1

# Check running tasks
aws ecs list-tasks \
  --cluster mini-java-app-cluster \
  --service-name mini-java-app-service \
  --region us-east-1

# View logs
aws logs tail /ecs/mini-java-app --follow
```

### Access the Application

**With Load Balancer:**
- Get ALB DNS name from deployment output
- Access: `http://<alb-dns-name>/health`

**Without Load Balancer:**
- Get task public IP:
  ```bash
  aws ecs list-tasks \
    --cluster mini-java-app-cluster \
    --service-name mini-java-app-service \
    --query 'taskArns[0]' \
    --output text | xargs -I {} aws ecs describe-tasks \
    --cluster mini-java-app-cluster \
    --tasks {} \
    --query 'tasks[0].attachments[0].details[?name==`networkInterfaceId`].value' \
    --output text | xargs -I {} aws ec2 describe-network-interfaces \
    --network-interface-ids {} \
    --query 'NetworkInterfaces[0].Association.PublicIp' \
    --output text
  ```
- Access: `http://<public-ip>:8080/health`

---

## Configuration Management

### Environment Variables

Update environment variables in `ecs/task-definition.json`:

```json
"environment": [
  {
    "name": "SERVER_PORT",
    "value": "8080"
  },
  {
    "name": "DB_HOST",
    "value": "your-database-host"
  }
]
```

### Secrets Management (Recommended)

Use AWS Secrets Manager or SSM Parameter Store:

```json
"secrets": [
  {
    "name": "DB_PASSWORD",
    "valueFrom": "arn:aws:secretsmanager:region:account:secret:db-password"
  }
]
```

### Application Configuration

Mount configuration files using EFS:

1. Create EFS file system
2. Add volume configuration to task definition
3. Mount to `/app/config` in container

---

## Troubleshooting

### Common Issues

#### Task Fails to Start

**Symptoms:**
- Tasks in `PENDING` state
- Tasks stop immediately after starting

**Solutions:**
1. Check CloudWatch Logs:
   ```bash
   aws logs tail /ecs/mini-java-app --follow
   ```

2. Check task stopped reason:
   ```bash
   aws ecs describe-tasks \
     --cluster mini-java-app-cluster \
     --tasks <task-id> \
     --query 'tasks[0].stoppedReason'
   ```

3. Verify IAM roles have correct permissions
4. Check if image exists in ECR
5. Verify CPU/memory combinations are valid

#### Network Issues

**Symptoms:**
- Cannot access application
- Tasks cannot pull image from ECR

**Solutions:**
1. Verify security group allows inbound traffic on port 8080
2. Check subnets have route to internet gateway
3. Verify `assignPublicIp` is `ENABLED`
4. Check NAT Gateway if using private subnets

#### CPU/Memory Errors

**Symptoms:**
- Tasks killed with out-of-memory errors
- Tasks fail with resource allocation errors

**Solutions:**
1. Increase task CPU/memory:
   - Edit `ecs/task-definition.json`
   - Use valid Fargate combinations
   - Register new task definition
   - Update service with new definition

2. Optimize JVM memory:
   - Adjust `JAVA_OPTS`: `-Xmx512m -Xms256m`
   - Ensure heap size < container memory

#### Image Pull Errors

**Symptoms:**
- `CannotPullContainerError`

**Solutions:**
1. Verify image URI is correct
2. Check ECR permissions:
   ```bash
   aws ecr get-login-password --region us-east-1 | \
     docker login --username AWS --password-stdin \
     <account-id>.dkr.ecr.us-east-1.amazonaws.com
   ```
3. Verify task execution role has ECR permissions

---

## Scaling and Management

### Manual Scaling

```bash
# Scale to 5 tasks
aws ecs update-service \
  --cluster mini-java-app-cluster \
  --service mini-java-app-service \
  --desired-count 5
```

### Auto Scaling

Configure Service Auto Scaling:

```bash
# Register scalable target
aws application-autoscaling register-scalable-target \
  --service-namespace ecs \
  --resource-id service/mini-java-app-cluster/mini-java-app-service \
  --scalable-dimension ecs:service:DesiredCount \
  --min-capacity 2 \
  --max-capacity 10

# Create scaling policy (target tracking)
aws application-autoscaling put-scaling-policy \
  --service-namespace ecs \
  --resource-id service/mini-java-app-cluster/mini-java-app-service \
  --scalable-dimension ecs:service:DesiredCount \
  --policy-name cpu-scaling-policy \
  --policy-type TargetTrackingScaling \
  --target-tracking-scaling-policy-configuration file://scaling-policy.json
```

**scaling-policy.json:**
```json
{
  "TargetValue": 75.0,
  "PredefinedMetricSpecification": {
    "PredefinedMetricType": "ECSServiceAverageCPUUtilization"
  },
  "ScaleInCooldown": 300,
  "ScaleOutCooldown": 60
}
```

### Blue/Green Deployments

Use AWS CodeDeploy for blue/green deployments:

1. Create CodeDeploy application
2. Create deployment group
3. Configure deployment settings
4. Deploy new task definition revision

### Rolling Updates

Default deployment strategy:
- Maximum: 200% (can have 2x desired count during deployment)
- Minimum: 50% (maintains at least 50% capacity)

### Service Discovery

Enable service discovery with AWS Cloud Map:

```bash
aws servicediscovery create-private-dns-namespace \
  --name mini-java-app.local \
  --vpc $VPC_ID
```

---

## Security Considerations

### Container Security
1. **Run as non-root user** (already configured in Dockerfile)
2. **Use minimal base images** (eclipse-temurin JRE Alpine)
3. **Scan images for vulnerabilities**:
   ```bash
   aws ecr start-image-scan \
     --repository-name mini-java-app \
     --image-id imageTag=latest
   ```

### Network Security
1. **Use security groups** to restrict traffic
2. **Enable VPC Flow Logs** for network monitoring
3. **Use private subnets** with NAT Gateway for production
4. **Enable AWS PrivateLink** for ECR and other AWS services

### IAM Security
1. **Principle of least privilege** for task roles
2. **Separate task execution role** and task role
3. **Use IAM roles** instead of access keys
4. **Enable CloudTrail** for audit logging

### Data Security
1. **Use Secrets Manager** for sensitive data
2. **Enable encryption at rest** for EFS volumes
3. **Enable encryption in transit** (HTTPS/TLS)
4. **Rotate credentials regularly**

### Application Security
1. **Update dependencies** regularly
2. **Enable security scanning** in CI/CD pipeline
3. **Use Web Application Firewall** (AWS WAF) with ALB
4. **Implement rate limiting** and DDoS protection

---

## Technology-Specific Notes

### Java Application Optimization

1. **JVM Memory Settings**:
   - Set heap size based on container memory
   - Use `-XX:+UseContainerSupport` for container awareness
   - Set `-XX:MaxRAMPercentage=75.0` for automatic sizing

2. **Startup Time**:
   - Consider using GraalVM native image for faster startup
   - Use Spring Boot 3.x with native hints
   - Optimize class loading

3. **Monitoring**:
   - Enable JMX for monitoring
   - Use Micrometer for metrics
   - Integrate with CloudWatch or Prometheus

4. **Logging**:
   - Use structured logging (JSON format)
   - Configure log levels appropriately
   - Use CloudWatch Logs Insights for analysis

### Maven Build Optimization

1. **Dependency Caching**:
   - Copy `pom.xml` first in Dockerfile
   - Run `mvn dependency:go-offline`
   - Leverage Docker layer caching

2. **Build Performance**:
   - Use Maven daemon for faster builds
   - Skip tests in Docker build (run in CI)
   - Use multi-threaded builds: `mvn -T 4`

---

## Additional Resources

- [AWS ECS Documentation](https://docs.aws.amazon.com/ecs/)
- [AWS Fargate Documentation](https://docs.aws.amazon.com/AmazonECS/latest/userguide/what-is-fargate.html)
- [Docker Best Practices](https://docs.docker.com/develop/dev-best-practices/)
- [Java Container Best Practices](https://docs.oracle.com/en/java/javase/11/docs/)

---

## Support

For issues or questions:
1. Check CloudWatch Logs: `/ecs/mini-java-app`
2. Review ECS service events
3. Verify AWS service status
4. Contact AWS Support if needed
