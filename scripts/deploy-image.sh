#!/bin/bash

# Deploy to AWS ECS Fargate Script for Mini Java Application
# This script deploys the Docker image to AWS ECS Fargate

set -e
set -o pipefail

# Colors for output
RED='\033[0;31m'
GREEN='\033[0;32m'
YELLOW='\033[1;33m'
NC='\033[0m' # No Color

echo -e "${GREEN}========================================${NC}"
echo -e "${GREEN}Mini Java App - ECS Fargate Deployment${NC}"
echo -e "${GREEN}========================================${NC}"
echo ""

# Project configuration
PROJECT_NAME="mini-java-app"
TASK_FAMILY="mini-java-app-task"
SERVICE_NAME="mini-java-app-service"

# Prompt for AWS configuration
echo -e "${YELLOW}AWS Configuration${NC}"
read -p "Enter AWS Region (e.g., us-east-1): " AWS_REGION
read -p "Enter ECS Cluster Name: " CLUSTER_NAME

# Get AWS Account ID
echo ""
echo -e "${GREEN}Retrieving AWS Account ID...${NC}"
ACCOUNT_ID=$(aws sts get-caller-identity --query Account --output text)
echo -e "${GREEN}Account ID: $ACCOUNT_ID${NC}"

# Check if cluster exists, create if it doesn't
echo ""
echo -e "${GREEN}Checking if ECS cluster exists...${NC}"
aws ecs describe-clusters --clusters "$CLUSTER_NAME" --region "$AWS_REGION" >/dev/null 2>&1 || {
    echo -e "${YELLOW}Cluster does not exist. Creating ECS cluster...${NC}"
    aws ecs create-cluster --cluster-name "$CLUSTER_NAME" --region "$AWS_REGION"
    echo -e "${GREEN}ECS cluster created successfully!${NC}"
}

# Prompt for network configuration
echo ""
echo -e "${YELLOW}Network Configuration${NC}"
read -p "Enter VPC ID: " VPC_ID
read -p "Enter Subnet IDs (comma-separated, at least 2): " SUBNETS_INPUT
read -p "Enter Security Group ID: " SECURITY_GROUP

# Parse subnets
IFS=',' read -ra SUBNETS <<< "$SUBNETS_INPUT"
SUBNET_1=$(echo "${SUBNETS[0]}" | xargs)
SUBNET_2=$(echo "${SUBNETS[1]}" | xargs)

# Prompt for image URI
echo ""
echo -e "${YELLOW}Container Image Configuration${NC}"
read -p "Enter ECR Image URI (e.g., 123456789.dkr.ecr.us-east-1.amazonaws.com/mini-java-app:latest): " IMAGE_URI

# Load balancer configuration
echo ""
read -p "Do you need a load balancer for this service? (y/n): " NEED_LB

