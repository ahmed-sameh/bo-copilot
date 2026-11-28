# One Dockerfile for every service. docker-compose passes MODULE (e.g. request-service).
# Stage 1 builds the whole multi-module project once (Docker caches it for all services).
FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /workspace
COPY pom.xml .
COPY common-lib/pom.xml common-lib/
COPY discovery-server/pom.xml discovery-server/
COPY api-gateway/pom.xml api-gateway/
COPY auth-service/pom.xml auth-service/
COPY request-service/pom.xml request-service/
COPY audit-service/pom.xml audit-service/
COPY copilot-service/pom.xml copilot-service/
COPY knowledge-service/pom.xml knowledge-service/
RUN --mount=type=cache,target=/root/.m2 mvn -B -q dependency:go-offline -DskipTests || true
COPY . .
RUN --mount=type=cache,target=/root/.m2 mvn -B -q package -DskipTests

# Stage 2: small runtime image with only the chosen service's jar.
FROM eclipse-temurin:21-jre
ARG MODULE
WORKDIR /app
RUN apt-get update && apt-get install -y --no-install-recommends curl && rm -rf /var/lib/apt/lists/*
COPY --from=build /workspace/${MODULE}/target/${MODULE}-*.jar app.jar
ENV JAVA_OPTS="-XX:MaxRAMPercentage=75"
ENTRYPOINT ["sh", "-c", "java $JAVA_OPTS -jar /app/app.jar"]
