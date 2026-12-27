"""Ordres de Bonta et de Brâkmar : y entrer au niveau d'alignement 20, puis y monter en rang aux niveaux 40 et 60."""
from .script import (bring, come_back, by_dialog, defeat, defeat_there, discover, drop, escort, greet, greets_with, leave, npc,
                     place, quest, redirect, reply, say, say_only, sell, state, step_gives, talk, trial, ONGOING)

GUILDALOGEM, AUBERGINE = 1575, 2331
LEAVING = 2833
JERHYN, ELVIANA, EBRU = 305, 680, 679       # Coeur Vaillant, Esprit Salvateur, Oeil Attentif
KAFFRA, DIVAD, LEDROB = 310, 684, 683       # Coeur Saignant, Esprit Malsain, Oeil Putride
MERLAN, SANTHO, EMIA, SETAG = 1010, 1042, 558, 41
TERRA_SOUL, TERRA_TIBYA, SPY, MAC_RONALD, TERRA_COGITA, RENEGADE, LIBRARIAN = 1043, 1046, 1047, 1048, 1049, 1050, 768
BONTA_CELL, BRAKMAR_CELL = 8316, 8320       # fond de chaque prison
BONTA_LIBRARY, BRAKMAR_LIBRARY = 8729, 8730
OAT_FIELD, TOMB, ENUTROF_TEMPLE = 2875, 45, 725

# Ces PNJ n'ont qu'un nom dans les données : leur dessin est celui de leurs semblables.
npc(TERRA_SOUL, 'Âme de Terra Tibya', 31, 1, 5588)
npc(TERRA_TIBYA, 'Terra Tibya', 31, 1, 5654)
npc(SPY, 'Espionne Brâkmarienne', 9012, 1)
npc(MAC_RONALD, 'Mac Ronald', 9004, 0, 5566)
npc(TERRA_COGITA, 'Terra Cogita', 30, 0, 5610)
npc(RENEGADE, 'Renégat bontarien', 1192)
npc(LIBRARIAN, 'Marcelle Rouste', 9013, 1, 402)
place(TERRA_SOUL, BRAKMAR_CELL)
place(TERRA_TIBYA, BRAKMAR_CELL)
place(SPY, 6690)
place(MAC_RONALD, OAT_FIELD)
place(RENEGADE, BONTA_CELL)
place(LIBRARIAN, BONTA_LIBRARY)

# ---------------------------------------------------------------- entrer dans un ordre, en sortir
say_only(LEAVING, 4661, 4662)
reply(4661, take=[(GUILDALOGEM, 1)], leave_order=True, when='AO>0')
reply(4662)


def master(npc_id, city, order, welcome, others, ranks):
    """
    Accueil d'un maître d'ordre.

    welcome : ce qu'il dit à qui peut entrer dans l'ordre ; others : [(condition, question)] pour ceux qui ne le
    peuvent pas ; ranks : une question par rang, le dernier valant pour les suivants
    """
    greets_with(npc_id, welcome)
    members = [(f'AO={order}&AR={rank}' if rank < len(ranks) else f'AO={order}&AR>{rank - 1}', question)
               for rank, question in enumerate(ranks, 1)]
    redirect(welcome, *members, *others, (f'Ps!{city}|AO!0', others[-1][1]))


BONTA_OTHERS = (('Ps=1&AO=0&Pa<20', 1192), ('Ps!1', 2831))
master(JERHYN, 1, 2, 1191, BONTA_OTHERS, (1213, 2912, 2913))
master(ELVIANA, 1, 3, 2840, BONTA_OTHERS, (2839, 2922, 2923))
master(EBRU, 1, 4, 2835, BONTA_OTHERS, (2836, 2917, 2918))
BRAKMAR_OTHERS = (('Ps=2&AO=0&Pa<20', 1212), ('Ps=1', 1210), ('Ps!2', 1211), ('AO>0', 2861))
master(KAFFRA, 2, 6, 1214, BRAKMAR_OTHERS, (5710, 5646, 5710))
master(DIVAD, 2, 7, 2863, BRAKMAR_OTHERS, (2864, 5648, 2864))
master(LEDROB, 2, 8, 2862, BRAKMAR_OTHERS, (5693, 5660, 5693))
say_only(1192)
say_only(1210)
say_only(2861)