if [[ "$NEED_LB" =~ ^[Yy]$ ]]; then
    echo ""
    echo -e "${GREEN}Creating Application Load Balancer and Target Group...${NC}"
    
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
        --output text 2>/dev/null || echo "")
    
    if [ -z "$ALB_ARN" ]; then
        echo -e "${YELLOW}Load balancer may already exist. Retrieving existing ALB...${NC}"
        ALB_ARN=$(aws elbv2 describe-load-balancers \
            --names "$ALB_NAME" \
            --region "$AWS_REGION" \
            --query 'LoadBalancers[0].LoadBalancerArn' \
            --output text 2>/dev/null || echo "")
    fi
    
    if [ -n "$ALB_ARN" ]; then
        echo -e "${GREEN}ALB ARN: $ALB_ARN${NC}"
        
        # Get ALB DNS name
        ALB_DNS=$(aws elbv2 describe-load-balancers \
            --load-balancer-arns "$ALB_ARN" \
            --region "$AWS_REGION" \
            --query 'LoadBalancers[0].DNSName' \
            --output text)
        echo -e "${GREEN}ALB DNS: $ALB_DNS${NC}"
    fi
    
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
        --health-check-protocol HTTP \
        --health-check-path "/" \
        --health-check-interval-seconds 30 \
        --health-check-timeout-seconds 5 \
        --healthy-threshold-count 2 \
        --unhealthy-threshold-count 3 \
        --region "$AWS_REGION" \
        --query 'TargetGroups[0].TargetGroupArn' \
        --output text 2>/dev/null || echo "")
    
    if [ -z "$TARGET_GROUP_ARN" ]; then
        echo -e "${YELLOW}Target group may already exist. Retrieving existing target group...${NC}"
        TARGET_GROUP_ARN=$(aws elbv2 describe-target-groups \
            --names "$TG_NAME" \
            --region "$AWS_REGION" \
            --query 'TargetGroups[0].TargetGroupArn' \
            --output text 2>/dev/null || echo "")
    fi
    
    if [ -n "$TARGET_GROUP_ARN" ]; then
        echo -e "${GREEN}Target Group ARN: $TARGET_GROUP_ARN${NC}"
    else
        echo -e "${RED}Failed to create or retrieve target group!${NC}"
        exit 1
    fi
    
    # Create listener if ALB exists
    if [ -n "$ALB_ARN" ]; then
        echo -e "${YELLOW}Creating ALB Listener...${NC}"
        aws elbv2 create-listener \
            --load-balancer-arn "$ALB_ARN" \
            --protocol HTTP \
            --port 80 \
            --default-actions Type=forward,TargetGroupArn="$TARGET_GROUP_ARN" \
            --region "$AWS_REGION" >/dev/null 2>&1 || echo -e "${YELLOW}Listener may already exist${NC}"
        echo -e "${GREEN}Listener configured${NC}"
    fi
    
    USE_LOAD_BALANCER=true
else
    echo -e "${YELLOW}Skipping load balancer configuration${NC}"
    USE_LOAD_BALANCER=false
fi

# Create CloudWatch log group
echo ""
echo -e "${GREEN}Creating CloudWatch log group...${NC}"
aws logs create-log-group --log-group-name "/ecs/mini-java-app" --region "$AWS_REGION" 2>/dev/null || echo -e "${YELLOW}Log group may already exist${NC}"

# Prepare task definition
echo ""
echo -e "${GREEN}Preparing task definition...${NC}"
cp ecs/task-definition.json ecs/task-definition-temp.json

# Replace placeholders in task definition
sed -i "s|{{IMAGE_URI}}|$IMAGE_URI|g" ecs/task-definition-temp.json
sed -i "s|{{AWS_REGION}}|$AWS_REGION|g" ecs/task-definition-temp.json
sed -i "s|{{ACCOUNT_ID}}|$ACCOUNT_ID|g" ecs/task-definition-temp.json

# Register task definition
echo -e "${GREEN}Registering task definition...${NC}"
TASK_DEF_ARN=$(aws ecs register-task-definition \
    --cli-input-json file://ecs/task-definition-temp.json \
    --region "$AWS_REGION" \
    --query 'taskDefinition.taskDefinitionArn' \
    --output text)

if [ -z "$TASK_DEF_ARN" ]; then
    echo -e "${RED}Failed to register task definition!${NC}"
    rm -f ecs/task-definition-temp.json
    exit 1
fi

echo -e "${GREEN}Task definition registered: $TASK_DEF_ARN${NC}"

# Clean up temporary file
rm -f ecs/task-definition-temp.json

# Prepare service definition
echo ""
echo -e "${GREEN}Preparing service definition...${NC}"
cp ecs/service-definition.json ecs/service-definition-temp.json

# Replace placeholders in service definition
sed -i "s|{{CLUSTER_NAME}}|$CLUSTER_NAME|g" ecs/service-definition-temp.json
sed -i "s|{{SUBNET_1}}|$SUBNET_1|g" ecs/service-definition-temp.json
sed -i "s|{{SUBNET_2}}|$SUBNET_2|g" ecs/service-definition-temp.json
sed -i "s|{{SECURITY_GROUP}}|$SECURITY_GROUP|g" ecs/service-definition-temp.json

if [ "$USE_LOAD_BALANCER" = true ]; then
    sed -i "s|{{TARGET_GROUP_ARN}}|$TARGET_GROUP_ARN|g" ecs/service-definition-temp.json
else
    # Remove loadBalancers section if not using load balancer
    python3 -c "
import json
with open('ecs/service-definition-temp.json', 'r') as f:
    data = json.load(f)
