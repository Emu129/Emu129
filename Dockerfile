# syntax=docker/dockerfile:1

# --- Construction : compile et assemble emu129.jar (les tests tournent dans la CI, pas ici) ---
# Image avec Maven déjà installé (même version que .mvn/wrapper) : le wrapper téléchargeait Maven depuis
# repo.maven.apache.org avec wget, sans nouvel essai, et ce téléchargement échouait par moments dans la CI.
FROM maven:3.9.11-eclipse-temurin-25 AS build
WORKDIR /src

COPY . .
# Le dépôt Maven local est gardé en cache entre deux constructions.
RUN --mount=type=cache,target=/root/.m2 \
    mvn -B -pl emu-bootstrap -am package -DskipTests \
    && cp emu-bootstrap/target/emu129.jar /emu129.jar

# --- Exécution : JRE seul, utilisateur non root ---
FROM eclipse-temurin:25-jre

RUN groupadd --system emu129 \
    && useradd --system --gid emu129 --home-dir /emu129 emu129 \
    && mkdir -p /emu129/data /emu129/logs /emu129/config /dofus/lang /dofus/client \
    && chown -R emu129:emu129 /emu129 /dofus

COPY --from=build /emu129.jar /opt/emu129/emu129.jar
COPY docker/application.yml /opt/emu129/defaults/application.yml
# Textes du jeu servis au client. Monter un dossier sur /dofus/lang les remplace.
COPY lang /dofus/lang/lang

# Ordre de lecture (le dernier gagne) : réglages du jar, défauts Docker, puis le fichier facultatif
# /emu129/config/application.yml du volume. Les variables d'environnement passent par-dessus tout.
ENV SPRING_CONFIG_LOCATION="classpath:/,file:/opt/emu129/defaults/,optional:file:/emu129/config/" \
    JAVA_OPTS="" \
    LOGIN_JAVA_OPTS="-Xmx128m -XX:+UseSerialGC -XX:TieredStopAtLevel=1"

# Bases SQLite (data/), journaux (logs/) et réglages (config/) persistent dans ce volume.
WORKDIR /emu129
VOLUME ["/emu129"]

# 450 : connexion, 5555 : jeu, 8080 : fichiers lang servis au client.
EXPOSE 450 5555 8080

USER emu129
# Le lanceur met les bases à jour, puis démarre un processus pour la connexion et le site (LOGIN_JAVA_OPTS) et un
# autre pour le jeu (JAVA_OPTS). Lui ne fait qu'attendre : ses propres options le gardent petit.
ENTRYPOINT ["java", "-Xmx32m", "-XX:+UseSerialGC", "-XX:TieredStopAtLevel=1", "-jar", "/opt/emu129/emu129.jar", "launch"]
