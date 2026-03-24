# Mini Java Application - AWS ECS Fargate Deployment Guide

## Table of Contents
1. [Overview](#overview)
2. [Prerequisites](#prerequisites)
3. [Project Structure](#project-structure)
4. [Local Development](#local-development)
5. [AWS ECS Fargate Prerequisites](#aws-ecs-fargate-prerequisites)
6. [Building and Pushing Docker Image](#building-and-pushing-docker-image)
7. [ECS Task Definition Explained](#ecs-task-definition-explained)
8. [ECS Service Configuration](#ecs-service-configuration)
9. [Deployment to AWS ECS Fargate](#deployment-to-aws-ecs-fargate)
10. [Configuration Management](#configuration-management)
11. [Monitoring and Logging](#monitoring-and-logging)
12. [Troubleshooting](#troubleshooting)
13. [Security Considerations](#security-considerations)
14. [Scaling and Management](#scaling-and-management)

---

## Overview

This guide provides comprehensive instructions for deploying the Mini Java Application to AWS ECS Fargate. The application is a Java 11 application built with Maven and packaged as a JAR file.

**Technology Stack:**
- Java 11
- Maven 3.9.4
- Amazon Corretto 11 (Runtime)
- Spring Boot 2.7.0
- MySQL Connector 8.0.33
- AWS ECS Fargate
- Docker

**Application Details:**
- Application Port: 8080
- Package Type: JAR
- Build Tool: Maven
- Base Image: amazoncorretto:11

---

## Prerequisites

### Required Software
- **Docker**: Version 20.10 or higher
  - [Install Docker](https://docs.docker.com/get-docker/)
- **AWS CLI**: Version 2.x
  - [Install AWS CLI](https://docs.aws.amazon.com/cli/latest/userguide/getting-started-install.html)
- **Git**: For version control
- **Java 11**: For local development (optional)
- **Maven 3.6+**: For local builds (optional)

### AWS Account Requirements
- Active AWS account with appropriate permissions
- IAM user with programmatic access
- AWS CLI configured with credentials

### Configure AWS CLI
```bash
aws configure
# Enter your AWS Access Key ID
# Enter your AWS Secret Access Key
# Enter your default region (e.g., us-east-1)
# Enter your default output format (json)
```

Verify configuration:
```bash
aws sts get-caller-identity
```

---

## Project Structure

```
mini-java-app/
├── src/
│   └── main/
│       ├── java/
│       │   └── com/test/
│       │       ├── MiniApp.java
│       │       └── DatabaseService.java
│       └── resources/
│           └── application.properties
├── pom.xml
├── Dockerfile
├── .dockerignore
├── docker-compose.yml
├── scripts/
│   ├── build-push.sh          # Linux/macOS build script
│   ├── build-push.bat         # Windows build script
│   ├── deploy-image.sh        # Linux/macOS deployment script
│   └── deploy-image.bat       # Windows deployment script
├── ecs/
│   ├── task-definition.json   # ECS task definition
│   └── service-definition.json # ECS service definition
└── docs/
    └── DEPLOYMENT.md          # This file
```

---

## Local Development

### Using Docker Compose

1. **Build and run locally:**
   ```bash
   docker-compose up --build
   ```

2. **Access the application:**
   ```
   http://localhost:8080
   ```

3. **View logs:**
   ```bash
   docker-compose logs -f mini-java-app
   ```

4. **Stop the application:**
   ```bash
   docker-compose down
   ```

### Environment Variables

Create a `.env` file in the project root for local development:

```env
# Database Configuration
DATABASE_URL=jdbc:mysql://host.docker.internal:3306/mini_app_db
DATABASE_USERNAME=root
DATABASE_PASSWORD=your_password

# Cache Configuration
CACHE_REDIS_HOST=host.docker.internal
CACHE_REDIS_PORT=6379
CACHE_REDIS_PASSWORD=your_redis_password

# External Services
EXTERNAL_API_BASE_URL=http://api.example.com:8080/v1
EXTERNAL_API_KEY=your_api_key

# Security
SECURITY_JWT_SECRET=your_jwt_secret
SECURITY_ADMIN_USERNAME=admin
SECURITY_ADMIN_PASSWORD=your_admin_password
```

---

## AWS ECS Fargate Prerequisites

### 1. VPC and Networking Setup

**Create VPC (if not exists):**
```bash
aws ec2 create-vpc --cidr-block 10.0.0.0/16 --region us-east-1
```

**Create Subnets (at least 2 in different AZs):**
```bash
# Subnet 1
aws ec2 create-subnet \
  --vpc-id vpc-xxxxx \
  --cidr-block 10.0.1.0/24 \
  --availability-zone us-east-1a

# Subnet 2
aws ec2 create-subnet \
  --vpc-id vpc-xxxxx \
  --cidr-block 10.0.2.0/24 \
  --availability-zone us-east-1b
```

**Create Internet Gateway:**
```bash
aws ec2 create-internet-gateway
aws ec2 attach-internet-gateway --vpc-id vpc-xxxxx --internet-gateway-id igw-xxxxx
```

**Create Route Table:**
```bash
aws ec2 create-route-table --vpc-id vpc-xxxxx
aws ec2 create-route --route-table-id rtb-xxxxx --destination-cidr-block 0.0.0.0/0 --gateway-id igw-xxxxx
aws ec2 associate-route-table --subnet-id subnet-xxxxx --route-table-id rtb-xxxxx
```

### 2. Security Group Configuration

**Create Security Group:**
```bash
aws ec2 create-security-group \
  --group-name mini-java-app-sg \
  --description "Security group for Mini Java App" \
  --vpc-id vpc-xxxxx
```

**Add Inbound Rules:**
```bash
# Allow HTTP traffic on port 8080
aws ec2 authorize-security-group-ingress \
  --group-id sg-xxxxx \
  --protocol tcp \
  --port 8080 \
  --cidr 0.0.0.0/0

# Allow HTTP traffic on port 80 (for ALB)
aws ec2 authorize-security-group-ingress \
  --group-id sg-xxxxx \
  --protocol tcp \
  --port 80 \
  --cidr 0.0.0.0/0
```

### 3. IAM Roles Setup

**Create ECS Task Execution Role:**

Create a trust policy file `ecs-trust-policy.json`:
```json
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
```

Create the role:
```bash
aws iam create-role \
  --role-name ecsTaskExecutionRole \
  --assume-role-policy-document file://ecs-trust-policy.json

aws iam attach-role-policy \
  --role-name ecsTaskExecutionRole \
  --policy-arn arn:aws:iam::aws:policy/service-role/AmazonECSTaskExecutionRolePolicy
```

**Create ECS Task Role (for application permissions):**
```bash
aws iam create-role \
  --role-name ecsTaskRole \
  --assume-role-policy-document file://ecs-trust-policy.json

# Attach policies as needed for your application
# Example: S3 access, DynamoDB access, etc.
```

### 4. CloudWatch Logs Setup

**Create Log Group:**
```bash
aws logs create-log-group --log-group-name /ecs/mini-java-app --region us-east-1
```

**Set Retention Policy (optional):**
```bash
aws logs put-retention-policy \
  --log-group-name /ecs/mini-java-app \
  --retention-in-days 7
```

---

## Building and Pushing Docker Image

### Option 1: Using Build Script (Recommended)

**Linux/macOS:**
```bash
cd /path/to/mini-java-app
chmod +x scripts/build-push.sh
./scripts/build-push.sh
```

**Windows:**
```cmd
cd C:\path\to\mini-java-app
scripts\build-push.bat
```

The script will:
1. Prompt for registry type (AWS ECR or Docker Hub)
2. Authenticate with the selected registry
3. Build the Docker image
4. Push the image to the registry

### Option 2: Manual Build and Push

**Build Docker Image:**
```bash
docker build -t mini-java-app:latest .
```

**Tag for ECR:**
```bash
docker tag mini-java-app:latest \
  123456789.dkr.ecr.us-east-1.amazonaws.com/mini-java-app:latest
```

**Authenticate with ECR:**
```bash
aws ecr get-login-password --region us-east-1 | \
  docker login --username AWS --password-stdin \
  123456789.dkr.ecr.us-east-1.amazonaws.com
```

**Create ECR Repository (if not exists):**
```bash
aws ecr create-repository --repository-name mini-java-app --region us-east-1
```

**Push to ECR:**
```bash
docker push 123456789.dkr.ecr.us-east-1.amazonaws.com/mini-java-app:latest
```

---

## ECS Task Definition Explained

The task definition (`ecs/task-definition.json`) defines how your container runs on ECS Fargate.

### Key Components:

**1. Launch Type Configuration:**
```json
{
  "requiresCompatibilities": ["FARGATE"],
  "networkMode": "awsvpc"
}
```
- `FARGATE`: Serverless compute engine
- `awsvpc`: Each task gets its own ENI and private IP

**2. CPU and Memory:**
```json
{
  "cpu": "512",
  "memory": "1024"
}
```
Valid Fargate combinations:
- CPU: 256 (.25 vCPU) → Memory: 512, 1024, 2048 MB
- CPU: 512 (.5 vCPU) → Memory: 1024, 2048, 3072, 4096 MB
- CPU: 1024 (1 vCPU) → Memory: 2048-8192 MB
- CPU: 2048 (2 vCPU) → Memory: 4096-16384 MB

**3. IAM Roles:**
```json
{
  "executionRoleArn": "arn:aws:iam::ACCOUNT_ID:role/ecsTaskExecutionRole",
  "taskRoleArn": "arn:aws:iam::ACCOUNT_ID:role/ecsTaskRole"
}
```
- `executionRoleArn`: Allows ECS to pull images and write logs
- `taskRoleArn`: Permissions for your application (S3, DynamoDB, etc.)

**4. Container Definition:**
```json
{
  "containerDefinitions": [
    {
      "name": "mini-java-app",
      "image": "IMAGE_URI",
      "essential": true,
      "portMappings": [{"containerPort": 8080, "protocol": "tcp"}],
      "environment": [...],
      "logConfiguration": {...}
    }
  ]
}
```

**5. Logging Configuration:**
```json
{
  "logConfiguration": {
    "logDriver": "awslogs",
    "options": {
      "awslogs-group": "/ecs/mini-java-app",
      "awslogs-region": "us-east-1",
      "awslogs-stream-prefix": "ecs"
    }
  }
}
```

---

## ECS Service Configuration

The service definition (`ecs/service-definition.json`) manages task deployment and scaling.

### Key Components:

**1. Service Configuration:**
```json
{
  "serviceName": "mini-java-app-service",
  "desiredCount": 2,
  "launchType": "FARGATE"
}
```
- `desiredCount`: Number of tasks to run (2 for high availability)

**2. Network Configuration:**
```json
{
  "networkConfiguration": {
    "awsvpcConfiguration": {
      "subnets": ["subnet-xxxxx", "subnet-yyyyy"],
      "securityGroups": ["sg-xxxxx"],
      "assignPublicIp": "ENABLED"
    }
  }
}
```
- Use at least 2 subnets in different AZs
- `assignPublicIp`: Required if tasks need internet access

**3. Deployment Configuration:**
```json
{
  "deploymentConfiguration": {
    "maximumPercent": 200,
    "minimumHealthyPercent": 50,
    "deploymentCircuitBreaker": {
      "enable": true,
      "rollback": true
    }
  }
}
```
- `maximumPercent`: Max tasks during deployment (200% = 4 tasks)
- `minimumHealthyPercent`: Min healthy tasks (50% = 1 task)
- Circuit breaker: Automatic rollback on failure

**4. Load Balancer (Optional):**
```json
{
  "loadBalancers": [
    {
      "targetGroupArn": "arn:aws:elasticloadbalancing:...",
      "containerName": "mini-java-app",
      "containerPort": 8080
    }
  ],
  "healthCheckGracePeriodSeconds": 300
}
```

---

## Deployment to AWS ECS Fargate

### Using Deployment Script (Recommended)

**Linux/macOS:**
```bash
chmod +x scripts/deploy-image.sh
./scripts/deploy-image.sh
```

**Windows:**
```cmd
scripts\deploy-image.bat
```

The script will:
1. Prompt for AWS region and cluster name
2. Create cluster if it doesn't exist
3. Prompt for network configuration (VPC, subnets, security group)
4. Prompt for ECR image URI
5. Optionally create Application Load Balancer and Target Group
6. Create CloudWatch log group
7. Register task definition
8. Create or update ECS service
9. Wait for service to stabilize
10. Display deployment summary

### Manual Deployment Steps

**1. Create ECS Cluster:**
```bash
aws ecs create-cluster --cluster-name mini-java-app-cluster --region us-east-1
```

**2. Register Task Definition:**
```bash
# Update placeholders in task-definition.json first
aws ecs register-task-definition \
  --cli-input-json file://ecs/task-definition.json \
  --region us-east-1
```

**3. Create Service:**
```bash
# Update placeholders in service-definition.json first
aws ecs create-service \
  --cli-input-json file://ecs/service-definition.json \
  --region us-east-1
```

**4. Wait for Service Stability:**
```bash
aws ecs wait services-stable \
  --cluster mini-java-app-cluster \
  --services mini-java-app-service \
  --region us-east-1
```

---

## Configuration Management

### Environment Variables

All configuration is managed through environment variables defined in the task definition.

**Database Configuration:**
- `DATABASE_URL`: JDBC connection string
- `DATABASE_USERNAME`: Database username
- `DATABASE_PASSWORD`: Database password
- `DATABASE_DRIVER`: JDBC driver class
- `DATABASE_POOL_MAX_CONNECTIONS`: Connection pool size
- `DATABASE_POOL_TIMEOUT`: Connection timeout

**Cache Configuration:**
- `CACHE_REDIS_HOST`: Redis host
- `CACHE_REDIS_PORT`: Redis port
- `CACHE_REDIS_PASSWORD`: Redis password
- `CACHE_REDIS_DATABASE`: Redis database number

**External Services:**
- `EXTERNAL_API_BASE_URL`: External API base URL
- `EXTERNAL_API_TIMEOUT`: API timeout in milliseconds
- `EXTERNAL_API_KEY`: API authentication key
- `PAYMENT_SERVICE_URL`: Payment service URL
- `PAYMENT_SERVICE_USERNAME`: Payment service username
- `PAYMENT_SERVICE_PASSWORD`: Payment service password

**Security:**
- `SECURITY_JWT_SECRET`: JWT signing secret
- `SECURITY_ADMIN_USERNAME`: Admin username
- `SECURITY_ADMIN_PASSWORD`: Admin password
- `SECURITY_ENCRYPTION_KEY`: Encryption key

**Monitoring:**
- `MONITORING_ENDPOINT`: Monitoring endpoint URL
- `MONITORING_USERNAME`: Monitoring username
- `MONITORING_PASSWORD`: Monitoring password

**Messaging:**
- `MESSAGING_RABBITMQ_HOST`: RabbitMQ host
- `MESSAGING_RABBITMQ_PORT`: RabbitMQ port
- `MESSAGING_RABBITMQ_USERNAME`: RabbitMQ username
- `MESSAGING_RABBITMQ_PASSWORD`: RabbitMQ password

### Using AWS Secrets Manager (Recommended for Production)

**Store secrets:**
```bash
aws secretsmanager create-secret \
  --name mini-java-app/database \
  --secret-string '{"username":"admin","password":"secret123"}' \
  --region us-east-1
```

**Update task definition to use secrets:**
```json
{
  "secrets": [
    {
      "name": "DATABASE_PASSWORD",
      "valueFrom": "arn:aws:secretsmanager:us-east-1:123456789:secret:mini-java-app/database:password::"
    }
  ]
}
```

---

## Monitoring and Logging

### CloudWatch Logs

**View logs in real-time:**
```bash
aws logs tail /ecs/mini-java-app --follow --region us-east-1
```

**View logs for specific task:**
```bash
aws logs tail /ecs/mini-java-app --follow \
  --filter-pattern "ecs/mini-java-app/TASK_ID" \
  --region us-east-1
```

**Search logs:**
```bash
aws logs filter-log-events \
  --log-group-name /ecs/mini-java-app \
  --filter-pattern "ERROR" \
  --region us-east-1
```

### CloudWatch Metrics

**View service metrics:**
```bash
aws cloudwatch get-metric-statistics \
  --namespace AWS/ECS \
  --metric-name CPUUtilization \
  --dimensions Name=ServiceName,Value=mini-java-app-service \
  --start-time 2024-01-01T00:00:00Z \
  --end-time 2024-01-01T23:59:59Z \
  --period 3600 \
  --statistics Average \
  --region us-east-1
```

### ECS Service Monitoring

**Check service status:**
```bash
aws ecs describe-services \
  --cluster mini-java-app-cluster \
  --services mini-java-app-service \
  --region us-east-1
```

**List running tasks:**
```bash
aws ecs list-tasks \
  --cluster mini-java-app-cluster \
  --service-name mini-java-app-service \
  --region us-east-1
```

**Describe task:**
```bash
aws ecs describe-tasks \
  --cluster mini-java-app-cluster \
  --tasks TASK_ARN \
  --region us-east-1
```

---

## Troubleshooting

### Common Issues

#### 1. Task Fails to Start

**Symptoms:**
- Tasks start and immediately stop
- Status shows "STOPPED"

**Possible Causes:**
- Invalid CPU/memory combination
- Image pull errors
- Application crashes on startup
- Missing IAM permissions

**Solutions:**
```bash
# Check task stopped reason
aws ecs describe-tasks \
  --cluster mini-java-app-cluster \
  --tasks TASK_ARN \
  --region us-east-1 \
  --query 'tasks[0].stoppedReason'

# Check CloudWatch logs
aws logs tail /ecs/mini-java-app --follow --region us-east-1

# Verify IAM role permissions
aws iam get-role --role-name ecsTaskExecutionRole
```

#### 2. Cannot Pull Image from ECR

**Symptoms:**
- Error: "CannotPullContainerError"

**Solutions:**
```bash
# Verify ECR repository exists
aws ecr describe-repositories --repository-names mini-java-app --region us-east-1

# Check execution role has ECR permissions
aws iam list-attached-role-policies --role-name ecsTaskExecutionRole

# Verify image exists
aws ecr describe-images --repository-name mini-java-app --region us-east-1
```

#### 3. Network Connectivity Issues

**Symptoms:**
- Tasks cannot connect to external services
- Database connection failures

**Solutions:**
```bash
# Verify security group rules
aws ec2 describe-security-groups --group-ids sg-xxxxx

# Check subnet route tables
aws ec2 describe-route-tables --filters "Name=association.subnet-id,Values=subnet-xxxxx"

# Verify NAT Gateway (if using private subnets)
aws ec2 describe-nat-gateways --filter "Name=vpc-id,Values=vpc-xxxxx"
```

#### 4. Service Not Reaching Steady State

**Symptoms:**
- Service stuck in "DRAINING" or "PENDING"
- Tasks repeatedly fail health checks

**Solutions:**
```bash
# Check service events
aws ecs describe-services \
  --cluster mini-java-app-cluster \
  --services mini-java-app-service \
  --region us-east-1 \
  --query 'services[0].events'

# Verify target group health
aws elbv2 describe-target-health \
  --target-group-arn TARGET_GROUP_ARN \
  --region us-east-1

# Check application logs
aws logs tail /ecs/mini-java-app --follow --region us-east-1
```

#### 5. High CPU or Memory Usage

**Symptoms:**
- Tasks being killed due to OOM
- Slow application performance

**Solutions:**
```bash
# Check current resource utilization
aws ecs describe-tasks \
  --cluster mini-java-app-cluster \
  --tasks TASK_ARN \
  --region us-east-1 \
  --query 'tasks[0].containers[0].{cpu:cpu,memory:memory}'

# Update task definition with more resources
# Edit ecs/task-definition.json:
# "cpu": "1024",
# "memory": "2048"

# Register new task definition and update service
```

### Debug Commands

**Enable ECS Exec for debugging:**
```bash
aws ecs update-service \
  --cluster mini-java-app-cluster \
  --service mini-java-app-service \
  --enable-execute-command \
  --region us-east-1

# Connect to running task
aws ecs execute-command \
  --cluster mini-java-app-cluster \
  --task TASK_ID \
  --container mini-java-app \
  --interactive \
  --command "/bin/sh"
```

---

## Security Considerations

### 1. IAM Roles and Permissions

**Principle of Least Privilege:**
- Grant only necessary permissions to task roles
- Use separate roles for different services
- Regularly audit IAM policies

**Example Task Role Policy:**
```json
{
  "Version": "2012-10-17",
  "Statement": [
    {
      "Effect": "Allow",
      "Action": [
        "s3:GetObject",
        "s3:PutObject"
      ],
      "Resource": "arn:aws:s3:::my-bucket/*"
    }
  ]
}
```

### 2. Secrets Management

**Use AWS Secrets Manager:**
- Store sensitive data in Secrets Manager
- Reference secrets in task definition
- Enable automatic rotation

**Never:**
- Hardcode secrets in code or Dockerfile
- Store secrets in environment variables in plain text
- Commit secrets to version control

### 3. Network Security

**Security Group Best Practices:**
- Restrict inbound traffic to necessary ports only
- Use security group rules instead of CIDR blocks when possible
- Implement defense in depth

**Example Security Group Rules:**
```bash
# Allow traffic only from ALB security group
aws ec2 authorize-security-group-ingress \
  --group-id sg-app \
  --protocol tcp \
  --port 8080 \
  --source-group sg-alb
```

### 4. Container Security

**Image Security:**
- Use official base images (Amazon Corretto)
- Scan images for vulnerabilities
- Keep base images updated
- Use specific image tags (not `latest`)

**Runtime Security:**
- Run containers as non-root user
- Use read-only root filesystem when possible
- Limit container capabilities

### 5. Logging and Monitoring

**Enable CloudTrail:**
```bash
aws cloudtrail create-trail \
  --name mini-java-app-trail \
  --s3-bucket-name my-cloudtrail-bucket
```

**Set up CloudWatch Alarms:**
```bash
aws cloudwatch put-metric-alarm \
  --alarm-name mini-java-app-high-cpu \
  --alarm-description "Alert when CPU exceeds 80%" \
  --metric-name CPUUtilization \
  --namespace AWS/ECS \
  --statistic Average \
  --period 300 \
  --threshold 80 \
  --comparison-operator GreaterThanThreshold \
  --evaluation-periods 2
```

---

## Scaling and Management

### Auto Scaling

**Create Auto Scaling Target:**
```bash
aws application-autoscaling register-scalable-target \
  --service-namespace ecs \
  --resource-id service/mini-java-app-cluster/mini-java-app-service \
  --scalable-dimension ecs:service:DesiredCount \
  --min-capacity 2 \
  --max-capacity 10 \
  --region us-east-1
```

**Create Scaling Policy (CPU-based):**
```bash
aws application-autoscaling put-scaling-policy \
  --service-namespace ecs \
  --resource-id service/mini-java-app-cluster/mini-java-app-service \
  --scalable-dimension ecs:service:DesiredCount \
  --policy-name cpu-scaling-policy \
  --policy-type TargetTrackingScaling \
  --target-tracking-scaling-policy-configuration '{
    "TargetValue": 70.0,
    "PredefinedMetricSpecification": {
      "PredefinedMetricType": "ECSServiceAverageCPUUtilization"
    },
    "ScaleInCooldown": 300,
    "ScaleOutCooldown": 60
  }' \
  --region us-east-1
```

### Blue/Green Deployments

**Using AWS CodeDeploy:**

1. Create CodeDeploy application:
```bash
aws deploy create-application \
  --application-name mini-java-app \
  --compute-platform ECS
```

2. Create deployment group:
```bash
aws deploy create-deployment-group \
  --application-name mini-java-app \
  --deployment-group-name mini-java-app-dg \
  --service-role-arn arn:aws:iam::ACCOUNT_ID:role/CodeDeployServiceRole \
  --ecs-services clusterName=mini-java-app-cluster,serviceName=mini-java-app-service \
  --load-balancer-info targetGroupInfoList=[{name=mini-java-app-tg}] \
  --blue-green-deployment-configuration '{
    "terminateBlueInstancesOnDeploymentSuccess": {
      "action": "TERMINATE",
      "terminationWaitTimeInMinutes": 5
    },
    "deploymentReadyOption": {
      "actionOnTimeout": "CONTINUE_DEPLOYMENT"
    }
  }'
```

### Rolling Updates

**Update service with new task definition:**
```bash
aws ecs update-service \
  --cluster mini-java-app-cluster \
  --service mini-java-app-service \
  --task-definition mini-java-app-task:2 \
  --region us-east-1
```

**Force new deployment:**
```bash
aws ecs update-service \
  --cluster mini-java-app-cluster \
  --service mini-java-app-service \
  --force-new-deployment \
  --region us-east-1
```

### Capacity Providers

**Create Fargate capacity provider strategy:**
```bash
aws ecs put-cluster-capacity-providers \
  --cluster mini-java-app-cluster \
  --capacity-providers FARGATE FARGATE_SPOT \
  --default-capacity-provider-strategy \
    capacityProvider=FARGATE,weight=1,base=2 \
    capacityProvider=FARGATE_SPOT,weight=4 \
  --region us-east-1
```

---

## Additional Resources

### AWS Documentation
- [ECS Fargate Documentation](https://docs.aws.amazon.com/AmazonECS/latest/developerguide/AWS_Fargate.html)
- [ECS Task Definitions](https://docs.aws.amazon.com/AmazonECS/latest/developerguide/task_definitions.html)
- [ECS Service Definition](https://docs.aws.amazon.com/AmazonECS/latest/developerguide/service_definition_parameters.html)
- [CloudWatch Logs](https://docs.aws.amazon.com/AmazonCloudWatch/latest/logs/WhatIsCloudWatchLogs.html)

### Best Practices
- [ECS Best Practices Guide](https://docs.aws.amazon.com/AmazonECS/latest/bestpracticesguide/intro.html)
- [Docker Best Practices](https://docs.docker.com/develop/dev-best-practices/)
- [Java in Containers](https://docs.oracle.com/en/java/javase/11/docs/specs/man/java.html)

### Support
- AWS Support: https://console.aws.amazon.com/support/
- ECS Forum: https://forums.aws.amazon.com/forum.jspa?forumID=187
- Stack Overflow: https://stackoverflow.com/questions/tagged/amazon-ecs

---

## Conclusion

This deployment guide provides comprehensive instructions for deploying the Mini Java Application to AWS ECS Fargate. Follow the steps carefully, and refer to the troubleshooting section if you encounter any issues.

For production deployments, ensure you:
- Use AWS Secrets Manager for sensitive data
- Enable auto-scaling
- Set up comprehensive monitoring and alerting
- Implement proper security controls
- Use blue/green deployments for zero-downtime updates
- Regularly update base images and dependencies

**Happy Deploying! 🚀**
