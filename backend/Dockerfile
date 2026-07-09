FROM ${DOCKER_REGISTRY:-docker.io}/maven:3.9-eclipse-temurin-17 AS builder

WORKDIR /app

COPY pom.xml .

RUN mvn dependency:go-offline -Dmaven.repo.local=/root/.m2/repository

COPY src /app/src

RUN mvn clean package -DskipTests -Dmaven.repo.local=/root/.m2/repository

FROM ${DOCKER_REGISTRY:-docker.io}/openjdk:17-jdk-slim

WORKDIR /app

COPY --from=builder /app/target/gov-hall-device-1.0.0.jar app.jar

EXPOSE 8130

ENTRYPOINT ["java", "-jar", "app.jar"]