# Questions d'un membre : l'épreuve du rang suivant, et la sortie.
RISING = {1213: (2446, 2444), 2912: (2557, 2558), 2913: (4934,),
          2839: (2462, 4665), 2922: (4731, 4791), 2923: (4821,),
          2836: (2457, 4666), 2917: (2559, 4790), 2918: (4923,),
          5710: (2492, 4660), 5646: (4788, 4787),
          2864: (2493, 4664), 5648: (4793, 4792),
          5693: (4713, 4663), 5660: (4805, 4804)}
for question, replies in RISING.items():
    say_only(question, *replies)
    reply(replies[-1], LEAVING, when='AO>0')

RANKS = {433: 2, 109: 3, 120: 4, 434: 7, 111: 8, 121: 9, 435: 13, 110: 14, 122: 15,
         436: 19, 112: 20, 123: 21, 437: 24, 114: 25, 124: 26, 438: 29, 113: 30, 125: 31}
for quest_id, specialization in RANKS.items():
    trial(quest_id, specialization)


def apply_for(answer, mission, accept, quest_id, level, rank, **effects):
    """« Devenir… » : le maître expose l'épreuve à qui a le niveau, puis la confie."""
    reply(answer, mission, when=f'AR={rank}&Pa>{level - 1}&Qa!{quest_id}')
    say_only(mission, accept)
    reply(accept, start=quest_id, when=f'Qa!{quest_id}', **effects)


# Aucun monstre ni marchand n'a d'aubergine : les marchands de fruits en vendent.
for grocer in (115, 236, 237, 502):
    sell(grocer, AUBERGINE)


# Bonta : ramener le badge du greffier, parti noyer son chagrin.
def clerk_errand(npc_id, quest_id, step, objective, welcome, replies, mission, accept, final, join, clerk, plea, taking,
                 badge):
    say_only(welcome, *replies)
    reply(replies[0], mission, when=f'Qa!{quest_id}')
    say_only(mission, accept, 890)
    reply(accept, start=quest_id, when=f'Qa!{quest_id}')
    talk(npc_id, quest_id, carrying={(step, badge): final}, steps={step: mission})
    say_only(final, join, 890)
    reply(join, take=[(badge, 1)], complete=[objective], when=f'PO={badge}&AO=0')
    talk(clerk, quest_id, steps={step: plea})
    say_only(plea, taking)
    reply(taking, give=[(badge, 1)], unless=badge)


for hesitation in (890, 2453, 2461):
    reply(hesitation, 1198)
say_only(1198)
for question in (2447, 2454, 2460):
    reply(question, 1190)
reply(2448, 1187)
reply(2459, 1189)
reply(2452, 1188)
for about in (1187, 1188, 1189, 1190):
    say_only(about)
clerk_errand(JERHYN, 433, 792, 1703, 1191, (884, 2448, 2447, 890), 1199, 887, 1204, 895, 307, 1205, 896, 2108)
clerk_errand(ELVIANA, 434, 793, 1704, 2840, (2458, 2459, 2460, 2461), 1201, 888, 1202, 891, 309, 1209, 898, 2109)
clerk_errand(EBRU, 435, 794, 1705, 2835, (2451, 2452, 2454, 2453), 1200, 889, 1203, 893, 308, 1207, 897, 2110)


# Brâkmar : un trophée suffit.
def trophy(npc_id, quest_id, step, objective, welcome, join, mission, giving, item, thanks):
    say_only(welcome, join)
    reply(join, mission, start=quest_id, when=f'Qa!{quest_id}')
    talk(npc_id, quest_id, steps={step: mission})
    say_only(mission, giving)
    reply(giving, thanks, take=[(item, 1)], complete=[objective], when=f'PO={item}&AO=0')
    say_only(thanks)


trophy(KAFFRA, 436, 795, 1706, 1214, 906, 1216, 916, 310, 1218)
trophy(DIVAD, 437, 796, 1707, 2863, 2491, 1217, 914, 409, 1219)
trophy(LEDROB, 438, 797, 1708, 2862, 2490, 1215, 911, 2056, 1220)

# Ces objets se donnent en réponse à une question, pas dès l'accueil.
by_dialog(1706, 1707, 1708, 1639, 1640, 1641, 1642, 2948, 412, 1649, 1650, 1629, 1655, 433, 1674, 1675, 1680, 2953, 2957,
          2958, 2959, 2960)

