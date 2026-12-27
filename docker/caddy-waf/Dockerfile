# Caddy avec le WAF Coraza et les règles OWASP, compilées dans le programme (ADR 0021).
FROM --platform=$BUILDPLATFORM caddy:2.11.9-builder-alpine AS construction
ARG TARGETOS TARGETARCH
RUN GOOS=$TARGETOS GOARCH=$TARGETARCH xcaddy build v2.11.9 \
    --with github.com/corazawaf/coraza-caddy/v2@v2.7.1 \
    --output /caddy-waf

FROM caddy:2.11.9-alpine
COPY --from=construction /caddy-waf /usr/bin/caddy
