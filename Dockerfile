# Build multi-stage: l'immagine finale contiene il solo JRE e l'applicazione, eseguita da un utente non privilegiato
FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /src
COPY pom.xml .
RUN mvn -B -q dependency:go-offline
COPY src ./src
RUN mvn -B -q -DskipTests package

FROM eclipse-temurin:21-jre
RUN useradd --system --uid 10001 nis2
WORKDIR /app
COPY --from=build /src/target/nis2-notifiche.jar app.jar
USER nis2
EXPOSE 8080
HEALTHCHECK --interval=30s --timeout=5s --start-period=60s --retries=3 \
  CMD wget -qO- http://localhost:8080/actuator/health || exit 1
ENTRYPOINT ["java", "-Duser.language=it", "-jar", "/app/app.jar"]
