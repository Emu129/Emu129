# Données du client 1.29.1 (lang fr)

Export de `npc_fr_494.swf`, comparé à la base monde après V18 (V1, V5, V8 à V11, V18).
Les ids 15000 et plus ont été ajoutés au lang par un serveur privé : ils sont exclus.

- `client_npcs.tsv` : tous les PNJ du client. Actions : 1 Acheter/Vendre, 2 Échanger, 3 Parler,
  4 Familier, 5 Vendre, 6 Acheter, 7 Ressusciter un familier, 8 Échanger une monture.
  Colonnes en_base (0/1), place (nombre de placements), accueil (question d'accueil), etal (0/1).
- `npcs_missing_from_database.tsv`, `npcs_talk_without_greeting.tsv`, `merchants_without_shop.tsv`.

Objets et cartes : déjà en base depuis le client (V9 item_templates, V3 maps).
- `client_questions.tsv`, `client_answers.tsv` : textes de `dialog_fr_507.swf` (sauts de ligne remplacés par ⏎).
