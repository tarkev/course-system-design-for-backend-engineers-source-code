FROM maven:3.10.2-eclipse-temurin-21 AS build
WORKDIR /src
COPY pom.xml .
COPY src ./src
RUN --mount=type=cache,target=/root/.m2 mvn -q -DskipTests package

FROM eclipse-temurin:21.0.13.1_2-jre
COPY --from=build /src/target/postgres-locking-1.0.0.jar /app.jar
ENTRYPOINT ["java", "-jar", "/app.jar"]
