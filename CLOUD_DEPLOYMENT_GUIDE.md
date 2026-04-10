# Cloud Deployment Guide - Mini Java Application

## Overview
This application has been fully refactored to be cloud-ready and follows AWS best practices for containerized deployments.

## Cloud Readiness Changes

### 1. Configuration Management
- ✅ **Removed hardcoded credentials** - All credentials now use environment variables
- ✅ **Externalized configuration** - All configuration values can be set via environment variables
- ✅ **AWS Secrets Manager integration** - Sensitive values stored securely in AWS Secrets Manager
- ✅ **Environment-specific configuration** - Support for dev, staging, production environments

### 2. File System Dependencies
- ✅ **Classpath resources** - Configuration files loaded from classpath instead of absolute paths
- ✅ **Removed hardcoded file paths** - All file paths configurable via environment variables
- ✅ **Container-friendly logging** - Console logging instead of file-based logging
- ✅ **Stateless design** - No local file dependencies required for operation

### 3. Database & Caching
- ✅ **HikariCP connection pooling** - Production-ready database connection management
- ✅ **Connection timeouts** - Proper timeout configurations for cloud environments
- ✅ **AWS RDS ready** - Compatible with Amazon RDS MySQL instances
- ✅ **ElastiCache ready** - Redis configuration for AWS ElastiCache

### 4. Networking & Communication
- ✅ **Environment-based ports** - Server port configurable via SERVER_PORT variable
- ✅ **HTTP server** - Replaced raw sockets with proper HTTP server
- ✅ **Health check endpoint** - /health endpoint for AWS load balancers
- ✅ **Container-friendly binding** - Binds to 0.0.0.0 for container networking

### 5. Logging & Monitoring
- ✅ **Structured JSON logging** - Logback with JSON encoder for CloudWatch
- ✅ **SLF4J integration** - Professional logging framework
- ✅ **MDC for tracing** - Correlation IDs for distributed tracing
- ✅ **CloudWatch compatible** - Logs format compatible with AWS CloudWatch Insights

### 6. Security
- ✅ **No hardcoded secrets** - All secrets externalized
- ✅ **Non-root container user** - Runs as non-privileged user
- ✅ **Secrets Manager integration** - AWS Secrets Manager for sensitive data
- ✅ **Security best practices** - Follows OWASP and AWS security guidelines

### 7. Resource Management
- ✅ **Connection pooling** - HikariCP for efficient database connections
- ✅ **Proper resource cleanup** - Try-with-resources for all I/O operations
- ✅ **Memory limits** - JVM configured for container memory limits
- ✅ **Health checks** - Docker and ECS health checks implemented

## Environment Variables

### Required Environment Variables
```bash
# Database (use AWS RDS endpoint)
DATABASE_URL=jdbc:mysql://your-rds-instance.region.rds.amazonaws.com:3306/mini_app_db
DATABASE_USERNAME=your-db-username
DATABASE_PASSWORD=your-db-password

# Redis (use AWS ElastiCache endpoint)
REDIS_HOST=your-elasticache-instance.cache.amazonaws.com
REDIS_PORT=6379
REDIS_PASSWORD=your-redis-password

# Security (store in AWS Secrets Manager)
JWT_SECRET=your-jwt-secret
ADMIN_USERNAME=your-admin-username
ADMIN_PASSWORD=your-admin-password
ENCRYPTION_KEY=your-encryption-key
```

### Optional Environment Variables
```bash
# Server Configuration
SERVER_PORT=8080
SERVER_HOST=0.0.0.0

# Connection Pool Settings
DATABASE_POOL_MAX_CONNECTIONS=20
DATABASE_CONNECTION_TIMEOUT=30000
DATABASE_IDLE_TIMEOUT=600000

# Logging
LOGGING_LEVEL=INFO
ENVIRONMENT=production
DEBUG_ENABLED=false
```

## AWS Deployment Instructions

### 1. Build and Push Docker Image

```bash
# Build the Docker image
docker build -t mini-java-app:latest .

# Tag for ECR
docker tag mini-java-app:latest YOUR_ACCOUNT_ID.dkr.ecr.YOUR_REGION.amazonaws.com/mini-java-app:latest

# Login to ECR
aws ecr get-login-password --region YOUR_REGION | docker login --username AWS --password-stdin YOUR_ACCOUNT_ID.dkr.ecr.YOUR_REGION.amazonaws.com

# Push to ECR
docker push YOUR_ACCOUNT_ID.dkr.ecr.YOUR_REGION.amazonaws.com/mini-java-app:latest
```

