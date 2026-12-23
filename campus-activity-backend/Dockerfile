FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /build
COPY pom.xml .
RUN mvn -B -q dependency:go-offline
COPY src ./src
RUN mvn -B -q -DskipTests package

FROM eclipse-temurin:21-jre
WORKDIR /app
ENV SERVER_PORT=8080
ENV APP_UPLOAD_DIR=/app/uploads
COPY --from=build /build/target/campus-activity-backend-1.0.0.jar /app/app.jar
RUN mkdir -p /app/uploads/covers /app/uploads/avatars
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
