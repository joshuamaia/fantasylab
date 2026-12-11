# syntax=docker/dockerfile:1

# ---------- Build stage: compile and package with the Maven Wrapper ----------
FROM eclipse-temurin:25-jdk-alpine AS build
WORKDIR /workspace

# Optional extra root CAs (certs/*.crt) for networks where HTTPS is intercepted by an antivirus or proxy.
# They are trusted only in this build stage; the runtime image does not receive them.
COPY certs/ /tmp/extra-certs/
RUN for cert in /tmp/extra-certs/*.crt; do \
      [ -f "$cert" ] || continue; \
      cp "$cert" /usr/local/share/ca-certificates/; \
      keytool -importcert -noprompt -cacerts -storepass changeit -alias "extra-$(basename "$cert" .crt)" -file "$cert"; \
    done; update-ca-certificates >/dev/null 2>&1 || true

# Resolve dependencies first so this layer is cached between source changes.
COPY mvnw pom.xml ./
COPY .mvn .mvn
RUN chmod +x mvnw && ./mvnw -B -q dependency:go-offline

COPY src src
RUN ./mvnw -B -q package -DskipTests \
    && cp target/fantasylab-backend-*.jar /workspace/app.jar

# ---------- Runtime stage: slim JRE, non-root user ----------
FROM eclipse-temurin:25-jre-alpine
WORKDIR /app

RUN addgroup -S fantasylab && adduser -S fantasylab -G fantasylab
COPY --from=build /workspace/app.jar /app/app.jar
USER fantasylab

ENV JAVA_OPTS="-XX:MaxRAMPercentage=75 -XX:+UseG1GC"
EXPOSE 8080

HEALTHCHECK --interval=10s --timeout=5s --start-period=60s --retries=12 \
  CMD wget -qO- http://localhost:8080/actuator/health/readiness | grep -q '"UP"' || exit 1

ENTRYPOINT ["sh", "-c", "exec java $JAVA_OPTS -jar /app/app.jar"]
