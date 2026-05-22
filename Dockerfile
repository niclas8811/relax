# syntax=docker/dockerfile:1.7

FROM eclipse-temurin:25-jdk AS build
WORKDIR /workspace

COPY gradlew settings.gradle.kts build.gradle.kts gradle.properties ./
COPY gradle gradle
COPY app/build.gradle.kts app/build.gradle.kts
RUN chmod +x gradlew && ./gradlew --no-daemon :app:help > /dev/null

COPY app app
RUN ./gradlew --no-daemon :app:buildFatJar -x test \
 && cp app/build/libs/app-all.jar /workspace/app.jar

FROM eclipse-temurin:25-jre
WORKDIR /app
COPY --from=build /workspace/app.jar app.jar

ENV JAVA_OPTS=""
EXPOSE 8080
ENTRYPOINT ["sh", "-c", "exec java $JAVA_OPTS -jar /app/app.jar -port=${PORT:-8080}"]
