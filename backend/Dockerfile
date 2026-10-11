FROM eclipse-temurin:21.0.11_10-jdk-noble AS build

WORKDIR /workspace

COPY gradlew build.gradle settings.gradle ./
COPY gradle gradle

RUN chmod +x gradlew \
    && ./gradlew --no-daemon dependencies

COPY src src

RUN ./gradlew --no-daemon bootJar

FROM eclipse-temurin:21.0.11_10-jre-noble AS runtime

RUN groupadd --gid 10001 volsung \
    && useradd --uid 10001 --gid volsung --create-home --home-dir /app --shell /usr/sbin/nologin volsung

WORKDIR /app

USER volsung

EXPOSE 8080

ENTRYPOINT ["java", "-jar", "app.jar"]

# O CI fornece o JAR testado na mesma execução, sem recompilá-lo.
FROM runtime AS ci-runtime
COPY --chown=volsung:volsung .ci/*.jar app.jar

FROM runtime AS production
COPY --from=build --chown=volsung:volsung /workspace/build/libs/*.jar app.jar
