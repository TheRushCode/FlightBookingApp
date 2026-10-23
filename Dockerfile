# =========================================================================
# AeroLux Flight Booking Application — Production Dockerfile
# Multi-stage build for Render & Containerized Deployments
# =========================================================================

# -------------------------------------------------------------------------
# Stage 1: Build Java Backend Bytecode
# -------------------------------------------------------------------------
FROM eclipse-temurin:21-jdk-alpine AS builder

WORKDIR /build

# Copy Java backend source files needed for standalone HTTP & REST server
COPY backend/src/main/java/com/aerolux/model/ backend/src/main/java/com/aerolux/model/
COPY backend/src/main/java/com/aerolux/service/ backend/src/main/java/com/aerolux/service/
COPY backend/src/main/java/com/aerolux/server/ backend/src/main/java/com/aerolux/server/

# Compile classes into 'out' directory with UTF-8 encoding
RUN mkdir -p out && \
    javac -encoding UTF-8 -d out \
    backend/src/main/java/com/aerolux/model/*.java \
    backend/src/main/java/com/aerolux/service/*.java \
    backend/src/main/java/com/aerolux/server/*.java

# -------------------------------------------------------------------------
# Stage 2: Minimal Production Runtime
# -------------------------------------------------------------------------
FROM eclipse-temurin:21-jre-alpine

WORKDIR /app

# Copy compiled classes from the builder stage
COPY --from=builder /build/out /app/

# Copy frontend static assets (HTML, CSS, JavaScript)
COPY frontend /app/frontend

# Default fallback port (Render automatically overrides this with $PORT)
ENV PORT=8080

# Document the default port
EXPOSE 8080

# Launch AeroLux Standalone Web & REST Server
# The server reads $PORT, binds to 0.0.0.0, and serves both API and frontend
CMD ["java", "-cp", ".", "com.aerolux.server.AeroLuxHttpServer"]
