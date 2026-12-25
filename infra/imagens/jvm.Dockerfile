# Serviço em Java, já compilado: docker build -f infra/imagens/jvm.Dockerfile --build-arg APP=pedidos .
FROM eclipse-temurin:21-jre@sha256:29a28010cbba870b62ada5c495c258393aef8476c9ba886059de4901024bbd6b
ARG APP
COPY --chmod=755 ${APP}/target/quarkus-app /app
USER 10001
ENV JAVA_TOOL_OPTIONS="-XX:MaxRAMPercentage=60 -XX:+ExitOnOutOfMemoryError -Djava.util.logging.manager=org.jboss.logmanager.LogManager"
ENTRYPOINT ["java", "-jar", "/app/quarkus-run.jar"]
