# ── STAGE 1: Build ───────────────────────────────────────────────────────────
FROM maven:3.9.6-eclipse-temurin-17-alpine AS builder

WORKDIR /build
COPY pom.xml .
RUN mvn dependency:go-offline -q
COPY src ./src
RUN mvn clean package -DskipTests -q

# ── STAGE 2: Run ─────────────────────────────────────────────────────────────
FROM eclipse-temurin:17-jre-alpine

RUN apk add --no-cache bash curl python3 unzip

ARG ALLURE_VERSION=2.25.0
RUN curl -sSL "https://github.com/allure-framework/allure2/releases/download/${ALLURE_VERSION}/allure-${ALLURE_VERSION}.zip" \
        -o /tmp/allure.zip && \
    unzip -q /tmp/allure.zip -d /opt && \
    mv /opt/allure-${ALLURE_VERSION} /opt/allure && \
    ln -s /opt/allure/bin/allure /usr/local/bin/allure && \
    rm /tmp/allure.zip

WORKDIR /app
COPY --from=builder /build/target/docker-resources .
COPY entrypoint.sh /app/entrypoint.sh
RUN mkdir -p allure-results allure-report && \
    chmod +x /app/entrypoint.sh

ENV BASE_URL="https://api.github.com"
ENV JENKINS_MODE="false"

CMD ["/app/entrypoint.sh"]