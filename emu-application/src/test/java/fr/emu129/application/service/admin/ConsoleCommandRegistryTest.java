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
        assertThat(registry.all()).extracting(ConsoleCommand::name).containsExactly("HELP", "JUMP", "DANCE", "fly");
        assertThat(registry.find("?").orElseThrow().action().run(null, List.of()).lines().getLast().text())
                .isEqualTo("fly <x> : essai");
    }

    @Test
    void aTakenNameIsRefusedAndChangesNothing() {
        assertThatThrownBy(() -> registry.add(command("hop"))).hasMessageContaining("HOP");
        assertThatThrownBy(() -> registry.add(command("SWIM", "help"))).hasMessageContaining("HELP");
        assertThat(registry.find("SWIM")).isEmpty();
        assertThat(registry.all()).hasSize(3);
    }

    @Test
    void aCommandNeedsAName() {
        assertThatThrownBy(() -> command(" ")).isInstanceOf(IllegalArgumentException.class);
    }
}
