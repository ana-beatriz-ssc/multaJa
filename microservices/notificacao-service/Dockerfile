# syntax=docker/dockerfile:1
FROM eclipse-temurin:17-jdk AS build
WORKDIR /app
COPY gradlew settings.gradle build.gradle gradle.properties ./
COPY gradle ./gradle
COPY api ./api
COPY util ./util
COPY microservices ./microservices
COPY spring-cloud ./spring-cloud
RUN sed -i 's/\r$//' gradlew && chmod +x gradlew
RUN --mount=type=cache,target=/root/.gradle,sharing=locked \
    ./gradlew :microservices:notificacao-service:bootJar -x test --no-daemon -q

FROM eclipse-temurin:17-jre
WORKDIR /app
ENV TZ=America/Sao_Paulo
COPY --from=build /app/microservices/notificacao-service/build/libs/app.jar app.jar
EXPOSE 8082
HEALTHCHECK --interval=10s --timeout=5s --start-period=60s --retries=20 \
    CMD bash -c 'exec 3<>/dev/tcp/127.0.0.1/8082 && printf "GET /actuator/health HTTP/1.0\r\nHost: localhost\r\n\r\n" >&3 && grep -q UP <&3'
ENTRYPOINT ["java", "-Xms64m", "-Xmx320m", "-jar", "app.jar"]
