# Émulateur Dofus 1.29.1 (local)

Serveur écrit de zéro, pour jouer seul en local avec ton propre client 1.29.1 et y expérimenter
des concepts de gameplay. Aucun fichier du client officiel n'est inclus.

## Lancer

1. Double-clique sur `run\Lancer.bat`. Java est fourni dans `run\runtime` : rien à installer.
2. Lance le client et choisis la configuration **Local**.
3. Connecte-toi avec `admin` / `admin`.

| Port | Rôle |
| --- | --- |
| 450 | Serveur de connexion (doit correspondre au `<connserver>` du `config.xml` du client) |
| 5555 | Serveur de jeu |
| 8080 | Fichiers de langue servis au client (`http://127.0.0.1:8080/dofus/`) |

Le serveur n'écoute que sur `127.0.0.1`. À côté de `Lancer.bat` :

- `data\save.db` : comptes et personnages (SQLite). Supprime-le pour repartir de zéro.
- `data\world.db` : le monde (cartes, table d'expérience, téléporteurs des bords de carte et des portes). Rempli automatiquement au premier
  lancement depuis l'export MySQL indiqué par `emu.world.archive` (le `Database.sql` d'iCore).
  Supprime-le pour réimporter.
  Ensuite, à chaque lancement, la base est alignée sur les cartes de ton client (`emu.world.client-maps`,
  son dossier `data\maps`) : le client reste bloqué sur une carte dont il n'a pas la version exacte.
  Une carte dont le client a une autre version prend sa version, avec la clé retrouvée à partir de
  son fichier (environ une minute la première fois) ; une carte absente du client est retirée.
  La liste des fichiers qui manquent à ton client pour avoir les cartes de l'archive est écrite dans
  `logs\cartes-manquantes.txt`. Un personnage resté sur une carte retirée
  revient à la carte de départ.
- `logs\packets.log` : chaque paquet échangé avec le client, horodaté.

## Architecture

Architecture hexagonale : le domaine au centre, les cas d'usage autour, les adaptateurs à
l'extérieur. Les dépendances ne vont que vers le centre, et `ArchitectureTest` (ArchUnit) fait
échouer le build si une couche triche.

| Module | Rôle | Dépend de |
| --- | --- | --- |
| `emu-domain` | Comptes, personnages, cartes, discussion : objets-valeurs, règles, événements. Java pur. | rien |
| `emu-application` | Un cas d'usage par classe ; ports d'entrée (`port.in`) et de sortie (`port.out`). Java pur. | domain |
| `emu-protocol` | Protocole texte 1.29 : messages entrants et sortants typés, chiffrements du client. Java pur. | rien |
| `emu-plugin-api` | Contrat des plugins : événements et réglages. | domain |
| `emu-network` | Serveurs Netty ; une session (machine à états) par connexion. | application, protocol |
| `emu-infrastructure` | JDBC + Flyway (sauvegarde et monde), lecture d'export MySQL, BCrypt, tickets, présence en jeu, bus d'événements. | application, plugin-api |
| `emu-plugins` | Tes concepts de gameplay. | plugin-api |
| `emu-bootstrap` | Application Spring Boot : configuration validée, câblage, `emu129.jar`. | tous |

Parcours d'un message : `FrameDecoder` (découpe) → `GameSession` (état), puis `InGameHandler` une
fois le personnage choisi → `GameMessageParser` (typage) → cas d'usage → réponses typées
(`GameResponse`, `InGameResponse`, `ChatResponse`) → `ServerMessageEncoder`.

Ce qui arrive aux autres joueurs (apparition, départ, message) passe par le port
`PlayerConnection` : les cas d'usage notifient, l'adaptateur réseau traduit en paquets.

## Conventions

- Code entièrement en anglais, commentaires en français.
- Conventions Java standard, vérifiées par Checkstyle à chaque build (`config/checkstyle`).
- Pas de primitives pour les notions métier (`CharacterName`, `Level`, `Kamas`…).
- Refus attendus exprimés par des types scellés (`CreateCharacterResult`…), exceptions réservées aux bugs.

## Écrire un plugin

1. Une classe dans `emu-plugins` qui implémente `GamePlugin` (exemple : `StartBoostPlugin`).
2. Son nom complet dans `META-INF/services/fr.emu129.plugin.api.GamePlugin`.
3. Son id dans `emu.plugins.enabled`, ses réglages sous `emu.plugins.settings.<id>`.

Événements disponibles : `CharacterCreating` (modifiable, annulable), `CharacterCreated`,
`CharacterDeleted`, `CharacterSelected`, `PlayerEnteredMap`, `PlayerLeftMap`, `PlayerArrivedOnCell`, et
`ChatMessageSending` (annulable : idéal pour des commandes comme `.start`).

## Base de données

Deux bases séparées : la sauvegarde (comptes, personnages) et le monde (données fixes du jeu,
recréables depuis l'archive). SQLite par défaut. Requêtes en SQL standard ; les migrations Flyway
existent pour SQLite et PostgreSQL (`db/migration` et `db/world`) et ne diffèrent que par les clés
auto-incrémentées. Pour PostgreSQL : `--spring.profiles.active=postgres`.

## Construire

```
./mvnw verify              # Checkstyle, tests unitaires, JDBC, bout en bout, ArchUnit
./mvnw -pl emu-bootstrap -am package   # produit emu-bootstrap/target/emu129.jar
```

Java 21 minimum pour compiler. Spring Boot 4.2, Netty 4.2, Maven 3.9.