# ---------------------------------------------------------------- 109 « Apprentissage : Ecuyer »
POTION, SPELL = 9535, 9536
INGREDIENTS = [(7059, 40), (300, 20), (519, 20), (6736, 10), (1462, 2)]
quest(109, 'Apprentissage : Ecuyer',
      (195, 'Ecuyer, Palefrenier, même combat.', 50000, 0, [
          (413, 1, MERLAN, None, None, 1), (1639, 3, MERLAN, 7059, None, 40), (1640, 3, MERLAN, 300, None, 20),
          (1641, 3, MERLAN, 519, None, 20), (1642, 3, MERLAN, 6736, None, 10), (2948, 3, MERLAN, 1462, None, 2),
          (1643, 4, None, None, None, 1), (2947, 1, MAC_RONALD, None, None, 1), (2965, 1, SANTHO, None, None, 1),
          (1644, 9, JERHYN, None, None, 1)]))
apply_for(2446, 2834, 2463, 109, 40, 1)
talk(JERHYN, 109, steps={195: 5552}, done=5554)
redirect(5554, ('PS=1', 5604))
say_only(5554)
say_only(5552, 4679)
reply(4679, 5553)
talk(MERLAN, 109, steps={195: 5555})
say_only(5555, 6085, 4689, 4719)
reply(6085, 5556, complete=[413], when='Qa=109&PO!9536')
say_only(5556, 4682)
reply(4682, 5557, take=INGREDIENTS, give=[(POTION, 1), (SPELL, 1)], complete=[1639, 1640, 1641, 1642, 2948],
      when='Qa=109&Qo!1639')
discover(1643, OAT_FIELD)
talk(MAC_RONALD, 109, steps={195: 4756})
say_only(4756, 6086)
reply(6086, 6708, take=[(POTION, 1), (SPELL, 1)], complete=[2947], when=f'Qa=109&PO={SPELL}')
state(SANTHO, 109, 195, ('Qo=2947', 5576))
say_only(5576, 6109, 4701, 4702, 4703, 4704, 4705, 6090)
reply(6109, 6724, complete=[2965], when='Qa=109')

# ---------------------------------------------------------------- 110 « Apprentissage : Espion »
FIDJI, LETTER, MANGER = 766, 10103, 7616
quest(110, 'Apprentissage : Espion',
      (196, "Dans la peau d'un espion.", 50000, 1000, [
          (411, 0, None, None, None, 1), (1645, 1, EBRU, None, None, 1), (1646, 1, MERLAN, None, None, 1),
          (1647, 1, MAC_RONALD, None, None, 1), (1648, 9, EBRU, None, None, 1)]))
apply_for(2457, 2838, 2464, 110, 40, 1, give=[(LETTER, 1)], unless=LETTER)
talk(SPY, 110, steps={196: 5558})
say_only(5558, 4683)
reply(4683, complete=[411])
talk(EBRU, 110, steps={196: 5559}, done=5567)
say_only(5559, 4684, 4685, 4686, 4687, 4688)
for wrong in (4684, 4685, 4686, 4687):
    reply(wrong, 5560)
reply(4688, 5561, complete=[1645], when='Qo=411')
state(MERLAN, 110, 196, ('Qo=1645', 5555))
reply(4689, 5562, complete=[1646], when='Qa=110')
state(MAC_RONALD, 110, 196, ('Qo=1646', 5563))
say_only(5563, 4690)
reply(4690, 5564, complete=[1647])
# La lettre de Fidji Merline, dont la quête ne parle pas au journal.
talk(FIDJI, 110, steps={196: 6777})
say_only(6777, 6124)
reply(6124, 6778, take=[(LETTER, 1), (MANGER, 4), (AUBERGINE, 40)], when=f'PO={LETTER}')

# ---------------------------------------------------------------- 111 « Apprentissage : Apprenti »
PHOENIX_BLOOD, POWDER, LEAR, FORCED_POTION, BOOK = 1741, 519, 9528, 9529, 9537
quest(111, 'Apprentissage : Apprenti',
      (197, 'Levez-vous et marchez.', 50000, 0, [
          (412, 3, ELVIANA, BOOK, None, 1), (2946, 1, LIBRARIAN, None, None, 1),
          (1649, 3, ELVIANA, PHOENIX_BLOOD, None, 1), (1650, 3, ELVIANA, POWDER, None, 15),
          (1651, 0, None, None, None, 1), (1652, 0, None, None, None, 1), (1653, 9, ELVIANA, None, None, 1)]))
