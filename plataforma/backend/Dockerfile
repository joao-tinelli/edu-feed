# syntax=docker/dockerfile:1
FROM eclipse-temurin:21-jdk-alpine AS build
WORKDIR /workspace

COPY .mvn .mvn
COPY mvnw pom.xml ./
RUN ./mvnw -B -q dependency:go-offline

COPY src src
RUN ./mvnw -B -q package -DskipTests

FROM eclipse-temurin:21-jre-alpine
RUN apk add --no-cache wget && addgroup -S edufeed && adduser -S edufeed -G edufeed
WORKDIR /app

RUN mkdir -p /data/imagens && chown -R edufeed:edufeed /data/imagens /app
COPY --from=build /workspace/target/edufeed.jar /app/app.jar

USER edufeed
EXPOSE 8080

ENTRYPOINT ["java", "-jar", "/app/app.jar"]
