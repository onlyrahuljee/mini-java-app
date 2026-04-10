# Build stage
FROM maven:3.9.4-eclipse-temurin-11 AS builder

WORKDIR /workspace

# Copy pom.xml first for dependency caching
COPY pom.xml .

# Download dependencies
RUN mvn dependency:go-offline -B

# Copy source code
COPY src ./src

# Build application
RUN mvn clean package -DskipTests -B

# Runtime stage
FROM eclipse-temurin:11-jre-alpine

# Create non-root user
RUN addgroup -S appgroup && adduser -S appuser -G appgroup

# Set working directory
WORKDIR /app

# Copy JAR from builder
COPY --from=builder /workspace/target/*.jar app.jar

# Copy application properties
COPY --from=builder /workspace/src/main/resources/application.properties /app/config/application.properties

# Create necessary directories
RUN mkdir -p /app/config /app/logs /data/uploads && \
    chown -R appuser:appgroup /app /data

# Switch to non-root user
USER appuser

# Set environment variables
ENV JAVA_OPTS="-Xmx512m -Xms256m -XX:+UseContainerSupport -XX:MaxRAMPercentage=75.0" \
    SERVER_PORT=8080 \
    CONFIG_PATH=/app/config/application.properties \
    LOG_DIR=/app/logs \
    UPLOAD_DIR=/data/uploads

# Expose application port
EXPOSE 8080

# Run application
ENTRYPOINT ["sh", "-c", "java $JAVA_OPTS -jar app.jar"]
