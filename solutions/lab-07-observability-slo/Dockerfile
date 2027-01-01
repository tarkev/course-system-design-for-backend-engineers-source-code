FROM maven:3.10.2-eclipse-temurin-21 AS build
WORKDIR /src
COPY pom.xml .
COPY src ./src
RUN --mount=type=cache,target=/root/.m2 mvn -q -DskipTests package \
 && mvn -q dependency:copy -Dartifact=io.opentelemetry.javaagent:opentelemetry-javaagent:2.34.0 \
        -DoutputDirectory=/src/agent -Dmdep.stripVersion=true

FROM eclipse-temurin:21.0.13.1_2-jre
COPY --from=build /src/target/checkout-1.0.0.jar /app.jar
COPY --from=build /src/agent/opentelemetry-javaagent.jar /otel/opentelemetry-javaagent.jar
ENTRYPOINT ["java", "-javaagent:/otel/opentelemetry-javaagent.jar", "-jar", "/app.jar"]
