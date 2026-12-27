"""La faux Maudite de Farle Ingalsse, et les enrôlements clandestins de Snori Nairb pour Bonta et Brâkmar."""
from .script import (by_dialog, client_quest, come_back, discover, mingling, reply, say, say_only, state, step_pays, talk,
                     visit)

FARLE, SNORI, AMAYIRO, OTO, MORRIE = 53, 1088, 180, 183, 1041

# --- La faux Maudite (245) : l'épée du Saigneur Guerrier et une Racine Huzohide font une faux.
CURSED_SWORD = 8993
FARMING_WORK, FARMING_JOB = 272, 270

talk(FARLE, 245, offer=4256, steps={440: 4258}, done=4260, when=f'PO={CURSED_SWORD}')
say(4256, 970, FARMING_WORK, FARMING_JOB)
reply(970, then=4257)
say(4257, 1695)
reply(1695, start=245)
say(4258, FARMING_WORK, FARMING_JOB)

# --- Snori Nairb enrôle, à Astrub, ceux que les deux cités attendent (447, 448), et promet monts et merveilles à ceux
# de l'autre camp (441, 442), qui doivent d'abord redevenir neutres chez Morrie Gane.
BONTA, BRAKMAR = 1, 2
AMAKNA_CASTLE_MILITIA = 10255
UNDERGROUND_PASSAGE = 936
# Il promet « une belle bourse remplie de kamas », sans que rien n'en dise la valeur.
PURSE = 1000
OTHER_CITIES, ADVANTAGES, DRAWBACKS, NEUTRAL_AGAIN = 6016, 6017, 6018, 6023
JOIN_BRAKMAR, JOIN_BONTA = 6028, 6033

client_quest(441, _883=(2610, 2611, 2612, 2613))
client_quest(447, _945=(2925, 2926))
discover(2610, UNDERGROUND_PASSAGE)
by_dialog(2611, 2614, 2925, 2927)
visit(MORRIE, 2612, 2615)
come_back(SNORI, 2613, 2616, 2926, 2928)
step_pays(883, PURSE)
step_pays(884, PURSE)

mingling.update((AMAYIRO, OTO))
talk(SNORI, 441, offer=6170, steps={883: 6172}, when=f'Ps={BONTA}')
talk(SNORI, 442, offer=6171, steps={884: 6173}, when=f'Ps={BRAKMAR}')
talk(SNORI, 447, steps={945: 6665})
talk(SNORI, 448, steps={946: 6667})

say_only(6169, OTHER_CITIES, NEUTRAL_AGAIN)
reply(OTHER_CITIES, then=6659)
reply(NEUTRAL_AGAIN, then=6662, when='Ps!0')
say(6662, 6024, 6025)
reply(6024, then=6663, compass=AMAKNA_CASTLE_MILITIA)
reply(6025)
say_only(6659, ADVANTAGES, DRAWBACKS, JOIN_BRAKMAR, JOIN_BONTA)
reply(ADVANTAGES, then=6660)
reply(DRAWBACKS, then=6661)
say(6660, 6030, JOIN_BRAKMAR, JOIN_BONTA)
reply(6030, then=6661)
say(6661, 6029, JOIN_BRAKMAR, JOIN_BONTA)
reply(6029, then=6660)
reply(JOIN_BRAKMAR, start=447, then=6665, when='Ps=0&Qf!447')
reply(JOIN_BONTA, start=448, then=6667, when='Ps=0&Qf!448')

say(6170, 6027, OTHER_CITIES, NEUTRAL_AGAIN)
reply(6027, start=441, then=6172)
say(6171, 6032, OTHER_CITIES, NEUTRAL_AGAIN)
reply(6032, start=442, then=6173)

# Chez les chefs des deux milices.
state(AMAYIRO, 448, 946, ('Qo!2927&Ps=0', 6178))
state(AMAYIRO, 442, 884, ('Qo!2614', 6178))
say(6178, 6034, 5387)
reply(6034, then=6668, complete=(2927,), raise_to=(BONTA, 0), when='Ps=0&Qa=448')
reply(5387, then=6175, complete=(2614,), when='Qa=442')
state(OTO, 447, 945, ('Qo!2925&Ps=0', 6177))
state(OTO, 441, 883, ('Qo!2611', 6174))
say(6177, 6035)
reply(6035, then=6666, complete=(2925,), raise_to=(BRAKMAR, 0))
say(6174, 5375)
reply(5375, then=6175, complete=(2611,))
