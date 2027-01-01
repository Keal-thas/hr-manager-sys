# syntax=docker/dockerfile:1
# 后端生产镜像: Maven 阶段编译并打包, 运行时阶段只保留 JRE 和 jar.
ARG MAVEN_IMAGE=maven:3.9-eclipse-temurin-8
ARG RUNTIME_IMAGE=eclipse-temurin:8-jre

FROM ${MAVEN_IMAGE} AS build
WORKDIR /src
COPY pom.xml .
COPY src ./src
RUN mvn -B -ntp -q -DskipTests package

FROM ${RUNTIME_IMAGE}
ARG APP_USER=10001
RUN apt-get update \
 && apt-get install -y --no-install-recommends ca-certificates curl \
 && rm -rf /var/lib/apt/lists/* \
 && mkdir -p /app /app/logs \
 && chown -R ${APP_USER}:${APP_USER} /app
COPY --from=build --chown=${APP_USER}:${APP_USER} /src/target/hr-manager-sys-0.0.1-SNAPSHOT.jar /app/app.jar
USER ${APP_USER}:${APP_USER}
ENV TZ=Asia/Shanghai \
    JAVA_OPTS=""
EXPOSE 8080
HEALTHCHECK --interval=30s --timeout=5s --start-period=60s --retries=3 \
  CMD curl -fsS http://127.0.0.1:8080/api/health || exit 1
ENTRYPOINT ["sh", "-c", "exec java $JAVA_OPTS -jar /app/app.jar --spring.profiles.active=prod"]
