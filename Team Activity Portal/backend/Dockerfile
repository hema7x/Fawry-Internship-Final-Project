FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /app
COPY pom.xml .
RUN mvn -B -q dependency:go-offline
COPY src src
RUN mvn -B -q package -DskipTests

FROM eclipse-temurin:17-jre
WORKDIR /app
RUN useradd --system app && mkdir data && chown app data
COPY --from=build /app/target/*.jar app.jar
USER app
ENV JWT_SECRET_FILE=/app/data/jwt-secret
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]
