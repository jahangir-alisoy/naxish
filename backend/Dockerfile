FROM eclipse-temurin:27-jdk-alpine AS build
WORKDIR /workspace
COPY gradlew settings.gradle build.gradle lombok.config ./
COPY gradle gradle
RUN chmod +x gradlew && ./gradlew --no-daemon -q dependencies > /dev/null
COPY src src
RUN ./gradlew --no-daemon -q bootJar && cp build/libs/app.jar app.jar

FROM eclipse-temurin:27-jre-alpine
RUN addgroup -S naxish && adduser -S -G naxish -u 10001 naxish
WORKDIR /app
COPY --from=build --chown=naxish:naxish /workspace/app.jar app.jar
USER 10001
ENV SPRING_PROFILES_ACTIVE=prod \
    JAVA_TOOL_OPTIONS="-XX:MaxRAMPercentage=75 -XX:+ExitOnOutOfMemoryError -Djava.security.egd=file:/dev/./urandom" \
    PORT=8080
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
