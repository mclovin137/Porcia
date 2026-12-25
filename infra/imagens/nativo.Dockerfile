# Binário nativo, já compilado com mvn -Dnative: sobe em menos de um segundo, que é o que permite escalar no meio da promoção.
FROM quay.io/quarkus/ubi9-quarkus-micro-image:2.0@sha256:b1df53dc957177b97d4c423b2019556a41e373bf68236ac5526812641f3538ad
ARG APP
COPY --chmod=555 ${APP}/target/*-runner /app
USER 10001
ENTRYPOINT ["/app", "-Dquarkus.http.host=0.0.0.0"]