apply_for(2462, 2841, 2252, 111, 40, 1)
say_only(402, 4698)
reply(4698, 5575, give=[(BOOK, 1)], complete=[2946], when=f'Qa=111&(PO!{BOOK}|Qo!2946)')
state(ELVIANA, 111, 197, ('Qo=1649', 5573), ('Qo=412', 5571))
talk(ELVIANA, 111, steps={197: 5569}, done=5574)
say_only(5569, 4695)
reply(4695, 5570, take=[(BOOK, 1)], complete=[412], when=f'PO={BOOK}')
say_only(5571, 4696)
reply(4696, 5572, take=[(PHOENIX_BLOOD, 1), (POWDER, 15), (LEAR, 1)], give=[(FORCED_POTION, 1)],
      complete=[1649, 1650, 1651])
say_only(5573)
for tree in (650, 651):
    drop(tree, LEAR, percent=10)
talk(RENEGADE, 111, steps={197: 6725})
say_only(6725, 4738)
reply(4738, take=[(FORCED_POTION, 1)], complete=[1652], when=f'PO={FORCED_POTION}')

# ---------------------------------------------------------------- 112 « Apprentissage : Surineur »
STINGING_POISON, SEED, HUNGRY_SUNFLOWER = 1461, 2150, 799
apply_for(2492, 2865, 4699, 112, 40, 1)
talk(SANTHO, 112, steps={200: 5576})
reply(4701, 5577, when='Qa=112&Qo!416')
reply(4702, 5578, when='Qa=112&Qo!416')
reply(4703, 5579, kamas=100, when='Qa=112&Qo!416')
reply(4704, 5580, kamas=1000, when='Qa=112&Qo!416')
reply(4705, 5581, kamas=2000, complete=[416], when='Qa=112&Qo!416')
say(2342, 6088)
reply(6088, 6709, kamas=3000, complete=[2950], when='Qa=112&Qo=416&Qo!2950')
leave(2951, STINGING_POISON, 7453, quantity=5)
# Rapporter son âme attend la capture d'âmes : le vaincre suffit.
defeat(2952, HUNGRY_SUNFLOWER)
reply(6090, 6711, complete=[2949], when='Qa=112&Qo=2950&Qo=2951&Qo=2952')
talk(KAFFRA, 112, steps={200: 5582, 782: 5584})
say_only(5582, 4707)
reply(4707, 5583, complete=[1628], when='Qo=2949')
say_only(5584, 4708)
reply(4708, 5585, take=[(SEED, 20)], complete=[1629])

# ---------------------------------------------------------------- 113 « Apprentissage : Espion Sombre »
FINCHE, GREEN_DYE, ALTERED_SEED = 188, 1687, 9551
apply_for(4713, 5592, 4714, 113, 40, 1)
talk(FINCHE, 113, steps={198: 5593})
say_only(5593, 4715)
reply(4715, 5594, complete=[414])
talk(MERLAN, 113, steps={198: 5595, 783: 5555})
say_only(5595, 4716)
reply(4716, complete=[1630])
reply(4719, 5599, when='Qa=113')
say_only(5599, 4720)
reply(4720, take=[(ALTERED_SEED, 20)], complete=[1632])
state(LEDROB, 113, 198, ('Qo=1631', 6712))
talk(LEDROB, 113, steps={198: 5596, 783: 5601})
say_only(5596, 4717)
reply(4717, 5597, complete=[1631], when='Qo=1630')
say_only(6712, 6091)
reply(6091, 5598, take=[(STINGING_POISON, 2), (GREEN_DYE, 1)], give=[(ALTERED_SEED, 20)], complete=[1680, 2953])
say_only(5601, 4721)
reply(4721, 5602, complete=[1633], when='Qo=1632')
redirect(5602, ('PS=1', 5603))

# ---------------------------------------------------------------- 114 « Apprentissage : Apprenti Sombre »
NOTES = 10091
quest(114, 'Apprentissage : Apprenti Sombre',
      (199, 'Lève-toi et marche.', 0, 0, [(415, 0, None, None, None, 1)]),
      (787, "J'ai dit : Lève-toi et marche !", 50000, 0, [
          (1634, 3, DIVAD, PHOENIX_BLOOD, None, 1), (1635, 3, DIVAD, POWDER, None, 5), (1636, 0, None, None, None, 1),
          (1637, 1, TERRA_SOUL, None, None, 1), (1638, 9, DIVAD, None, None, 1)]))
