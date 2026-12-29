package fr.emu129.application.port.in.npc;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

import fr.emu129.application.port.in.game.TeleportResult;
import fr.emu129.domain.monster.ArrangedFight;
import fr.emu129.domain.monster.SummonedMonster;

/** Ce que le client doit afficher après une étape du dialogue. */
public sealed interface DialogStep {

    /** Le PNJ pose une question ; ses textes sont dans le fichier lang « dialog » du client. */
    record Question(int npcActorId, int questionId, List<String> parameters, List<Integer> answers)
            implements DialogStep {

        public Question {
            parameters = List.copyOf(parameters);
            answers = List.copyOf(answers);
        }
    }

    /** Le dialogue est terminé. */
    record Ended() implements DialogStep {
    }

    /** La réponse a envoyé le joueur sur une autre carte ; le dialogue est terminé. */
    record Teleported(TeleportResult.Teleported destination) implements DialogStep {

        public Teleported {
            Objects.requireNonNull(destination, "destination");
        }
    }

    /** Le joueur demande à consulter son coffre : le dialogue est terminé, le coffre reste à ouvrir. */
    record BankRequested() implements DialogStep {
    }

    /**
     * Le PNJ lance ces monstres contre le joueur : le dialogue est terminé, le combat reste à engager.
     *
     * @param arrival carte où il se joue, que le client doit d'abord charger ; vide pour se battre sur place
     */
    record FightRequested(ArrangedFight fight, Optional<TeleportResult.Teleported> arrival) implements DialogStep {

        public FightRequested {
            Objects.requireNonNull(arrival, "arrival");
            Objects.requireNonNull(fight, "fight");
        }

        public FightRequested(List<SummonedMonster> monsters) {
            this(new ArrangedFight(monsters), Optional.empty());
        }
    }

    /**
     * Le joueur commence un jeu : le dialogue est terminé, le client doit jouer ce scénario.
     *
     * @param arrival carte où il se joue, que le client doit d'abord charger ; vide pour jouer sur place
     */
    record ScenarioRequested(int scenarioId, Optional<TeleportResult.Teleported> arrival) implements DialogStep {

        public ScenarioRequested {
            Objects.requireNonNull(arrival, "arrival");
        }
    }

    /** Rien à dire : PNJ absent de la carte, muet, ou réponse qui ne correspond pas à la question. */
    record Refused(String reason) implements DialogStep {

        public Refused {
            Objects.requireNonNull(reason, "reason");
        }
    }
}
