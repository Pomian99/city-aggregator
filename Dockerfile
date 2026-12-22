# One Dockerfile for all four services: the module to build comes in as SERVICE.
# docker compose passes it (see docker-compose.yml); by hand:
#   docker build --build-arg SERVICE=city-service -t city-service .

# --- 1. Build the jar of one module. Tests run in Maven (./mvnw verify), not in the image build.
FROM eclipse-temurin:21-jdk AS build
ARG SERVICE
WORKDIR /src
# Maven needs the poms of all modules to read the project, but only the sources of the one it
# builds. So a change in city-service does not rebuild the other images.
COPY mvnw pom.xml ./
COPY .mvn .mvn
COPY gateway-service/pom.xml gateway-service/
COPY city-service/pom.xml city-service/
COPY weather-service/pom.xml weather-service/
COPY info-service/pom.xml info-service/
COPY ${SERVICE}/src ${SERVICE}/src
# The cache mount keeps ~/.m2 between builds: the four images download dependencies only once
RUN --mount=type=cache,target=/root/.m2 \
    chmod +x mvnw && ./mvnw -B -ntp -pl ${SERVICE} -am package -DskipTests

# --- 2. Run it on a JRE-only image, as a regular user instead of root
FROM eclipse-temurin:21-jre
ARG SERVICE
RUN groupadd --system app && useradd --system --gid app app
WORKDIR /app
COPY --from=build /src/${SERVICE}/target/${SERVICE}-*.jar app.jar
USER app
# The heap follows the container's memory limit instead of the host's memory
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75", "-jar", "app.jar"]
