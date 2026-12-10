# Étape 1 : compilation
FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /build
COPY pom.xml .
RUN mvn -B -q dependency:go-offline
COPY src ./src
RUN mvn -B -q package -DskipTests

# Étape 2 : exécution (JRE seul, utilisateur non root)
FROM eclipse-temurin:17-jre
RUN useradd --system --create-home appuser \
 && mkdir -p /data/uploads \
 && chown appuser /data/uploads
WORKDIR /app
COPY --from=build /build/target/*.jar app.jar
USER appuser
EXPOSE 8080
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75", "-jar", "app.jar"]