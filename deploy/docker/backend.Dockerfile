FROM maven:3.9.11-eclipse-temurin-25 AS build
WORKDIR /workspace
COPY backend/pom.xml .
COPY backend/src ./src
RUN mvn -q -DskipTests package

FROM eclipse-temurin:25-jre
WORKDIR /app
RUN useradd --system --create-home bigid
COPY --from=build /workspace/target/bigid-api.jar /app/app.jar
RUN mkdir -p /data/uploads && chown -R bigid:bigid /data /app
USER bigid
EXPOSE 8080
ENV UPLOAD_DIR=/data/uploads
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
