# Archives

Tout ce qui n'existait que sur le PC (`DOFUS SERVEUR PRIVE`) ou dans les fichiers partagés du projet, et qui
peut encore servir. Rien ici n'est compilé ni copié dans l'image Docker (`.dockerignore`). Copié le 2026-12-16.

| Dossier | Contenu | Origine |
| --- | --- | --- |
| `icore-0.2.7/` | Sources Java d'iCore (référence du protocole, à lire, pas à recopier), sa base MySQL d'origine (`database/database.sql`) et ses correctifs. Sans les jar. | `tmp/iCore 0.2.7.rar` |
| `legacy-tools/` | Scripts Python et Java qui ont généré les migrations du monde (objets, cartes, combats, PNJ, drops…) et leurs fichiers intermédiaires (`encrypted_client_maps.tsv`, `drops_dump.txt`, `V9__insert_items.sql`…). | `tmp/outils` et `outils/` du projet |
| `client-data/` | Exports du lang 1.29.1 (PNJ, dialogues) comparés à la base monde. | `donnees-client/` du projet |
| `reports/` | `item_effects_to_decide.tsv` : effets d'objets à trancher. | `bilans/` du projet |
| `ruffle-prototype/` | Premier essai du client sous Ruffle : notes (`TODO.md`, `README.md`), page, lanceurs et outils. Remplacé par Emu129-client-ruffle. Sans la copie du client ni les binaires Ruffle. | `dofus129-ruffle` |

## Laissé sur le PC, volontairement

- Les bases SQLite locales (`save.db`, `world.db`) et `run/sauvegardes/` : elles se reconstruisent à partir des
  migrations.
- `lang/` et `tmp/lang.rar` : déjà dans `lang/` à la racine du dépôt.
- `Emu129-client`, `Emu129-client-ruffle` : déjà sur GitHub, sans modification locale.
- `Eratz`, `tmp/Eratz.zip`, `tmp/retroclient` : d'autres clients (un 1.29 complet, et Dofus Retro), sans lien avec
  le code ; trop lourds pour un dépôt (164 Mo pour le zip).
- `AMEcrack` (783 Mo) : outils tiers sans rapport avec l'émulateur.
