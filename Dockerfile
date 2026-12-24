# Runs any suite in a container: docker build -t api-tests . && docker run --rm -e SUITE=smoke api-tests
FROM eclipse-temurin:21-jdk
WORKDIR /app
COPY .mvn .mvn
COPY mvnw pom.xml ./
RUN ./mvnw -q -B dependency:go-offline
COPY . .
ENV SUITE=smoke ENV=qa TARGET=main RETRY=1
CMD ./mvnw -B verify -Dsuite=$SUITE -Denv=$ENV -Dtarget=$TARGET -Dretry=$RETRY
