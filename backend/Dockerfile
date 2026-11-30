FROM eclipse-temurin:21-jre-noble AS runtime

WORKDIR /app

#install curl
# Create non-root user
RUN apt-get update \
    && apt-get install -y --no-install-recommends curl \
    && rm -rf /var/lib/apt/lists/* \
    && useradd --system --uid 1001 appuser


COPY --from=builder --chown=1001:1001 build/libs/app.jar app.jar

USER appuser
EXPOSE 8080

ENTRYPOINT ["java", "-jar", "app.jar"]