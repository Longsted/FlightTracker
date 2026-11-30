FROM nginx:stable AS runtime

ENV NGINX_ENVSUBST_FILTER=^BACKEND_URL$

#curl for healthcheck
RUN apt-get update \
    && apt-get install -y --no-install-recommends curl \
    && rm -rf /var/lib/apt/lists/*

COPY --from=builder dist/ usr/share/nginx/html/
COPY nginx/default.conf.template /etc/nginx/templates/default.conf.template