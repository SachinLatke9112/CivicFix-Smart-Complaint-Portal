# ---- Stage 1: Build JAR with Maven + Java 21 ----
FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /app

# Copy pom.xml first to leverage Docker layer caching for dependencies
COPY pom.xml .
RUN mvn -B dependency:go-offline

# Copy source code and build the executable Spring Boot JAR
COPY src ./src
RUN mvn -B clean package -DskipTests

# ---- Stage 2: Lightweight Java 21 Runtime ----
FROM eclipse-temurin:21-jre
WORKDIR /app

# Ensure local upload folder exists inside container
RUN mkdir -p /app/uploads/complaints

COPY --from=build /app/target/*.jar app.jar

ENV PORT=8080
EXPOSE 8080

# Container-aware JVM memory limits so Spring Boot fits comfortably on 512 MB free tiers
ENTRYPOINT ["java", "-XX:+UseContainerSupport", "-XX:MaxRAMPercentage=70.0", "-Djava.security.egd=file:/dev/./urandom", "-jar", "app.jar"]
