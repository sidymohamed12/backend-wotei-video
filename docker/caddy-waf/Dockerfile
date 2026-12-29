# Caddy avec le WAF Coraza, ses règles OWASP et la limite de requêtes par adresse IP (ADR 0021).
FROM --platform=$BUILDPLATFORM caddy:2.11.9-builder-alpine AS construction
ARG TARGETOS TARGETARCH
RUN GOOS=$TARGETOS GOARCH=$TARGETARCH xcaddy build v2.11.9 \
    --with github.com/corazawaf/coraza-caddy/v2@v2.7.1 \
    --with github.com/mholt/caddy-ratelimit@5625512f24f6f59d6f64fb3aafe5eecff0b286db \
    --output /caddy-waf

FROM caddy:2.11.9-alpine
COPY --from=construction /caddy-waf /usr/bin/caddy
COPY serveur.caddy protection.caddy /usr/share/jokko/
