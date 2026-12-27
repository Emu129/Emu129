"""Petits travaux d'Incarnam : Potan et Poss'Ybel Nhin donnent du travail selon le métier appris du contremaître."""
from .script import asks_job, mingling, repeats_after, reply, say_only, talk

POTAN, IKUL, POSSYBEL = 848, 849, 850
LUMBERJACK, ALCHEMIST, FARMER, FISHER = 2, 26, 28, 36
# La base ne dit pas au bout de combien de temps l'ouvrage reprend : assez pour passer d'un métier à l'autre.
HOURS_BETWEEN_JOBS = 1
LATER, START_WORKSHOP = 3178, 3195

# métier : (récolte à livrer à Ikul et son étape, ce qu'en dit Potan, réponse qui accepte, fabrication et son étape)
JOBS = {LUMBERJACK: (175, 335, 3589, 3174, 176, 352), ALCHEMIST: (205, 381, 3592, 3177, 202, 378),
        FARMER: (206, 382, 3590, 3175, 203, 379), FISHER: (207, 383, 3591, 3176, 204, 380)}
mingling.add(POTAN)
for job, (harvest, harvest_step, order, accept, craft, craft_step) in JOBS.items():
    talk(POTAN, harvest, offer=order, steps={harvest_step: 3593}, finished=3594)
    say_only(order, accept, LATER)
    reply(accept, start=harvest)
    talk(IKUL, harvest, done=3605)
    talk(POSSYBEL, craft, offer=3606, steps={craft_step: 3607}, done=3608, finished=3609)
    for quest in (harvest, craft):
        asks_job(quest, job)
        repeats_after(quest, HOURS_BETWEEN_JOBS)
reply(LATER)
reply(START_WORKSHOP, start=[craft for *_, craft, _ in JOBS.values()])
