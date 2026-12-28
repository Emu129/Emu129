package fr.emu129.domain.chat;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import fr.emu129.domain.item.ItemConditions;
import fr.emu129.domain.world.MapPosition;

class CustomCommandTest {

    private static CustomCommand command(String name, String script, int price) {
        return new CustomCommand(name, "", CommandAction.parseAll(script), ItemConditions.NONE, price);
    }

    @Test
    void readsItsActionsInOrder() {
        CustomCommand shop = command("shop", " teleport 10114  239 ; MESSAGE Bons achats ! ;MESSAGE À bientôt;", 0);

        assertThat(shop.destination()).contains(new MapPosition(10114, 239));
        assertThat(shop.messages()).isEqualTo(List.of("Bons achats !", "À bientôt"));
        assertThat(command("info", "MESSAGE Bonjour", 5).destination()).isEmpty();
    }

    @ParameterizedTest
    @ValueSource(strings = {"", " ; ", "DANCE", "TELEPORT", "TELEPORT 10114", "TELEPORT 1 2 3", "TELEPORT a b",
        "TELEPORT -1 2", "MESSAGE", "TELEPORT 1 2; TELEPORT 3 4"})
    void rejectsMalformedScripts(String script) {
        assertThatIllegalArgumentException().isThrownBy(() -> command("shop", script, 0));
    }

    @Test
    void rejectsNamesNobodyCouldTypeAndNegativePrices() {
        assertThatIllegalArgumentException().isThrownBy(() -> command(" ", "MESSAGE a", 0));
        assertThatIllegalArgumentException().isThrownBy(() -> command("duty free", "MESSAGE a", 0));
        assertThatIllegalArgumentException().isThrownBy(() -> command("shop", "MESSAGE a", -1));
    }
}
