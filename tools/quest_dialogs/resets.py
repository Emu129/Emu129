"""Repartir de zéro : Otomaï et ses potions, les services des temples, Risette pour les débutants et l'orbe d'Amine."""
from .script import breed_spells, redirect, reply, say, say_only, shop_items

FORGET, RESET, RESET_HIGH, RESET_SPELLS = ('FORGET_SPELL', 'RESET_CHARACTERISTICS', 'RESET_HIGH_CHARACTERISTICS',
                                           'RESET_SPELLS')

# ---------------------------------------------------------------- Otomaï : plus on est fort, plus il lui faut de reliques
CORAILLEUR, GOURLO, RASBOUL, TYNRIL, KIMBO = 8671, 8672, 8673, 8674, 8675
RELICS = [(CORAILLEUR, 1, 1), (GOURLO, 1, 61), (RASBOUL, 1, 81), (TYNRIL, 1, 101), (KIMBO, 1, 141)]
LAST_LEVELS = (60, 80, 100, 140)
# Les quêtes de ses confrères, de plus en plus nombreux. Celle du Docteur Nauh n'existe pas dans le client.
FRIENDS = ((234, 236), (235, 242), (239, 240), (238,), (241, 243))


def by_level(*questions):
    """Une question par tranche de niveau, sauf la dernière, qui est celle que l'on remplace."""
    return [(f'PL<{last + 1}', question) for last, question in zip(LAST_LEVELS, questions)]


def ready(rank, helped):
    """Le joueur de cette tranche porte ce qu'il faut et, si on le lui demande, a aidé les confrères."""
    levels = ([f'PL>{LAST_LEVELS[rank - 1]}'] if rank else []) + ([f'PL<{LAST_LEVELS[rank] + 1}'] if rank < 4 else [])
    relics = [f'PO={relic}' for relic, *_ in RELICS[:rank + 1]]
    quests = [f'Qf={quest}' for friends in FRIENDS[:rank + 1] for quest in friends] if helped else []
    return '&'.join(levels + relics + quests)


NO_POTION, POTIONS, TOTAL, PARTIAL = 4104, 4103, 4105, 4106
ASK_INGREDIENTS, ASK_FRIENDS, ALL_INGREDIENTS, ALL_FRIENDS = 3562, 3795, 4213, 4308
ASK_TOTAL, ASK_PARTIAL, PAY_TOTAL, PAY_PARTIAL = 3578, 3579, 3586, 3587
redirect(NO_POTION, *((ready(rank, helped=True), POTIONS) for rank in range(5)))
say(NO_POTION, ASK_INGREDIENTS)
reply(ASK_INGREDIENTS, ALL_INGREDIENTS)
redirect(ALL_INGREDIENTS, *by_level(4209, 4210, 4211, 4212))
redirect(ALL_FRIENDS, *by_level(4214, 4305, 4306, 4307))
say_only(POTIONS, ASK_TOTAL, ASK_PARTIAL)
reply(ASK_TOTAL, TOTAL)
reply(ASK_PARTIAL, PARTIAL)
CONFIRM_TEMPLE = 5880
say_only(TOTAL, PAY_TOTAL, CONFIRM_TEMPLE)
say_only(PARTIAL, PAY_PARTIAL)
reply(PAY_TOTAL, take=RELICS, service=RESET, when=f'PO={CORAILLEUR}')
reply(PAY_PARTIAL, take=RELICS, service=RESET_HIGH)

NO_SPELL_POTION, SPELL_POTION, ASK_SPELL_INGREDIENTS, ALL_SPELL_INGREDIENTS, PAY_SPELL = 4067, 4059, 3563, 4088, 3588
redirect(NO_SPELL_POTION, *((ready(rank, helped=False), SPELL_POTION) for rank in range(5)))
say(NO_SPELL_POTION, ASK_SPELL_INGREDIENTS)
reply(ASK_SPELL_INGREDIENTS, ALL_SPELL_INGREDIENTS)
redirect(ALL_SPELL_INGREDIENTS, *by_level(4084, 4085, 4086, 4087))
say_only(SPELL_POTION, PAY_SPELL)
reply(PAY_SPELL, take=RELICS, service=FORGET)

# ---------------------------------------------------------------- les temples, en doplons
ASK_SCROLLS, ASK_FORGET, ASK_RESET, ASK_SPELL, ASK_KEYRING, ASK_GEM, NOTHING = 7355, 6599, 7326, 6699, 6701, 6698, 6768
TRADE, TOO_POOR, ALL_DOPLOONS = 7108, 7519, range(10302, 10314)
FORGET_PRICE, SEVEN_OWN, ONE_OF_EACH = 7115, 6717, 6718
KEYRING, GUILDALOGEM, FIRST_DOPPLE_SPELL = 10207, 1575, 1901
say_only(TRADE, ASK_SCROLLS, ASK_FORGET, ASK_RESET, ASK_SPELL, ASK_KEYRING, ASK_GEM, NOTHING)
reply(ASK_FORGET, FORGET_PRICE)
say_only(FORGET_PRICE, SEVEN_OWN, ONE_OF_EACH)
reply(SEVEN_OWN, own=7, refused=TOO_POOR, service=FORGET)
reply(ONE_OF_EACH, take=[(doploon, 1) for doploon in ALL_DOPLOONS], refused=TOO_POOR, service=FORGET)
reply(ASK_RESET, TOTAL)
reply(CONFIRM_TEMPLE, own=1, refused=TOO_POOR, service=RESET)
breed_spells[ASK_SPELL] = {breed: FIRST_DOPPLE_SPELL + breed - 1 for breed in range(1, 13)}
reply(ASK_SPELL, own=7, refused=TOO_POOR,
      when='|'.join(f'(PG={breed}&SK!{spell})' for breed, spell in breed_spells[ASK_SPELL].items()))
reply(ASK_KEYRING, own=1, give=[(KEYRING, 1)], refused=TOO_POOR)
reply(ASK_GEM, own=7, give=[(GUILDALOGEM, 1)], refused=TOO_POOR)

# ---------------------------------------------------------------- Risette, en Incarnam : gratuit jusqu'au niveau 30
reply(7490, service=RESET, when='PL<31')
reply(7491, service=RESET_SPELLS, when='PL<31')

# ---------------------------------------------------------------- Amine et l'orbe reconstituant
ORB = 10563
shop_items.add(ORB)
reply(7453, 7465, when=f'PO={ORB}')
say_only(7468, 7263)
say_only(7469, 7264)
reply(7263, take=[(ORB, 1)], service=RESET)
reply(7264, take=[(ORB, 1)], service=RESET_HIGH)

# ---------------------------------------------------------------- Parcho, en zone Duty Free : tout s'essaie
YES, YES_PARTLY = 2433, 2902
reply(3706, 4215)
reply(3707, 4216)
reply(3708, service=FORGET)
say_only(4215, YES)
say_only(4216, YES_PARTLY)
reply(YES, service=RESET)
reply(YES_PARTLY, service=RESET_HIGH)
