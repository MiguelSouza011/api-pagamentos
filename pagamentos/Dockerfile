# ==========================================
# STAGE 1 - BUILD
# ==========================================

FROM maven:3.9-eclipse-temurin-25 AS builder

WORKDIR /build

COPY pom.xml ./

RUN mvn -B dependency:go-offline

COPY src/ src/

RUN mvn -B clean package -DskipTests \
    && cp target/*.jar /build/application.jar

# ==========================================
# STAGE 2 - RUNTIME
# ==========================================

FROM amazoncorretto:25 AS runtime

WORKDIR /app

COPY --from=builder --chown=10001:10001 \
    /build/application.jar /app/application.jar

USER 10001:10001

ENV JAVA_TOOL_OPTIONS="-XX:MaxRAMPercentage=75.0"

ENTRYPOINT ["java", "-jar", "/app/application.jar"]