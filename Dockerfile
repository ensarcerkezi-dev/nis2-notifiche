# Build multi-stage: immagine finale con il solo JRE
FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /src
COPY pom.xml .
RUN mvn -B -q dependency:go-offline
COPY src ./src
RUN mvn -B -q -DskipTests package

FROM eclipse-temurin:21-jre
RUN useradd --system --uid 10001 nis2
WORKDIR /app
COPY --from=build /src/target/nis2-notifiche-1.0.0.jar app.jar
USER nis2
EXPOSE 8080
HEALTHCHECK CMD wget -qO- http://localhost:8080/actuator/health || exit 1
ENTRYPOINT ["java", "-Duser.language=it", "-jar", "/app/app.jar"]
