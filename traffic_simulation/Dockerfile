# Multi-stage build for Java 17 Maven simulation backend
FROM maven:3.9-eclipse-temurin-17-alpine AS build
WORKDIR /app

# Copy parent and module configurations
COPY pom.xml .
COPY traffic-core ./traffic-core
COPY traffic-api ./traffic-api
COPY traffic-desktop/pom.xml ./traffic-desktop/pom.xml

# Package headless core and API shaded uber-jar
RUN mvn clean package -pl traffic-core,traffic-api -am -DskipTests

# Runtime stage
FROM eclipse-temurin:17-jre-alpine
WORKDIR /app
COPY --from=build /app/traffic-api/target/traffic-api-1.0.0-SNAPSHOT.jar app.jar

ENV PORT=7070
EXPOSE 7070

ENTRYPOINT ["java", "-jar", "app.jar"]