data.pop('loadBalancers', None)
data.pop('healthCheckGracePeriodSeconds', None)
with open('ecs/service-definition-temp.json', 'w') as f:
    json.dump(data, f, indent=2)
" 2>/dev/null || {
    # Fallback if python3 is not available
    sed -i '/"loadBalancers":/,/],/d' ecs/service-definition-temp.json
    sed -i '/"healthCheckGracePeriodSeconds":/d' ecs/service-definition-temp.json
}
fi

# Check if service exists
echo ""
echo -e "${GREEN}Checking if service exists...${NC}"
EXISTING_SERVICE=$(aws ecs describe-services \
    --cluster "$CLUSTER_NAME" \
    --services "$SERVICE_NAME" \
    --region "$AWS_REGION" \
    --query 'services[?status==`ACTIVE`].serviceName' \
    --output text 2>/dev/null || echo "")

if [ -z "$EXISTING_SERVICE" ] || [ "$EXISTING_SERVICE" = "None" ]; then
    # Create new service
    echo -e "${GREEN}Creating new ECS service...${NC}"
    aws ecs create-service \
        --cli-input-json file://ecs/service-definition-temp.json \
        --region "$AWS_REGION" >/dev/null
    
    if [ $? -ne 0 ]; then
        echo -e "${RED}Failed to create service!${NC}"
        rm -f ecs/service-definition-temp.json
        exit 1
    fi
    
    echo -e "${GREEN}Service created successfully!${NC}"
else
    # Update existing service
    echo -e "${GREEN}Updating existing ECS service...${NC}"
    aws ecs update-service \
        --cluster "$CLUSTER_NAME" \
        --service "$SERVICE_NAME" \
        --task-definition "$TASK_DEF_ARN" \
        --desired-count 2 \
        --region "$AWS_REGION" >/dev/null
    
    if [ $? -ne 0 ]; then
        echo -e "${RED}Failed to update service!${NC}"
        rm -f ecs/service-definition-temp.json
        exit 1
    fi
    
    echo -e "${GREEN}Service updated successfully!${NC}"
fi

# Clean up temporary file
rm -f ecs/service-definition-temp.json

# Wait for service to stabilize
echo ""
echo -e "${GREEN}Waiting for service to stabilize (this may take a few minutes)...${NC}"
aws ecs wait services-stable \
    --cluster "$CLUSTER_NAME" \
    --services "$SERVICE_NAME" \
    --region "$AWS_REGION"

if [ $? -eq 0 ]; then
    echo -e "${GREEN}Service is stable!${NC}"
else
    echo -e "${YELLOW}Service stabilization timed out. Check ECS console for status.${NC}"
fi

# Verify deployment
echo ""
echo -e "${GREEN}Verifying deployment...${NC}"
RUNNING_COUNT=$(aws ecs describe-services \
    --cluster "$CLUSTER_NAME" \
    --services "$SERVICE_NAME" \
    --region "$AWS_REGION" \
    --query 'services[0].runningCount' \
    --output text)

echo -e "${GREEN}Running tasks: $RUNNING_COUNT${NC}"

# Display summary
echo ""
echo -e "${GREEN}========================================${NC}"
echo -e "${GREEN}Deployment Completed Successfully!${NC}"
echo -e "${GREEN}========================================${NC}"
echo ""
echo -e "${YELLOW}Deployment Summary:${NC}"
echo "  Cluster: $CLUSTER_NAME"
echo "  Service: $SERVICE_NAME"
echo "  Task Definition: $TASK_DEF_ARN"
echo "  Running Tasks: $RUNNING_COUNT"
echo "  Region: $AWS_REGION"
echo ""

if [ "$USE_LOAD_BALANCER" = true ] && [ -n "$ALB_DNS" ]; then
    echo -e "${YELLOW}Application URL:${NC}"
    echo "  http://$ALB_DNS"
    echo ""
fi

echo -e "${YELLOW}CloudWatch Logs:${NC}"
echo "  Log Group: /ecs/mini-java-app"
echo "  Region: $AWS_REGION"
echo ""
echo -e "${GREEN}View logs with:${NC}"
echo "  aws logs tail /ecs/mini-java-app --follow --region $AWS_REGION"
echo ""
