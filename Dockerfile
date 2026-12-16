# --- Build stage: compile and package the Spring Boot jar ---
FROM eclipse-temurin:25-jdk AS build
WORKDIR /app
COPY gradlew settings.gradle.kts build.gradle.kts ./
COPY gradle gradle
# Download dependencies in their own layer so code changes don't re-download them.
RUN ./gradlew --no-daemon dependencies > /dev/null
COPY src src
RUN ./gradlew --no-daemon bootJar

# --- Run stage: only the JRE and the jar, running as a non-root user ---
FROM eclipse-temurin:25-jre
WORKDIR /app
RUN useradd --system --uid 1001 tasklane
COPY --from=build /app/build/libs/*.jar app.jar
USER tasklane
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]
