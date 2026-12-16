# Fichier de configuration iCore - Reprise publique #

#Connexion à la base de données
DB_HOST = 127.0.0.1
DB_USER = user
DB_PASS = 
DB_NAME = database

#Configuration de l'IP + Ports
LOCALIP_LOOPBACK = true
USE_IP = true
HOST_IP = 127.0.0.1
GAME_PORT = 5555
REALM_PORT = 450

#Configuration de la console
DEBUG = false
SMALL_DEBUG = false
ALLOW_CLEAR_CONSOLE = true
ALLOW_REFRESH_TITLE = true

#Configuration des logs
LOG = true
LOG_FLOUET = 

#Configurations du message de bienvenue
MOTD = Bienvenue sur le serveur de jeu iCore.
MOTD_COLOR = B30016
SEND_POLICY = false

#Configuration du système d'achat
ALLOW_LIVE_ACTION = true
ALLOW_SHOP_PACK = false
LOAD_ACTION_DELAY = 10

#Configuration du Game /Booleans
ALLOW_MULTI_ACCOUNT = true
ACTIVER_CARACTERISTIQUES_2 = true
USE_CUSTOM_START = true
USE_MOBS = true
ALLOW_MULE_PVP = true
AURA_SYSTEM = false
ZAAP = true

#Configuration du Game /Valeurs
PLAYER_LIMIT = 500
MAX_PERSO_PAR_COMPTE = 10
START_MAP = 14008
START_CELL = 434
START_LEVEL = 200
START_KAMAS = 100000000
LVL_PVP = 15
MAX_IDLE_TIME = 2400
NOT_IN_HDV = 4820

#Configurations des tools
RESTRICTED_MAPS = 10129,10133,10131,10132,10134,8482,10137,10135,10136,10138,27012,27017,27018,27020,14007,14008,20006,8731
CONFIG_SORT_INDEBUFFABLE = 437|441|443|433|431|159|171|167|695
CONFIG_MORPH_PROHIBIDEN = 9059|1281|1010|9059|1197|1189|1283|1585|1215|1507|1635

#Configuration du kolizeum
ALLOW_KOLIZEUM = false
PLAYERS_PER_TEAM = 3
KOLIMAPS = 20006,9454,4739,9648
TRANCHE_LVL = 50
COINS_ID = 6885
RATE_COINS = 1
WIN_XP = 1000000
WIN_KAMAS = 1000000
#Temps d'attente après abandon avant réinscription
INSCRIPTION_KOLIZEUM_DELAIS = 5

#Activer le pvp 2v2 côté ?
ALLOW_ARENA = false

#Configuration de la formule de tacle
#0% | 50% | 50% | 80% | 100%
TACLE_POURCENTAGE = 0,50,50,80,100
#AgiTacleur>X , AgiTacleur>X,X , AgiCible>X,X , AgiCible>X,X , AgiCible>X
FORMULE_TACLE = 50,1,50,1,50,50,100,100

#Configuration des prismes
PRISMES_DELAIS_NEW_POSE = 60
MAPS_NO_PRISMES = 20006

#Configuration des Rates du serveur
XP_PVP = 0
XP_METIER = 90000
XP_PVM = 10
DROP = 1
KAMAS = 100
HONOR = 3
RATE_FM = 1


# Arenes
ARENA_MAP = 10134,10132,10131,10133,10137,10135,10136,10138
ARENA_TIMER = 600000

# Utilisation du SendManager (Ne pas utiliser pour le moment)
USE_COMPACT_DATA = false
TIME_COMPACT_DATA = 200

# Sauvegarde atomatique (en secondes)
LOAD_SAVE_DELAY = 3600

# Temps pour l'apparition d'étoiles bonus
TIME_BONUS_ETOILES = 60

#Jail System
MAP_JAIL = 7601
CELL_JAIL = 227

#Système de pub 
PUB_ACTIVEE = true
LOAD_PUB_DELAY = 600
PUB1= PubSystem1
PUB2= PubSystem2
PUB3= PubSystem3