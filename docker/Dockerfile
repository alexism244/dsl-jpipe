FROM maven:3.9.9-eclipse-temurin-8

WORKDIR /app

COPY kernels/jvm kernels/jvm
COPY embeddeds/groovy/GroovuinoML embeddeds/groovy/GroovuinoML

RUN cd kernels/jvm && mvn -B -q clean install -DskipTests

RUN cd embeddeds/groovy/GroovuinoML && mvn -B -q clean compile assembly:single

COPY docker/run.sh /app/docker/run.sh
RUN chmod +x /app/docker/run.sh

ENTRYPOINT ["/app/docker/run.sh"]
