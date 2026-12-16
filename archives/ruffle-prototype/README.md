# Dofus 1.29.1 dans le navigateur (essai Ruffle)

1. Lancer le serveur : `server\run\Lancer.bat`.
2. Lancer `Lancer.bat` de ce dossier : il démarre la passerelle et ouvre http://127.0.0.1:8000/.
3. Dans le loader, garder « Local » et cliquer OK.

Ouvrir la page avec `127.0.0.1` (pas `localhost`), car les réglages de la page sont faits pour cette adresse.

## Contenu

- `index.html` : charge Ruffle et le client, et redirige les connexions TCP du client (127.0.0.1:450 et :5555) vers la passerelle en WebSocket.
- `ruffle\` : Ruffle web auto-hébergé (nightly 2026-12-14, github.com/ruffle-rs/ruffle).
- `client\` : copie du client Eratz. Deux changements :
  - `config.xml` : lang demandé au serveur (8080). Dans le navigateur, `index.html` (urlRewriteRules) fait passer ces demandes par la passerelle (8000).
  - `clips\ground.swf`, `objects.swf`, `cells.swf`, `sprites\accessories\accessories.swf` réécrits par `outils\ElargirImports.java` (originaux en `.avant-ruffle`). Sans ça la carte reste noire : Flash rend tous les symboles d'une bibliothèque partagée utilisables dès qu'on en importe un, Ruffle seulement ceux listés.
- `outils\Passerelle.java` : petit serveur (fichiers + relais /dofus/ vers 8080 + WebSocket vers TCP). Compilé dans `outils\classes`, tourne avec le Java de `server\run\runtime`. Le 3e argument `true` affiche les paquets échangés.
- `outils\ListeTags.java` : diagnostic des tags d'un SWF.

## Autres contournements

- Cache du lang : le client le range dans des SharedObject (~17 Mo), que Ruffle met dans localStorage, limité à 5 Mo sous Firefox (blocage sur `spells`). `index.html` les garde en mémoire et les recopie dans IndexedDB (base `dofus129-ruffle`).
- Équipements : les sprites importent `accessories.swf`, qui importe lui-même `a1..a4.swf`. `ElargirImports` fait importer directement tous les symboles des accessoires à chaque sprite.

## Reste à faire

- Ouvrir l'inventaire fige le jeu 2 à 3 s à chaque fois dans le navigateur, 0,6 s environ dans Ruffle Desktop (calcul côté Ruffle, pas le stockage ni la console).
- Molette sans effet sur le chat (la barre de défilement marche).

## Ruffle Desktop (sans navigateur ni passerelle)

1. Lancer le serveur : `server\run\Lancer.bat`.
2. Lancer `LancerDesktop.bat`.

- `desktop\` : `ruffle.exe` officiel (nightly 2026-12-15), ses réglages et ses sauvegardes.
- Connexions TCP limitées à 127.0.0.1:450 et 127.0.0.1:5555.
- `--spoof-url` est indispensable : ouvert comme simple fichier, le client refuse de démarrer (« paramètres de sécurité du lecteur Flash »).
