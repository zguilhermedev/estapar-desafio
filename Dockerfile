FROM eclipse-temurin:21-jdk AS build

WORKDIR /workspace

COPY gradle gradle
COPY gradlew gradle.properties settings.gradle.kts build.gradle.kts ./
RUN chmod +x gradlew

COPY src src
RUN --mount=type=cache,target=/root/.gradle ./gradlew shadowJar --no-daemon

FROM eclipse-temurin:21-jre

WORKDIR /app

COPY --from=build /workspace/build/libs/*-all.jar application.jar

EXPOSE 3003

ENTRYPOINT ["java", "-jar", "/app/application.jar"]
