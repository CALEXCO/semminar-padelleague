FROM docker.io/nginxinc/nginx-unprivileged:1.30.6-alpine-slim
ENV NGINX_ENTRYPOINT_LOCAL_RESOLVERS=1 \
    NGINX_ENVSUBST_OUTPUT_DIR=/tmp \
    NGINX_ENVSUBST_FILTER="^(BACKEND_ADDRESS|NGINX_LOCAL_RESOLVERS)$" \
    BACKEND_ADDRESS=backend:8080
COPY nginx/nginx.conf /etc/nginx/nginx.conf
COPY nginx/site.conf.template /etc/nginx/templates/site.conf.template
COPY public/ /usr/share/nginx/html/
USER 101:101
EXPOSE 8080
