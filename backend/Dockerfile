# syntax=docker/dockerfile:1

# ---- Stage 1: build the Spring Boot jar ------------------------------------
FROM eclipse-temurin:21-jdk AS build
WORKDIR /workspace

# Copy the build definition first so the dependency layer is cached
# and only re-downloaded when pom.xml changes.
COPY .mvn/ .mvn/
COPY mvnw pom.xml ./
RUN chmod +x mvnw && ./mvnw -B -ntp dependency:go-offline

COPY src/ src/
# Tests already run in CI (GitHub Actions); the image build only packages.
RUN ./mvnw -B -ntp package -DskipTests

# ---- Stage 2: small runtime image (JRE only, non-root) ---------------------
FROM eclipse-temurin:21-jre
WORKDIR /app

RUN groupadd --system gridpulse && useradd --system --gid gridpulse --no-create-home gridpulse

COPY --from=build /workspace/target/gridpulse-api-*.jar app.jar

USER gridpulse
EXPOSE 8081

# Size the heap from the container's memory limit instead of the host's.
ENV JAVA_TOOL_OPTIONS="-XX:MaxRAMPercentage=75"

ENTRYPOINT ["java", "-jar", "/app/app.jar"]
