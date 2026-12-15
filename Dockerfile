# The musl leg: the same plain class path on Alpine.
#   docker build -t runtime-agent-fixture .
#   docker run --rm -p 8080:8080 \
#     -e FLUIDATTACKS_AGENT_ROOT=<nickname> \
#     -e FLUIDATTACKS_AGENT_TOKEN_FILE=/run/secrets/agent \
#     -v "$PWD/.runtime/token:/run/secrets/agent:ro" runtime-agent-fixture
FROM maven:3-eclipse-temurin-17 AS build
WORKDIR /src
COPY . .
RUN mvn -q -B package \
  && mvn -q -B dependency:copy \
    -Dartifact=com.fluidattacks:fluidattacks-agent:1.0.0 -DoutputDirectory=/out \
  && mvn -q -B dependency:copy \
    -Dartifact=commons-collections:commons-collections:3.2.1 -DoutputDirectory=/out/extra \
  && cp app/target/app.jar /out/ && cp -r app/target/lib /out/lib

FROM eclipse-temurin:17-jre-alpine
WORKDIR /app
COPY --from=build /out/ ./
ENV FLUIDATTACKS_AGENT_WORKLOAD=fixture-alpine BIND=0.0.0.0
EXPOSE 8080
ENTRYPOINT ["java", "-javaagent:/app/fluidattacks-agent-1.0.0.jar", \
  "-cp", "/app/app.jar:/app/lib/*:/app/extra/*", "fixture.Main"]
