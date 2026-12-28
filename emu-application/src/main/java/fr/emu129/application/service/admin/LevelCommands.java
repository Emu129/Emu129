package fr.emu129.application.service.admin;

import static fr.emu129.application.service.admin.Replies.number;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

import fr.emu129.application.port.in.admin.ConsoleReply;
import fr.emu129.application.port.in.admin.ConsoleReply.ConsoleLine;
import fr.emu129.application.port.out.OnlinePlayer;
import fr.emu129.application.service.character.Progressions;
import fr.emu129.domain.character.Level;
import fr.emu129.domain.character.PlayerCharacter;

/** Commande de la console qui change le niveau d'un personnage. */
public final class LevelCommands implements ConsoleCommands {

    private final Progressions progressions;

    public LevelCommands(Progressions progressions) {
        this.progressions = Objects.requireNonNull(progressions, "progressions");
    }

    @Override
    public List<ConsoleCommand> commands() {
        return List.of(
                ConsoleCommand.of("LEVEL", "LEVEL <niveau> [personnage]",
                        "passer un personnage (toi par défaut) à un niveau ; en baissant, son équipement est retiré, "
                        + "ses caractéristiques et ses sorts repartent de zéro", this::changeLevel, "NIVEAU", "LVL"));
    }

    private ConsoleReply changeLevel(OnlinePlayer admin, List<String> arguments) {
        Optional<Integer> level = arguments.isEmpty() || arguments.size() > 2
                ? Optional.empty()
                : number(arguments.getFirst()).filter(value -> value >= Level.MIN && value <= Level.MAX);
        if (level.isEmpty()) {
            return ConsoleReply.of(ConsoleLine.error("Usage : LEVEL <niveau " + Level.MIN + " à " + Level.MAX
                    + "> [personnage]"));
        }
        Optional<PlayerCharacter> target = arguments.size() == 2
                ? progressions.findByName(arguments.get(1))
                : Optional.of(admin.character());
        if (target.isEmpty()) {
            return ConsoleReply.of(ConsoleLine.error("Aucun personnage nommé " + arguments.get(1) + "."));
        }
        return progressions.changeLevel(target.get().id(), new Level(level.get()))
                .map(LevelCommands::describe)
                .orElseGet(() -> ConsoleReply.of(ConsoleLine.error("Personnage introuvable.")));
    }

    private static ConsoleReply describe(Progressions.LevelChange change) {
        String name = change.after().name().value();
        int before = change.before().level().value();
        int after = change.after().level().value();
        if (before == after) {
            return ConsoleReply.of(ConsoleLine.info(name + " est déjà niveau " + after + "."));
        }
        StringBuilder text = new StringBuilder(name).append(" passe du niveau ").append(before)
                .append(" au niveau ").append(after);
        if (change.lowered()) {
            text.append(" : ").append(count(change.unequipped(), "objet retiré", "objets retirés"))
                    .append(", caractéristiques et sorts remis à zéro");
        } else if (!change.learned().isEmpty()) {
            text.append(" et apprend ").append(count(change.learned().size(), "sort", "sorts"));
        }
        return ConsoleReply.of(ConsoleLine.success(text.append('.').toString()));
    }

    private static String count(int amount, String singular, String plural) {
        return amount + " " + (amount > 1 ? plural : singular);
    }
}
