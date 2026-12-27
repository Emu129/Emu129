"""Suite de missions que donne le chef d'une milice, une par niveau d'alignement."""
from .script import reply, say, say_only, state, talk


class Missions:
    """
    city : camp ; giver : son chef ; accept : la réponse « Accepter la mission. » que partagent celles
    qui ne donnent rien au départ ; follows : {quête: quêtes dont une seule, finie, suffit pour qu'elle s'offre}.
    """

    def __init__(self, city, giver, accept, follows):
        self.city, self.giver, self.accept, self.follows = city, giver, accept, follows

    def mission(self, quest_id, question, *steps, waiting=None, giver=None, accept=None):
        """La quête s'offre à qui a fini la précédente ; pendant ces étapes, il redit la mission ou attend des nouvelles."""
        for rank, previous in enumerate(self.follows[quest_id]):
            talk(giver or self.giver, quest_id, offer=question, after=previous, when=f'Ps={self.city}',
                 steps={} if rank else {step: waiting or question for step in steps})
        say_only(question, accept or self.accept)

    def report(self, quest_id, step, question, answer, thanks, *objectives, needs='', npc_id=None, **effects):
        """Compte rendu : la question se pose une fois ces conditions remplies, et sa réponse remplit les objectifs."""
        when = f'Qa={quest_id}&{needs}' if needs else f'Qa={quest_id}'
        state(npc_id or self.giver, quest_id, step, (when, question))
        say(question, answer)
        reply(answer, thanks, complete=objectives, when=when, **effects)


def ask(quest_id, question, answer, then, *objectives, needs='', **effects):
    """Question du joueur à quelqu'un, le temps de la quête."""
    say(question, answer)
    reply(answer, then, complete=objectives, when=f'Qa={quest_id}&{needs}' if needs else f'Qa={quest_id}', **effects)
