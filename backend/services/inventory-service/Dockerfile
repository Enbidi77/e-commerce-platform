# syntax=docker/dockerfile:1
FROM eclipse-temurin:21-jdk-jammy AS builder
WORKDIR /workspace

COPY mvnw mvnw
COPY .mvn .mvn
COPY pom.xml pom.xml
COPY shared shared
COPY services/inventory-service services/inventory-service

RUN chmod +x mvnw \
    && ./mvnw -B -N install -DskipTests \
    && ./mvnw -B -f shared/common-observability/pom.xml install -DskipTests \
    && ./mvnw -B -f shared/common-security/pom.xml install -DskipTests \
    && ./mvnw -B -f shared/common-messaging/pom.xml install -DskipTests \
    && ./mvnw -B -f shared/common-security-test/pom.xml install -DskipTests \
    && ./mvnw -B -f services/inventory-service/pom.xml package -DskipTests

FROM eclipse-temurin:21-jre-jammy AS runtime
RUN groupadd --system appgroup && useradd --system --gid appgroup appuser
WORKDIR /app

COPY --from=builder /workspace/services/inventory-service/target/inventory-service-*.jar /app/app.jar
RUN chown -R appuser:appgroup /app

USER appuser
EXPOSE 8083

ENTRYPOINT ["java", "-XX:+UseContainerSupport", "-XX:MaxRAMPercentage=75.0", "-jar", "/app/app.jar"]
