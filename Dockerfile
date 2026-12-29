FROM eclipse-temurin:21-jdk AS build
ARG SERVICE
WORKDIR /src
# Maven needs the poms of all modules, but only the sources of the one it builds
COPY mvnw pom.xml ./
COPY .mvn .mvn
COPY gateway-service/pom.xml gateway-service/
COPY city-service/pom.xml city-service/
COPY weather-service/pom.xml weather-service/
COPY info-service/pom.xml info-service/
COPY ${SERVICE}/src ${SERVICE}/src
RUN --mount=type=cache,target=/root/.m2 \
    chmod +x mvnw && ./mvnw -B -ntp -pl ${SERVICE} -am package -DskipTests

FROM eclipse-temurin:21-jre
ARG SERVICE
RUN groupadd --system app && useradd --system --gid app app
WORKDIR /app
COPY --from=build /src/${SERVICE}/target/${SERVICE}-*.jar app.jar
USER app
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75", "-jar", "app.jar"]
