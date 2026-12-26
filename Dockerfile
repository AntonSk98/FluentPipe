# The JAR is built by Gradle in CI; this image only needs a JRE to run it.
FROM eclipse-temurin:26-jre-jammy

WORKDIR /app

# Run as non-root; the application user needs write access if its database uses /data.
RUN useradd --system --uid 1001 --create-home app \
    && mkdir -p /data \
    && chown -R app:app /data

# Keep the image focused on the runnable application, not source or build tools.
COPY build/libs/fluentpipe.jar /app/fluentpipe.jar

USER app

# SQLite data persists here only when SPRING_DATASOURCE_URL points to a database under /data.
VOLUME ["/data"]

ENTRYPOINT ["java", "-jar", "/app/fluentpipe.jar"]
