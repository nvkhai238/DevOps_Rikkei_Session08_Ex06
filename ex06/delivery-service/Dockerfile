# Stage 1: build the jar with the JDK and Gradle wrapper
FROM eclipse-temurin:17-jdk-alpine AS builder
WORKDIR /app
# Wrapper and build scripts first so the dependency layer is cached between builds
COPY gradlew settings.gradle build.gradle ./
COPY gradle gradle
RUN chmod +x gradlew && ./gradlew --no-daemon dependencies > /dev/null
COPY src src
RUN ./gradlew --no-daemon bootJar

# Stage 2: run on the JRE only, as a non-root user
FROM eclipse-temurin:17-jre-alpine
WORKDIR /app
RUN addgroup -S app && adduser -S app -G app
COPY --from=builder /app/build/libs/*.jar app.jar
USER app
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]
