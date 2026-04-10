# Cloud-Native Multi-stage Dockerfile for AWS ECS/EKS deployment
FROM maven:3.9-eclipse-temurin-11 AS build

# Set working directory
WORKDIR /app

# Copy pom.xml and download dependencies (cached layer)
COPY pom.xml .
RUN mvn dependency:go-offline -B

# Copy source code
COPY src ./src

# Build the application
RUN mvn clean package -DskipTests

# Runtime stage - use minimal JRE image
FROM eclipse-temurin:11-jre-alpine

# Add non-root user for security
RUN addgroup -S appgroup && adduser -S appuser -G appgroup

# Set working directory
WORKDIR /app

# Copy JAR from build stage
COPY --from=build /app/target/*.jar app.jar

# Create directories for cloud-native file operations
RUN mkdir -p /app/config /app/logs /app/uploads /tmp/mini-app && \
    chown -R appuser:appgroup /app /tmp/mini-app

# Switch to non-root user
USER appuser

# Expose port (configurable via SERVER_PORT environment variable)
EXPOSE 8080

# Health check for AWS ECS/ELB
HEALTHCHECK --interval=30s --timeout=3s --start-period=40s --retries=3 \
  CMD wget --quiet --tries=1 --spider http://localhost:${SERVER_PORT:-8080}/health || exit 1

# Set JVM options for containerized environment
ENV JAVA_OPTS="-XX:+UseContainerSupport -XX:MaxRAMPercentage=75.0 -XX:+UseG1GC -XX:+PrintFlagsFinal"

# Run the application
ENTRYPOINT ["sh", "-c", "java $JAVA_OPTS -jar app.jar"]
