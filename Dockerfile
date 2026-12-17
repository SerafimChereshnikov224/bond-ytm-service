# syntax=docker/dockerfile:1

# ---------- Stage 1: build ----------
# Сборка приложения: Maven + JDK 21. В финальный образ этот stage не попадает.
FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /build

# Сначала только pom.xml — слой с зависимостями кэшируется, пока pom не меняется.
COPY pom.xml .
RUN mvn -B -ntp dependency:go-offline

COPY src ./src
RUN mvn -B -ntp clean package -DskipTests

# ---------- Stage 2: runtime ----------
# Только JRE и собранный jar, без исходников и Maven.
FROM eclipse-temurin:21-jre-alpine AS runtime

RUN addgroup -S app && adduser -S app -G app
WORKDIR /app

COPY --from=build /build/target/bond-ytm-service.jar app.jar

USER app

ENTRYPOINT ["java", "-jar", "/app/app.jar"]
