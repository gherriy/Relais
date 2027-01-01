# Image de relais-envoi. Construite depuis la racine du dépôt (le pom parent liste tous les modules) :
#   docker build -f relais-envoi/Dockerfile .
# Les tests ne tournent pas ici : la CI les lance avant chaque merge.

FROM eclipse-temurin:25-jdk AS construction
WORKDIR /src
COPY .mvn .mvn
COPY mvnw pom.xml ./
COPY relais-api/pom.xml relais-api/
COPY relais-envoi/pom.xml relais-envoi/
COPY relais-e2e/pom.xml relais-e2e/
COPY relais-envoi/src relais-envoi/src
# Le cache garde les dépendances Maven d'une construction à l'autre.
RUN --mount=type=cache,target=/root/.m2 ./mvnw -B -q -pl relais-envoi -am package -DskipTests

FROM eclipse-temurin:25-jre
RUN useradd --system --no-create-home relais
COPY --from=construction /src/relais-envoi/target/relais-envoi-*.jar /app/app.jar
# Le service ne tourne pas en root dans le conteneur.
USER relais
EXPOSE 8081
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
