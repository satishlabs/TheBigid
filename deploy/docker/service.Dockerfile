FROM maven:3.9.11-eclipse-temurin-25 AS build
WORKDIR /workspace
ARG MODULE
COPY pom.xml .
COPY backend/pom.xml backend/pom.xml
COPY backend/common/pom.xml backend/common/pom.xml
COPY backend/identity-service/pom.xml backend/identity-service/pom.xml
COPY backend/content-service/pom.xml backend/content-service/pom.xml
COPY backend/social-service/pom.xml backend/social-service/pom.xml
COPY backend/notification-service/pom.xml backend/notification-service/pom.xml
COPY backend/gateway/pom.xml backend/gateway/pom.xml
COPY backend backend
RUN mvn -q -pl backend/${MODULE} -am -DskipTests package

FROM eclipse-temurin:25-jre
WORKDIR /app
ARG MODULE
ARG JAR
RUN apt-get update && apt-get install -y --no-install-recommends curl && rm -rf /var/lib/apt/lists/* && useradd --system --create-home bigid
COPY --from=build /workspace/backend/${MODULE}/target/${JAR}.jar /app/app.jar
RUN mkdir -p /data/uploads && chown -R bigid:bigid /data /app
USER bigid
EXPOSE 8080
ENV UPLOAD_DIR=/data/uploads
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
