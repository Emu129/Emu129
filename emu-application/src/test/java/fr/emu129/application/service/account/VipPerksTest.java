package fr.emu129.application.service.account;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import fr.emu129.application.fake.InMemoryCharacterRepository;
import fr.emu129.application.fake.InMemoryMapRepository;
import fr.emu129.application.fake.InMemoryPresence;
import fr.emu129.application.fake.RecordingConnection;
import fr.emu129.application.port.in.account.VipPerksUseCase.Perk;
import fr.emu129.application.port.out.OnlinePlayer;
import fr.emu129.application.service.rules.ServerRules;
import fr.emu129.application.service.vitality.Energies;
import fr.emu129.domain.account.AccountId;
import fr.emu129.domain.account.VipMembership;
import fr.emu129.domain.character.Breed;
import fr.emu129.domain.character.CharacterDraft;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.character.CharacterName;
import fr.emu129.domain.character.Colors;
import fr.emu129.domain.character.Energy;
import fr.emu129.domain.character.Gender;
import fr.emu129.domain.character.Kamas;
import fr.emu129.domain.character.Level;
import fr.emu129.domain.character.Progress;
import fr.emu129.domain.world.GameMap;
import fr.emu129.domain.world.MapCapabilities;
import fr.emu129.domain.world.MapCoordinates;
import fr.emu129.domain.world.MapPosition;
import fr.emu129.domain.world.Orientation;

class VipPerksTest {

    private static final int MAP = 7411;

    private final InMemoryMapRepository maps = new InMemoryMapRepository();
    private final InMemoryPresence presence = new InMemoryPresence();
    private final InMemoryCharacterRepository characters = new InMemoryCharacterRepository();
    private final CharacterId player;
    private VipMembership membership = VipMembership.UNLIMITED;
    private boolean inDungeon;
    private boolean inPrison;
    private boolean exchanging;

    VipPerksTest() {
        maps.saveAll(List.of(new GameMap(MAP, "v", "", 15, 17, MapCoordinates.UNKNOWN, "HhGaeaaaaa".repeat(479))));
        player = characters.add(new CharacterDraft(new AccountId(1), new CharacterName("Joueur"), Breed.IOP,
                Gender.MALE, new Level(1), new Progress(0, 0, 0), Colors.DEFAULT, Kamas.ZERO,
                new MapPosition(MAP, 100))).id();
        presence.place(new OnlinePlayer(characters.findById(player).orElseThrow(), Orientation.SOUTH_EAST,
                new RecordingConnection(), false));
    }

    private VipPerks perks(boolean bank, boolean zaap) {
        return new VipPerks(presence, maps, account -> membership, mapId -> inDungeon && mapId == MAP,
                online -> inPrison, id -> exchanging && id.equals(player), new ServerRules.AnywherePerks(bank, zaap));
    }

    private void assertRefused(Perk perk, String why) {
        assertThat(perks(true, true).refusal(player, perk)).hasValueSatisfying(reason ->
                assertThat(reason).startsWith("Impossible d'ouvrir ").endsWith(" " + why + "."));
    }

    @ParameterizedTest
    @EnumSource(Perk.class)
    void onlyAVipMayUseThem(Perk perk) {
        assertThat(perks(true, true).refusal(player, perk)).isEmpty();

        membership = VipMembership.NONE;
        assertThat(perks(true, true).refusal(player, perk)).contains("Réservé aux abonnés VIP.");
    }

    @ParameterizedTest
    @EnumSource(Perk.class)
    void neverHelpsOutOfTrouble(Perk perk) {
        exchanging = true;
        assertRefused(perk, "pendant un échange");
        inPrison = true;
        assertRefused(perk, "en prison");
        inDungeon = true;
        assertRefused(perk, "dans un donjon");
        new Energies(characters, presence).change(player, Energy.of(0));
        assertRefused(perk, "avant d'être revenu à la vie");
        presence.place(presence.find(player).orElseThrow().enteringFight());
        assertRefused(perk, "en combat");
    }

    @Test
    void zaapsObeyTheMapsThatForbidTeleportingExceptInIncarnam() {
        maps.restrict(MAP, new MapCapabilities(63));
        assertRefused(Perk.ZAAP, "depuis cette carte");
        assertThat(perks(true, true).refusal(player, Perk.BANK)).isEmpty();

        maps.place(MAP, "Champs", "Incarnam", "Zone de départ");
        assertThat(perks(true, true).refusal(player, Perk.ZAAP)).isEmpty();
    }

    @Test
    void aServerMayOfferOnlyOneOfThem() {
        assertThat(perks(false, true).refusal(player, Perk.ZAAP)).isEmpty();
        assertThat(perks(false, true).refusal(player, Perk.BANK))
                .contains("Impossible d'ouvrir la banque à distance sur ce serveur.");
        assertThat(perks(true, false).refusal(player, Perk.BANK)).isEmpty();
        assertThat(perks(true, false).refusal(player, Perk.ZAAP))
                .contains("Impossible d'ouvrir les zaaps à distance sur ce serveur.");
    }

    @Test
    void someoneWhoLeftTheGameOpensNothing() {
        assertThat(perks(true, true).refusal(new CharacterId(99), Perk.BANK)).isPresent();
    }
}
