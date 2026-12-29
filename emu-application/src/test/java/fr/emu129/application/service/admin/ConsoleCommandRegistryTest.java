package fr.emu129.application.service.admin;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.List;

import org.junit.jupiter.api.Test;

class ConsoleCommandRegistryTest {

    private final ConsoleCommandRegistry registry = new ConsoleCommandRegistry(List.of(
            () -> List.of(command("JUMP", "HOP"), command("DANCE"))));

    private static ConsoleCommand command(String name, String... aliases) {
        return ConsoleCommand.of(name, name + " <x>", "essai", (gameMaster, arguments) -> Replies.success(name), aliases);
    }

    @Test
    void aCommandAnswersToItsNameAndAliases() {
        assertThat(registry.find("hop")).hasValueSatisfying(found -> assertThat(found.name()).isEqualTo("JUMP"));
        assertThat(registry.find("Jump")).isEqualTo(registry.find("HOP"));
        assertThat(registry.find("fly")).isEmpty();
    }

    @Test
    void aCommandCanBeAddedLaterAndComesLastInHelp() {
        registry.add(command("fly"));

        assertThat(registry.find("FLY")).isPresent();
        assertThat(registry.all()).extracting(ConsoleCommand::name).containsExactly("HELP", "FOR", "JUMP", "DANCE", "fly");
        assertThat(registry.find("?").orElseThrow().action().run(null, List.of()).lines().getLast().text())
                .isEqualTo("fly <x> : essai");
    }

    @Test
    void aTakenNameIsRefusedAndChangesNothing() {
        assertThatThrownBy(() -> registry.add(command("hop"))).hasMessageContaining("HOP");
        assertThatThrownBy(() -> registry.add(command("SWIM", "help"))).hasMessageContaining("HELP");
        assertThat(registry.find("SWIM")).isEmpty();
        assertThat(registry.all()).hasSize(4);
    }

    @Test
    void theTargetCanComeBeforeTheCommand() {
        ConsoleCommand.Action target = registry.find("FOR").orElseThrow().action();
        registry.add(ConsoleCommand.of("GIVE", "GIVE <x> [y]", "essai",
                (gameMaster, arguments) -> Replies.success(String.join(",", arguments))));

        assertThat(target.run(null, List.of("Bob", "give", "500", "MAX"))).isEqualTo(Replies.success("500,MAX,Bob"));
        assertThat(target.run(null, List.of("Bob", "FLY", "1")))
                .isEqualTo(Replies.error("Commande inconnue : FLY. Tape HELP."));
        assertThat(target.run(null, List.of("Bob", "GIVE")).lines().getFirst().text()).startsWith("Usage : FOR");
    }

    @Test
    void aCommandNeedsAName() {
        assertThatThrownBy(() -> command(" ")).isInstanceOf(IllegalArgumentException.class);
    }
}
