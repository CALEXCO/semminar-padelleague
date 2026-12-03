FROM docker.io/library/eclipse-temurin:21.0.11_10-jdk-alpine AS build
WORKDIR /build
COPY .mvn .mvn
COPY mvnw pom.xml ./
RUN ./mvnw -B -q dependency:go-offline
COPY src src
# Tests need a database container, so they run before the image build.
RUN ./mvnw -B -q package -DskipTests

FROM docker.io/library/eclipse-temurin:21.0.11_10-jre-alpine
WORKDIR /app
COPY --from=build /build/target/quarkus-app/ ./
USER 10001:10001
EXPOSE 8080
# The heap follows the container's memory limit.
ENV JAVA_TOOL_OPTIONS="-XX:MaxRAMPercentage=50 -XX:+UseSerialGC"
ENTRYPOINT ["java", "-jar", "quarkus-run.jar"]
