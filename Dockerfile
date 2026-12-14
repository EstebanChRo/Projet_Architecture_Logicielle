# syntax=docker/dockerfile:1

# --- Étape 1 : build Maven (JDK complet) ---
FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /build

# Les pom.xml d'abord : la couche des dépendances reste en cache tant qu'ils ne changent pas.
COPY pom.xml .
COPY domain/pom.xml domain/
COPY adapter-rest/pom.xml adapter-rest/
COPY adapter-mongo/pom.xml adapter-mongo/
COPY adapter-listener/pom.xml adapter-listener/
COPY adapter-writer/pom.xml adapter-writer/
COPY adapter-scheduler/pom.xml adapter-scheduler/
COPY application/pom.xml application/
RUN --mount=type=cache,target=/root/.m2 \
    mvn -B -q -pl application -am dependency:go-offline -DexcludeReactor=true

COPY . .
# Les tests tournent en dehors du build d'image (Testcontainers a besoin de Docker).
RUN --mount=type=cache,target=/root/.m2 \
    mvn -B -q -pl application -am package -DskipTests \
 && java -Djarmode=tools -jar application/target/application-*.jar extract --layers --launcher --destination /extracted

# --- Étape 2 : image d'exécution (JRE seul, utilisateur non root) ---
FROM eclipse-temurin:21-jre-alpine
WORKDIR /app
RUN addgroup -S spring && adduser -S -G spring spring
USER spring:spring

# Une couche par niveau de stabilité : seule la couche "application" change à chaque modification du code.
COPY --from=build /extracted/dependencies/ ./
COPY --from=build /extracted/spring-boot-loader/ ./
COPY --from=build /extracted/snapshot-dependencies/ ./
COPY --from=build /extracted/application/ ./

ENV JAVA_TOOL_OPTIONS="-XX:MaxRAMPercentage=75"
EXPOSE 8080
ENTRYPOINT ["java", "org.springframework.boot.loader.launch.JarLauncher"]
