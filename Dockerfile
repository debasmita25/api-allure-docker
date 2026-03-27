#Docker image builder file
FROM eclipse-temurin:17-jre-alpine

# Install required tools
RUN apk add --no-cache bash curl python3 unzip dos2unix

#Download allure 
ARG ALLURE_VERSION=2.25.0
RUN curl -sSL "https://github.com/allure-framework/allure2/releases/download/${ALLURE_VERSION}/allure-${ALLURE_VERSION}.zip" \
        -o /tmp/allure.zip && \
    unzip -q /tmp/allure.zip -d /opt && \
    mv /opt/allure-${ALLURE_VERSION} /opt/allure && \
    ln -s /opt/allure/bin/allure /usr/local/bin/allure && \
    rm /tmp/allure.zip

# Create working directory
WORKDIR /home/api-docker

# Copy files
COPY target/docker-resources/ ./
COPY runner.sh .

# Fix Windows line endings and permissions
RUN dos2unix runner.sh && chmod +x runner.sh
RUN chmod -R +x /home/api-docker
RUN mkdir -p allure-results allure-report

# set env jenkins_mode = false for not running the allure report generation part
ENV JENKINS_MODE="false"

# Run script
ENTRYPOINT ["./runner.sh"]