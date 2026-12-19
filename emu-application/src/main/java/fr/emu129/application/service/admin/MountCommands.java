package fr.emu129.application.service.admin;

import static fr.emu129.application.service.admin.Replies.error;
import static fr.emu129.application.service.admin.Replies.number;
import static fr.emu129.application.service.admin.Replies.success;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

import fr.emu129.application.port.in.admin.ConsoleReply;
import fr.emu129.application.port.out.OnlinePlayer;
import fr.emu129.application.service.character.Progressions;
import fr.emu129.application.service.mount.MountService;
import fr.emu129.domain.character.PlayerCharacter;

/** Commandes de la console sur la dragodinde équipée d'un personnage (toi par défaut, sinon par son nom). */
public final class MountCommands {

    private final MountService mounts;
    private final Progressions progressions;

    public MountCommands(MountService mounts, Progressions progressions) {
        this.mounts = Objects.requireNonNull(mounts, "mounts");
        this.progressions = Objects.requireNonNull(progressions, "progressions");
    }

    /** DDLEVEL &lt;niveau&gt; [personnage] : niveau de la dragodinde équipée. */
    ConsoleReply level(OnlinePlayer admin, List<String> arguments) {
        int max = mounts.maxLevel();
        Optional<Integer> level = arguments.isEmpty() || arguments.size() > 2 ? Optional.empty()
                : number(arguments.getFirst()).filter(value -> value >= 1 && value <= max);
        if (level.isEmpty()) {
            return error("Usage : DDLEVEL <niveau 1 à " + max + "> [personnage]");
        }
        Optional<PlayerCharacter> target = arguments.size() > 1
                ? progressions.findByName(arguments.get(1))
                : Optional.of(admin.character());
        if (target.isEmpty()) {
            return error("Aucun personnage nommé " + arguments.get(1) + ".");
        }
        String owner = target.get().name().value();
        return mounts.changeLevel(target.get().id(), level.get())
                .map(change -> success("La dragodinde " + change.after().name() + " de " + owner
                        + " passe du niveau " + change.before().level() + " au niveau " + change.after().level()
                        + "."))
                .orElseGet(() -> error(owner + " n'a pas de dragodinde équipée."));
    }

    /**
     * DDCHAMELEON [ON|OFF] [personnage] : rend caméléone la dragodinde équipée (elle prend les couleurs de son
     * cavalier), ou lui rend ses propres couleurs avec OFF.
     */
    ConsoleReply chameleon(OnlinePlayer admin, List<String> arguments) {
        List<String> rest = arguments;
        boolean chameleon = true;
        if (!rest.isEmpty() && (rest.getFirst().equalsIgnoreCase("ON") || rest.getFirst().equalsIgnoreCase("OFF"))) {
            chameleon = rest.getFirst().equalsIgnoreCase("ON");
            rest = rest.subList(1, rest.size());
        }
        if (rest.size() > 1) {
            return error("Usage : DDCHAMELEON [ON|OFF] [personnage]");
        }
        Optional<PlayerCharacter> target = rest.isEmpty()
                ? Optional.of(admin.character())
                : progressions.findByName(rest.getFirst());
        if (target.isEmpty()) {
            return error("Aucun personnage nommé " + rest.getFirst() + ".");
        }
        String owner = target.get().name().value();
        String state = chameleon ? " est maintenant caméléone : chevauchée, elle prend les couleurs de son cavalier."
                : " reprend ses propres couleurs.";
        return mounts.changeChameleon(target.get().id(), chameleon)
                .map(changed -> success("La dragodinde " + changed.name() + " de " + owner + state))
                .orElseGet(() -> error(owner + " n'a pas de dragodinde équipée."));
    }
}