### 2. Create AWS Secrets Manager Secrets

```bash
# Create secrets in AWS Secrets Manager
aws secretsmanager create-secret \
  --name mini-app/database-password \
  --secret-string "your-secure-password" \
  --region YOUR_REGION

aws secretsmanager create-secret \
  --name mini-app/jwt-secret \
  --secret-string "your-jwt-secret" \
  --region YOUR_REGION

# Repeat for all sensitive configuration values
```

### 3. Deploy to AWS ECS Fargate

```bash
# Register ECS task definition
aws ecs register-task-definition \
  --cli-input-json file://aws-ecs-task-definition.json \
  --region YOUR_REGION

# Create ECS service
aws ecs create-service \
  --cluster your-cluster-name \
  --service-name mini-java-app \
  --task-definition mini-java-app:1 \
  --desired-count 2 \
  --launch-type FARGATE \
  --network-configuration "awsvpcConfiguration={subnets=[subnet-xxx],securityGroups=[sg-xxx],assignPublicIp=ENABLED}" \
  --load-balancers "targetGroupArn=arn:aws:elasticloadbalancing:region:account:targetgroup/xxx,containerName=mini-java-app,containerPort=8080"
```

### 4. Configure Application Load Balancer

```bash
# Create target group
aws elbv2 create-target-group \
  --name mini-java-app-tg \
  --protocol HTTP \
  --port 8080 \
  --vpc-id vpc-xxx \
  --target-type ip \
  --health-check-path /health \
  --health-check-interval-seconds 30

# Create ALB listener rule
aws elbv2 create-listener \
  --load-balancer-arn arn:aws:elasticloadbalancing:region:account:loadbalancer/app/xxx \
  --protocol HTTP \
  --port 80 \
  --default-actions Type=forward,TargetGroupArn=arn:aws:elasticloadbalancing:region:account:targetgroup/mini-java-app-tg/xxx
```

## Local Development

### Using Docker Compose

```bash
# Start all services (app, MySQL, Redis)
docker-compose up -d

# View logs
docker-compose logs -f app

# Stop all services
docker-compose down
```

### Using Maven

```bash
# Set environment variables
export DATABASE_URL="jdbc:mysql://localhost:3306/mini_app_db"
export DATABASE_USERNAME="root"
export DATABASE_PASSWORD="password"
# ... set other required variables

# Build and run
mvn clean package
java -jar target/*.jar
```

## Health Check

The application exposes a health check endpoint at `/health`:

```bash
curl http://localhost:8080/health
```

Response:
```json
{
  "status": "UP",
  "timestamp": "1678901234567"
}
```

## CloudWatch Logs

Logs are output in JSON format and automatically ingested by CloudWatch Logs. Example query:

```
fields @timestamp, @message, correlationId, level
| filter level = "ERROR"
| sort @timestamp desc
| limit 100
```

## Monitoring

### Key Metrics to Monitor
- **Container CPU/Memory** - Monitor in CloudWatch Container Insights
- **HTTP 5xx errors** - Application Load Balancer metrics
- **Database connections** - HikariCP metrics logged in application
- **Health check failures** - ECS service health
- **Response time** - ALB target response time

## Troubleshooting

### Common Issues

1. **Database Connection Fails**
   - Verify DATABASE_URL environment variable
   - Check RDS security group allows ECS task security group
   - Verify DATABASE_USERNAME and DATABASE_PASSWORD are correct

2. **Container Fails Health Check**
   - Check CloudWatch logs for startup errors
   - Verify /health endpoint is accessible
   - Check security groups allow health check traffic

3. **High Memory Usage**
   - Adjust JVM heap size with JAVA_OPTS
   - Increase task memory in ECS task definition
   - Review connection pool settings

## Security Best Practices

1. **Use AWS Secrets Manager** for all sensitive configuration
2. **Enable VPC Flow Logs** for network monitoring
3. **Use AWS WAF** with Application Load Balancer
4. **Enable CloudTrail** for audit logging
5. **Implement least-privilege IAM policies**
6. **Scan container images** with Amazon ECR image scanning

## Cost Optimization

1. **Use Fargate Spot** for non-critical workloads
2. **Implement auto-scaling** based on CPU/memory metrics
3. **Use RDS Reserved Instances** for predictable workloads
4. **Enable CloudWatch Logs retention** policies
5. **Right-size ECS task resources**

## Support

For issues or questions:
1. Check CloudWatch Logs for application errors
2. Review ECS task events for deployment issues
3. Verify all environment variables are set correctly
4. Ensure AWS service quotas are not exceeded
