FROM eclipse-temurin:21-jre-jammy@sha256:a1f290685211bdddc1bae17d9de360807e6e2c21db84111d9420416786905e9c
ARG VCS_REF=unversioned
LABEL org.opencontainers.image.source="https://github.com/zhzhlit/java-from-zero-to-mastery" \
      org.opencontainers.image.revision="${VCS_REF}"

WORKDIR /app
RUN mkdir /data && chown 10001:10001 /data
COPY --chown=10001:10001 --chmod=0444 target/*-exec.jar /app/application.jar
USER 10001:10001
ENV SERVER_ADDRESS=0.0.0.0 SERVER_PORT=8080 SPRING_DATASOURCE_URL=jdbc:h2:file:/data/courses
EXPOSE 8080
STOPSIGNAL SIGTERM
ENTRYPOINT ["java", "-jar", "/app/application.jar"]
