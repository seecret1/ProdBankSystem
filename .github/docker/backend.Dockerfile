FROM eclipse-temurin:21-jre

RUN useradd --system --uid 10001 app

WORKDIR /app
COPY app.jar app.jar

USER app
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
