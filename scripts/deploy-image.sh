#!/bin/bash
set -e
set -o pipefail

# Colors for output
RED='\033[0;31m'
GREEN='\033[0;32m'
YELLOW='\033[1;33m'
NC='\033[0m' # No Color

echo -e "${GREEN}=== AWS ECS Fargate Deployment Script ===${NC}"
echo ""

# Get deployment configuration
read -p "Enter AWS Region (e.g., us-east-1): " AWS_REGION
read -p "Enter ECS Cluster Name: " CLUSTER_NAME
read -p "Enter VPC ID: " VPC_ID
read -p "Enter Subnet IDs (comma-separated, at least 2): " SUBNETS_INPUT
read -p "Enter Security Group ID: " SECURITY_GROUP
read -p "Enter ECR Image URI (e.g., 123456789.dkr.ecr.us-east-1.amazonaws.com/mini-java-app:latest): " IMAGE_URI

# Convert comma-separated subnets to array
IFS=',' read -ra SUBNETS_ARRAY <<< "$SUBNETS_INPUT"
SUBNET_1=$(echo "${SUBNETS_ARRAY[0]}" | xargs)
SUBNET_2=$(echo "${SUBNETS_ARRAY[1]}" | xargs)

if [ -z "$SUBNET_2" ]; then
    echo -e "${RED}Error: At least 2 subnets are required for high availability${NC}"
    exit 1
fi

# Get AWS Account ID
echo -e "${YELLOW}Getting AWS Account ID...${NC}"
ACCOUNT_ID=$(aws sts get-caller-identity --query Account --output text)
echo -e "${GREEN}Account ID: $ACCOUNT_ID${NC}"

# Check if cluster exists, create if not
echo -e "${YELLOW}Checking if ECS cluster exists...${NC}"
aws ecs describe-clusters --clusters "$CLUSTER_NAME" --region "$AWS_REGION" >/dev/null 2>&1 || \
{
    echo -e "${YELLOW}Creating ECS cluster: $CLUSTER_NAME${NC}"
    aws ecs create-cluster --cluster-name "$CLUSTER_NAME" --region "$AWS_REGION"
}

echo -e "${GREEN}Cluster ready: $CLUSTER_NAME${NC}"

# Ask about load balancer
read -p "Do you need a load balancer for this service? (y/n): " NEED_LB

if [ "$NEED_LB" == "y" ] || [ "$NEED_LB" == "Y" ]; then
    echo -e "${YELLOW}Creating Application Load Balancer and Target Group...${NC}"
    
    # Create ALB
    ALB_NAME="mini-java-app-alb"
    echo -e "${YELLOW}Creating Application Load Balancer: $ALB_NAME${NC}"
    ALB_ARN=$(aws elbv2 create-load-balancer \
        --name "$ALB_NAME" \
        --subnets "$SUBNET_1" "$SUBNET_2" \
        --security-groups "$SECURITY_GROUP" \
        --scheme internet-facing \
        --type application \
        --ip-address-type ipv4 \
        --region "$AWS_REGION" \
        --query 'LoadBalancers[0].LoadBalancerArn' \
        --output text 2>/dev/null || aws elbv2 describe-load-balancers --names "$ALB_NAME" --region "$AWS_REGION" --query 'LoadBalancers[0].LoadBalancerArn' --output text)
    
    echo -e "${GREEN}ALB ARN: $ALB_ARN${NC}"
    
    # Create Target Group
    TG_NAME="mini-java-app-tg"
    echo -e "${YELLOW}Creating Target Group: $TG_NAME${NC}"
    TARGET_GROUP_ARN=$(aws elbv2 create-target-group \
        --name "$TG_NAME" \
        --protocol HTTP \
        --port 8080 \
        --vpc-id "$VPC_ID" \
        --target-type ip \
        --health-check-enabled \
        --health-check-path "/health" \
        --health-check-interval-seconds 30 \
        --health-check-timeout-seconds 5 \
        --healthy-threshold-count 2 \
        --unhealthy-threshold-count 3 \
        --region "$AWS_REGION" \
        --query 'TargetGroups[0].TargetGroupArn' \
        --output text 2>/dev/null || aws elbv2 describe-target-groups --names "$TG_NAME" --region "$AWS_REGION" --query 'TargetGroups[0].TargetGroupArn' --output text)
    
    echo -e "${GREEN}Target Group ARN: $TARGET_GROUP_ARN${NC}"
    
    # Create Listener
    echo -e "${YELLOW}Creating ALB Listener...${NC}"
    aws elbv2 create-listener \
        --load-balancer-arn "$ALB_ARN" \
        --protocol HTTP \
        --port 80 \
        --default-actions Type=forward,TargetGroupArn="$TARGET_GROUP_ARN" \
        --region "$AWS_REGION" >/dev/null 2>&1 || echo -e "${YELLOW}Listener may already exist${NC}"
    
    # Add load balancer configuration to service definition
    LOAD_BALANCER_CONFIG=",\"loadBalancers\": [{\"targetGroupArn\": \"$TARGET_GROUP_ARN\", \"containerName\": \"mini-java-app\", \"containerPort\": 8080}], \"healthCheckGracePeriodSeconds\": 300"
