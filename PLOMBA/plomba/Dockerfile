# Obraz API Plomby. Najpierw zbuduj .jar: ./mvnw -DskipTests package
FROM eclipse-temurin:25-jre
RUN useradd --system --uid 10001 plomba
WORKDIR /app
COPY target/plomba-0.0.1-SNAPSHOT.jar app.jar
USER plomba
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
