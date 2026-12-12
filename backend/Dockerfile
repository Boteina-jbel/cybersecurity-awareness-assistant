# ==============================================================================
# Minimal Hardened Non-Root Runtime Image (JRE 21 Alpine)
# Pre-build JAR locally via: mvn -f backend/pom.xml -o package -DskipTests
# ==============================================================================
FROM eclipse-temurin:21-jre-alpine AS runtime
WORKDIR /app

RUN apk add --no-cache curl \
    && addgroup -S cybergroup \
    && adduser -S cyberuser -G cybergroup \
    && mkdir -p /app/uploads \
    && chown -R cyberuser:cybergroup /app

COPY target/cyber-assistant-backend-*.jar /app/app.jar
RUN chown cyberuser:cybergroup /app/app.jar

USER cyberuser
EXPOSE 8080

HEALTHCHECK --interval=30s --timeout=5s --start-period=45s --retries=3 \
  CMD curl -fsS http://localhost:8080/actuator/health || exit 1

ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75.0", "-jar", "/app/app.jar"]
