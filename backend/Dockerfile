# ---- Build stage ----
FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /app

# Copy pom.xml first and resolve dependencies before copying source, so
# Docker's layer cache is only invalidated by a pom.xml change — not by
# every source-file edit — meaning most rebuilds skip re-downloading
# the entire dependency tree.
COPY pom.xml .
RUN mvn dependency:go-offline -B

COPY src ./src
RUN mvn clean package -DskipTests -B

# ---- Runtime stage ----
FROM eclipse-temurin:21-jre-jammy
WORKDIR /app

# Run as a non-root user — no reason the JVM needs root inside the
# container, and it costs nothing to avoid it.
RUN groupadd -r spring && useradd -r -g spring spring \
    && mkdir -p /app/uploads/resumes \
    && chown -R spring:spring /app

COPY --from=build /app/target/*.jar app.jar
RUN chown spring:spring app.jar

USER spring
EXPOSE 8080

ENTRYPOINT ["java", "-jar", "app.jar"]
