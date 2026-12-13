# Émulateur Dofus 1.29.1 (local)

Serveur écrit de zéro, pour jouer seul en local avec ton propre client 1.29.1 et y expérimenter des
concepts de gameplay. Aucun fichier du client officiel n'est inclus.

Conception complète : voir le document de conception du projet.

## Lancer

1. Double-clique sur `run\Lancer.bat`. Java est fourni dans `run\runtime`, rien à installer.
2. Lance le client (`Eratz\Eratz\Dofus\Dofus.exe`) et choisis la configuration **Local** si elle est proposée.
3. Connecte-toi avec `admin` / `admin`.

Le serveur ouvre trois ports, uniquement sur `127.0.0.1` :

| Port | Rôle |
| --- | --- |
| 450 | Serveur de connexion (doit correspondre au `<connserver>` du `config.xml` du client) |
| 5555 | Serveur de jeu |
| 8080 | Fichiers de langue servis au client (`http://127.0.0.1:8080/dofus/`) |

Fichiers créés à côté de `Lancer.bat` :

- `data\save.db` : comptes et personnages (SQLite). Supprime-le pour repartir de zéro.
- `logs\packets.log` : tous les paquets échangés avec le client, horodatés.

## Configuration du client

Dans `Dofus\config.xml`, une configuration `Local` pointe vers ce serveur :

```xml
<conf name="Local">
    <connserver name="Local" ip="127.0.0.1" port="450" />
    <dataserver url="data/" type="local" priority="3" />
    <dataserver url="http://127.0.0.1:8080/dofus/" priority="2" />
</conf>
```

L'original est sauvegardé dans `config.xml.original`.

## Ce qui marche (étape 1)

Connexion, liste des serveurs, ticket vers le serveur de jeu, liste, création (avec nom aléatoire),
suppression et sélection de personnage. Après la sélection, le client attend l'entrée en jeu :
c'est l'étape 2.

## Organisation du code

```
core/      règles du jeu en Java pur : comptes, personnages, bus d'événements, API des plugins
plugins/   tes concepts, un package chacun, activés dans application.yml
server/    application Spring Boot : réseau Netty, serveurs de connexion et de jeu, SQL, web
run/       de quoi lancer le serveur sous Windows
```

- Le réseau ne contient aucune règle ; le cœur ne connaît ni le réseau, ni SQL, ni Spring.
- Chaque action importante publie un événement (`CharacterCreating`, `CharacterEvents.Created`…).
  Les événements « avant » peuvent être modifiés ou annulés par un plugin.

## Écrire un plugin

Voir `plugins/src/main/java/fr/emu129/plugins/startboost/StartBoostPlugin.java` : un bean Spring qui
implémente `EmuPlugin`, activé par `emu.plugins.<id>.enabled: true`.

## Base de données

SQLite par défaut. Les requêtes sont en SQL standard (`JdbcClient`), et les migrations Flyway existent
en deux versions (`db/migration/sqlite` et `db/migration/postgresql`) qui ne diffèrent que par les
clés auto-incrémentées. Pour passer à PostgreSQL : `--spring.profiles.active=postgres` et les
identifiants dans `application.yml`.

## Développer

```
./gradlew test             # tests (dont un faux client qui rejoue tout le parcours)
./gradlew :server:bootJar  # produit server/build/libs/emu129.jar
```

Java 21 minimum pour compiler, Spring Boot 4.2, Gradle 8.14.