reply(2493, 2866, when='AR=1&Pa>39&Qa!114')
say_only(2866, 4709)
reply(4709, 5586, start=114, when='Qa!114')
discover(415, BRAKMAR_LIBRARY)
step_gives(199, (NOTES, 1))
bring(1636, DIVAD, LEAR)
talk(DIVAD, 114, steps={199: 5586, 787: 5589}, done=5590)
state(TERRA_SOUL, 114, 787, ('Qo=1634&Qo=1635&Qo=1636', 5587))
say_only(5587, 4710, 4711)
reply(4710, 5591, take=[(NOTES, 1)], complete=[1637], when='Qa=114')
reply(4711, 5588)

# ---------------------------------------------------------------- 120 « Apprentissage : Chevalier de l'Espoir »
GOLD, COGITA, BWORK_CAMP = 745, 10077, 1656
apply_for(2557, 2916, 4724, 120, 60, 2)
say_only(103, 4725, 4807)
reply(4725, 5606, complete=[1654], when='Qa=120')
say_only(5606, 4726)
reply(4726, 5607, take=[(GOLD, 5)], complete=[1655])
discover(1656, BWORK_CAMP)
place(TERRA_COGITA, BWORK_CAMP)
place(TERRA_COGITA, ENUTROF_TEMPLE)
greet(TERRA_COGITA, 120, ONGOING, 'ONGOING', 5610, step_id=784, map_id=BWORK_CAMP)
greet(TERRA_COGITA, 120, ONGOING, 'ONGOING', 5613, step_id=784, map_id=ENUTROF_TEMPLE)
say_only(5610, 4727)
reply(4727, 5611, when='Qa=120&Qo=1655')
say_only(5611, 4728)
reply(4728, 5612)
say_only(5612, 6106)
reply(6106, 5613, complete=[1657])
say_only(5613, 6108)
reply(6108, give=[(COGITA, 1)], unless=COGITA, complete=[2962], when='Qo=1657')
escort(2963, COGITA, TOMB)
talk(JERHYN, 120, steps={784: 5614})
say_only(5614, 4730)
reply(4730, 5615, take=[(COGITA, 1)], complete=[1658], when=f'PO={COGITA}&Qo=2963')

# ---------------------------------------------------------------- 121 « Apprentissage : Adepte des Ecrits »
ENI, SCARALEAF_EXIT = 1045, 9785
apply_for(4731, 5616, 4732, 121, 60, 2)
state(RENEGADE, 121, 785, ('Qo=2956', 5622))
talk(RENEGADE, 121, steps={785: 5618})
redirect(5618, ('PS=1', 5617))
say_only(5617, 4733)
say_only(5618, 4733)
reply(4733, 5619, complete=[1659])
say_only(5622, 4736)
reply(4736, complete=[1662])
state(ELVIANA, 121, 785, ('Qo=1662', 5620), ('Qo=2954', 6714), ('Qo=1661', 5620))
talk(ELVIANA, 121, steps={785: 5620})
say_only(5620, 4737, 6094, 4735)
reply(4735, 5621, complete=[1660], when='Qo=1659&Qo!1660')
reply(6094, 6714, complete=[2954], when='Qo=1661&Qo!2954')
reply(4737, 5623, complete=[1663], when='Qo=1662')
state(ENI, 121, 785, ('Qo=1660&Qo!1661', 5642))
say_only(5642, 4782)
reply(4782, 5644, complete=[1661])
place(ENI, SCARALEAF_EXIT)
greet(ENI, 121, ONGOING, 'ONGOING', 6715, step_id=785, map_id=SCARALEAF_EXIT, expression='Qo=2954')
say_only(6715, 6095)
reply(6095, 6716, complete=[2955])
say(91, 6096)
reply(6096, 6717, complete=[2956], when='Qa=121&Qo=2955')

# ---------------------------------------------------------------- 122 « Apprentissage : Chasseur de Renégats »
BISHOM, TRAITOR, LEADER, LEADER_BADGE = 255, 1233, 2670, 9539
HIDEOUTS = (12061, 1315, 1129)
apply_for(2559, 2921, 4812, 122, 60, 2)
say(1080, 4813)
reply(4813, 5669, complete=[1667], when='Qa=122')
for hideout in HIDEOUTS:
    place(RENEGADE, hideout)
