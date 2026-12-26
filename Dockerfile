# syntax=docker/dockerfile:1
FROM eclipse-temurin:21-jdk AS build
WORKDIR /workspace
COPY .mvn/ .mvn/
COPY mvnw pom.xml ./
RUN ./mvnw -B -ntp -q dependency:go-offline
COPY src/ src/
RUN ./mvnw -B -ntp -q package -DskipTests \
    && java -Djarmode=tools -jar target/*.jar extract --layers --launcher --destination extracted

# Base libre « adresse IP vers pays » (ADR 0015). Changer PAYS_IP_MOIS suffit à la télécharger de nouveau.
FROM eclipse-temurin:21-jre-alpine AS pays-ip
ARG PAYS_IP_SOURCE=https://github.com/sapics/ip-location-db/releases/download/latest
ARG PAYS_IP_MOIS=
WORKDIR /pays-ip
RUN echo "Base des pays ${PAYS_IP_MOIS}" \
    && wget -q -O ipv4.csv "${PAYS_IP_SOURCE}/user-country-ipv4.csv" \
    && wget -q -O ipv6.csv "${PAYS_IP_SOURCE}/user-country-ipv6.csv" \
    && test -s ipv4.csv && test -s ipv6.csv

FROM eclipse-temurin:21-jre-alpine
WORKDIR /app
RUN addgroup -S app && adduser -S app -G app \
    && mkdir -p /var/log/app && chown app:app /var/log/app
COPY --from=pays-ip /pays-ip/ ./pays-ip/
COPY --from=build /workspace/extracted/dependencies/ ./
COPY --from=build /workspace/extracted/spring-boot-loader/ ./
COPY --from=build /workspace/extracted/snapshot-dependencies/ ./
COPY --from=build /workspace/extracted/application/ ./
USER app
EXPOSE 8080
ENV PAYS_IP_DOSSIER=/app/pays-ip
ENV JAVA_TOOL_OPTIONS="-XX:MaxRAMPercentage=75 -XX:+ExitOnOutOfMemoryError"
HEALTHCHECK --interval=30s --timeout=5s --start-period=60s --retries=3 \
    CMD wget -q -O /dev/null http://127.0.0.1:8080/actuator/health/liveness || exit 1
ENTRYPOINT ["java", "org.springframework.boot.loader.launch.JarLauncher"]
