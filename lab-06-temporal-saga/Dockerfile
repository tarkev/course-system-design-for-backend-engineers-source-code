FROM maven:3.10.2-eclipse-temurin-21 AS build
WORKDIR /src
COPY pom.xml .
COPY src ./src
RUN --mount=type=cache,target=/root/.m2 mvn -q -DskipTests package dependency:copy-dependencies -DincludeScope=runtime

FROM eclipse-temurin:21.0.13.1_2-jre
COPY --from=build /src/target/classes /app/classes
COPY --from=build /src/target/dependency /app/lib
ENTRYPOINT ["java", "-cp", "/app/classes:/app/lib/*"]