greet(RENEGADE, 122, ONGOING, 'ONGOING', 5670, step_id=786, map_id=HIDEOUTS[0], expression='Qo=1667&Qo!1669')
greet(RENEGADE, 122, ONGOING, 'ONGOING', 5672, step_id=786, map_id=HIDEOUTS[1], expression='Qo=1669&Qo!1671')
greet(RENEGADE, 122, ONGOING, 'ONGOING', 5674, step_id=786, map_id=HIDEOUTS[2], expression='Qo=1671')
say_only(5670, 4814)
reply(4814, 5671, complete=[1668], when='Qa=122')
say_only(5671, 4816)
reply(4816, fight=[(TRAITOR, 1), (TRAITOR, 2), (TRAITOR, 3)])
defeat_there(1669, TRAITOR, 3, HIDEOUTS[0])
say_only(5672, 4818)
reply(4818, complete=[1670], fight=[(TRAITOR, 3), (TRAITOR, 4), (TRAITOR, 5)])
defeat_there(1671, TRAITOR, 3, HIDEOUTS[1])
say_only(5674, 6112)
reply(6112, complete=[1672], fight=[(LEADER, 3)])
talk(EBRU, 122, steps={786: 5675}, done=5676)

# ---------------------------------------------------------------- 123 « Apprentissage : Chevalier du Désespoir »
apply_for(4788, 5647, 4789, 123, 60, 2)
discover(435, 11989)
come_back(KAFFRA, 436)
talk(KAFFRA, 123, steps={210: 5677}, done=5678)

# ---------------------------------------------------------------- 124 « Apprentissage : Adepte des Douleurs »
TONGUE, ROD, ENCHANTED_WELL = 9531, 9530, 12168
quest(124, 'Apprentissage : Adepte des Douleurs',
      (209, 'Le secret de Terra Tibya.', 200000, 0, [
          (434, 1, TERRA_TIBYA, None, None, 1), (1664, 1, DIVAD, None, None, 1), (1665, 0, None, None, None, 1),
          (2968, 0, None, None, None, 1), (2969, 1, TERRA_TIBYA, None, None, 1), (1666, 1, DIVAD, None, None, 1)]))
apply_for(4793, 5649, 4794, 124, 60, 2)
talk(TERRA_TIBYA, 124, steps={209: 5651})
redirect(5651, ('PS=1', 5653))
say_only(5651, 4796, 4801)
say_only(5653, 4796, 4801)
reply(4796, 5652, when='Qo!434')
say_only(5652, 4848)
reply(4848, 5654, complete=[434])
state(DIVAD, 124, 209, ('Qo=2969', 5658), ('Qo=1664', 5658), ('Qo=434', 5655))
talk(DIVAD, 124, steps={209: 5658})
say_only(5655, 4800)
reply(4800, 5656, give=[(ROD, 1)], complete=[1664])
escort(1665, TONGUE, ENCHANTED_WELL)
escort(2968, TONGUE, ENCHANTED_WELL)
reply(4801, 5657, take=[(TONGUE, 1)], complete=[2969], when=f'Qo=2968&PO={TONGUE}')
say_only(5658, 4803)
reply(4803, 5659, take=[(ROD, 1)], complete=[1666], when='Qo=2969')

# ---------------------------------------------------------------- 125 « Apprentissage : Chasseur d'Âmes »
TOOTH, OIL, SOUL_STONE, COCKTAIL, PALM = 2252, 397, 9533, 10082, 1067
RITUAL = [(7334, 1), (2455, 4), (7537, 4), (AUBERGINE, 4), (COCKTAIL, 1)]
apply_for(4805, 5661, 4806, 125, 60, 2)
reply(4807, 5662, take=[(GOLD, 5), (TOOTH, 10), (OIL, 1)], complete=[433, 1674, 1675], when='Qa=125&Qo!433')
talk(LEDROB, 125, steps={208: 5663})
say_only(5663, 4808, 4811)
reply(4808, 5664, complete=[1676], when='Qo=433&Qo!1676')
reply(4811, 5668, complete=[1679], when='Qo=1678')
state(DIVAD, 125, 208, ('Qo=1676', 5665))
say_only(5665, 4809, 6100)
reply(4809, 5666, complete=[1677], when='Qo!1677')
reply(6100, 6721, take=RITUAL, give=[(SOUL_STONE, 1)], complete=[2957, 2958, 2959, 2960, 2972],
      when='Qo=1677&Qo!2957')
drop(PALM, COCKTAIL, 125, 20)
discover(2961, 8472)
leave(1678, SOUL_STONE, TOMB)
