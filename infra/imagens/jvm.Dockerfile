# Serviço em Java, já compilado: docker build -f infra/imagens/jvm.Dockerfile --build-arg APP=pedidos .
FROM eclipse-temurin:21-jre
ARG APP
COPY --chmod=a=rX ${APP}/target/quarkus-app /app
USER 10001
ENV JAVA_TOOL_OPTIONS="-XX:MaxRAMPercentage=60 -XX:+ExitOnOutOfMemoryError -Djava.util.logging.manager=org.jboss.logmanager.LogManager"
ENTRYPOINT ["java", "-jar", "/app/quarkus-run.jar"]