else
    LOAD_BALANCER_CONFIG=""
fi

# Create CloudWatch Log Group
echo -e "${YELLOW}Creating CloudWatch Log Group...${NC}"
aws logs create-log-group --log-group-name "/ecs/mini-java-app" --region "$AWS_REGION" 2>/dev/null || echo -e "${YELLOW}Log group already exists${NC}"

# Replace placeholders in task definition
echo -e "${YELLOW}Preparing task definition...${NC}"
cp ecs/task-definition.json /tmp/task-definition.json
sed -i "s|{{IMAGE_URI}}|$IMAGE_URI|g" /tmp/task-definition.json
sed -i "s|{{AWS_REGION}}|$AWS_REGION|g" /tmp/task-definition.json
sed -i "s|{{ACCOUNT_ID}}|$ACCOUNT_ID|g" /tmp/task-definition.json

# Register task definition
echo -e "${YELLOW}Registering task definition...${NC}"
TASK_DEF_ARN=$(aws ecs register-task-definition \
    --cli-input-json file:///tmp/task-definition.json \
    --region "$AWS_REGION" \
    --query 'taskDefinition.taskDefinitionArn' \
    --output text)

echo -e "${GREEN}Task definition registered: $TASK_DEF_ARN${NC}"

# Prepare service definition
echo -e "${YELLOW}Preparing service definition...${NC}"
cp ecs/service-definition.json /tmp/service-definition.json
sed -i "s|{{CLUSTER_NAME}}|$CLUSTER_NAME|g" /tmp/service-definition.json
sed -i "s|{{SUBNET_1}}|$SUBNET_1|g" /tmp/service-definition.json
sed -i "s|{{SUBNET_2}}|$SUBNET_2|g" /tmp/service-definition.json
sed -i "s|{{SECURITY_GROUP}}|$SECURITY_GROUP|g" /tmp/service-definition.json

# Add load balancer config if needed
if [ -n "$LOAD_BALANCER_CONFIG" ]; then
    sed -i "s|\"desiredCount\": 2|\"desiredCount\": 2$LOAD_BALANCER_CONFIG|g" /tmp/service-definition.json
fi

# Check if service exists
echo -e "${YELLOW}Checking if service exists...${NC}"
SERVICE_EXISTS=$(aws ecs describe-services \
    --cluster "$CLUSTER_NAME" \
    --services "mini-java-app-service" \
    --region "$AWS_REGION" \
    --query 'services[0].serviceName' \
    --output text 2>/dev/null)

if [ "$SERVICE_EXISTS" == "mini-java-app-service" ]; then
    echo -e "${YELLOW}Service exists. Updating service...${NC}"
    aws ecs update-service \
        --cluster "$CLUSTER_NAME" \
        --service "mini-java-app-service" \
        --task-definition "$TASK_DEF_ARN" \
        --region "$AWS_REGION" \
        --force-new-deployment
else
    echo -e "${YELLOW}Creating new service...${NC}"
    aws ecs create-service \
        --cli-input-json file:///tmp/service-definition.json \
        --region "$AWS_REGION"
fi

# Wait for service stability
echo -e "${YELLOW}Waiting for service to become stable (this may take a few minutes)...${NC}"
aws ecs wait services-stable \
    --cluster "$CLUSTER_NAME" \
    --services "mini-java-app-service" \
    --region "$AWS_REGION"

echo -e "${GREEN}Service is stable!${NC}"

# Get service details
echo ""
echo -e "${GREEN}=== Deployment Summary ===${NC}"
aws ecs describe-services \
    --cluster "$CLUSTER_NAME" \
    --services "mini-java-app-service" \
    --region "$AWS_REGION" \
    --query 'services[0].[serviceName,status,runningCount,desiredCount]' \
    --output table

if [ -n "$ALB_ARN" ]; then
    ALB_DNS=$(aws elbv2 describe-load-balancers \
        --load-balancer-arns "$ALB_ARN" \
        --region "$AWS_REGION" \
        --query 'LoadBalancers[0].DNSName' \
        --output text)
    echo -e "${GREEN}Application URL: http://$ALB_DNS${NC}"
fi

echo -e "${GREEN}CloudWatch Logs: /ecs/mini-java-app${NC}"
echo ""
echo -e "${GREEN}Deployment completed successfully!${NC}"
