FROM maven:3.9.9-eclipse-temurin-21

WORKDIR /app
COPY pom.xml .
RUN mvn -B -ntp dependency:go-offline

# Состав исходников ограничен в .dockerignore.
COPY . .
# Исходный config.properties остаётся на хосте.
ARG TEST_SETTINGS
RUN printf '%s\n' "${TEST_SETTINGS:?Запустите сборку через run-tests-with-docker-compose.sh}" > src/main/resources/config.properties
RUN mvn -B -ntp test-compile

ARG TEST_PROFILE=api
ENV TEST_PROFILE=${TEST_PROFILE} \
    APIBASEURL=http://host.docker.internal:4111 \
    UIBASEURL=http://host.docker.internal:3000 \
    UIREMOTE=http://host.docker.internal:4444/wd/hub \
    BACKEND_VERSION_SOURCE=provided \
    BACKEND_VERSION=with_deletion

CMD ["bash", "infra/test_image/container-tests.sh"]
