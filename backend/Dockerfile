FROM maven:3.9.11-eclipse-temurin-21 AS build
WORKDIR /workspace
COPY pom.xml .
RUN mvn -q -DskipTests dependency:go-offline
COPY src ./src
RUN mvn -q -DskipTests package

FROM eclipse-temurin:21-jre
WORKDIR /app
RUN useradd --system --uid 10001 moment
COPY --from=build /workspace/target/moment-backend-*.jar app.jar
USER moment
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
