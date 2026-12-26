FROM eclipse-temurin:21-jre-jammy@sha256:a1f290685211bdddc1bae17d9de360807e6e2c21db84111d9420416786905e9c
ARG VCS_REF=unversioned
LABEL org.opencontainers.image.source="https://github.com/zhzhlit/java-from-zero-to-mastery" \
      org.opencontainers.image.revision="${VCS_REF}"

WORKDIR /app
COPY --chown=10001:10001 --chmod=0444 target/course-gateway-solution-*.jar /app/application.jar
USER 10001:10001
EXPOSE 18080
STOPSIGNAL SIGTERM
ENTRYPOINT ["java", "-Dgateway.address=0.0.0.0", "-cp", "/app/application.jar", "io.github.javamastery.flagship.gateway.CourseGateway"]
