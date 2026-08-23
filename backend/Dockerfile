FROM eclipse-temurin:21.0.11_10-jdk-noble AS build

WORKDIR /workspace

COPY gradlew build.gradle settings.gradle ./
COPY gradle gradle

RUN chmod +x gradlew \
    && ./gradlew --no-daemon dependencies

COPY src src

RUN ./gradlew --no-daemon bootJar

FROM eclipse-temurin:21.0.11_10-jre-noble

RUN groupadd --gid 10001 volsung \
    && useradd --uid 10001 --gid volsung --create-home --home-dir /app --shell /usr/sbin/nologin volsung

WORKDIR /app

COPY --from=build --chown=volsung:volsung /workspace/build/libs/*.jar app.jar

USER volsung

EXPOSE 8080

ENTRYPOINT ["java", "-jar", "app.jar"]
