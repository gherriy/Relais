# Image de relais-api. Construite depuis la racine du dépôt (le pom parent liste tous les modules) :
#   docker build -f relais-api/Dockerfile .
# Les tests ne tournent pas ici : la CI les lance avant chaque merge.

FROM eclipse-temurin:25-jdk AS construction
WORKDIR /src
COPY .mvn .mvn
COPY mvnw pom.xml ./
COPY relais-api/pom.xml relais-api/
COPY relais-envoi/pom.xml relais-envoi/
COPY relais-e2e/pom.xml relais-e2e/
COPY relais-api/src relais-api/src
# Le cache garde les dépendances Maven d'une construction à l'autre.
RUN --mount=type=cache,target=/root/.m2 ./mvnw -B -q -pl relais-api -am package -DskipTests

FROM eclipse-temurin:25-jre
RUN useradd --system --no-create-home relais
COPY --from=construction /src/relais-api/target/relais-api-*.jar /app/app.jar
# Le service ne tourne pas en root dans le conteneur.
USER relais
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
