package fr.emu129.application.service.shop;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;

import org.junit.jupiter.api.Test;

import fr.emu129.application.fake.FixedExperience;
import fr.emu129.application.fake.InMemoryCharacterRepository;
import fr.emu129.application.fake.InMemoryGuildRepository;
import fr.emu129.application.fake.InMemoryInventoryRepository;
import fr.emu129.application.fake.InMemoryMapRepository;
import fr.emu129.application.fake.InMemoryOgrineLedger;
import fr.emu129.application.fake.InMemoryPresence;
import fr.emu129.application.fake.TestClock;
import fr.emu129.application.port.in.shop.GuildRenamingUseCase.LedGuild;
import fr.emu129.application.port.in.shop.ShopReceipt;
import fr.emu129.application.port.in.shop.ShopReceipt.Outcome;
import fr.emu129.application.service.account.ogrine.OgrineTill;
import fr.emu129.application.service.guild.GuildAdministration;
import fr.emu129.application.service.guild.GuildService;
import fr.emu129.application.service.item.Inventories;
import fr.emu129.application.service.vitality.Lives;
import fr.emu129.domain.account.AccountId;
import fr.emu129.domain.account.ogrine.OgrineMovement;
import fr.emu129.domain.account.ogrine.OgrineReason;
import fr.emu129.domain.character.Breed;
import fr.emu129.domain.character.CharacterDraft;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.character.CharacterName;
import fr.emu129.domain.character.Colors;
import fr.emu129.domain.character.Gender;
import fr.emu129.domain.character.Kamas;
import fr.emu129.domain.character.Level;
import fr.emu129.domain.character.Progress;
import fr.emu129.domain.world.MapPosition;

class GuildRenamingTest {

    private static final AccountId PLAYER = new AccountId(1);
    private static final AccountId OTHER = new AccountId(2);

    private final InMemoryPresence presence = new InMemoryPresence();
    private final InMemoryCharacterRepository characters = new InMemoryCharacterRepository();
    private final TestClock clock = new TestClock();
    private final InMemoryGuildRepository guilds = new InMemoryGuildRepository();
    private final InMemoryOgrineLedger ledger = new InMemoryOgrineLedger();
    private final GuildAdministration administration = new GuildAdministration(new GuildService(presence, guilds,
            characters, new Inventories(new InMemoryInventoryRepository(), characters, presence, new FixedExperience(),
            new Lives(characters, presence, clock)), new InMemoryMapRepository(), new FixedExperience(), id -> 0,
            Runnable::run, clock), guilds, characters, Runnable::run);
    private final GuildRenaming renaming = selling(1000);

    private GuildRenaming selling(long price) {
        return new GuildRenaming(characters, administration, new OgrineTill(ledger, Runnable::run, clock), price);
    }

    private CharacterId character(AccountId account, String name) {
        return characters.add(new CharacterDraft(account, new CharacterName(name), Breed.IOP, Gender.MALE, new Level(1),
                new Progress(0, 0, 0), Colors.DEFAULT, Kamas.ZERO, new MapPosition(7411, 224))).id();
    }

    private void earn(long amount) {
        ledger.record(PLAYER, new OgrineMovement(Instant.EPOCH, amount, OgrineReason.WHEEL, ""));
    }

    private ShopReceipt rename(String leader, String newName) {
        return renaming.rename(PLAYER, leader, newName);
    }

    @Test
    void theLeaderRenamesItsGuild() {
        CharacterId leader = character(PLAYER, "Alpha");
        administration.found("Les Bouftous", leader);
        earn(2500);
        assertThat(renaming.offerTo(PLAYER).orElseThrow().guilds())
                .containsExactly(new LedGuild("Les Bouftous", "Alpha"));
        assertThat(renaming.offerTo(PLAYER).orElseThrow().price()).isEqualTo(1000);

        assertThat(rename("alpha", "Les Tofus")).isEqualTo(new ShopReceipt(Outcome.DONE, 1500));

        assertThat(administration.guildOf(leader).orElseThrow().guild().name().value()).isEqualTo("Les Tofus");
        assertThat(ledger.latest(PLAYER, 1).getFirst().detail())
                .isEqualTo("Nom de guilde, Les Bouftous devient Les Tofus");
        assertThat(rename("Alpha", "Les tofus").outcome()).as("only the capitals").isEqualTo(Outcome.DONE);
    }

    @Test
    void aRefusedNameCostsNothing() {
        administration.found("Les Bouftous", character(PLAYER, "Alpha"));
        administration.found("Les Tofus", character(OTHER, "Beta"));
        earn(5000);

        assertThat(rename("Alpha", "les tofus")).isEqualTo(new ShopReceipt(Outcome.INVALID_NAME, 5000));
        assertThat(rename("Alpha", "Les tofus")).isEqualTo(new ShopReceipt(Outcome.NAME_TAKEN, 5000));
        assertThat(rename("Alpha", "Les Bouftous")).isEqualTo(new ShopReceipt(Outcome.NAME_TAKEN, 5000));
    }

    @Test
    void onlyTheLeaderOnItsOwnAccountMayRename() {
        CharacterId leader = character(OTHER, "Beta");
        administration.found("Les Tofus", leader);
        CharacterId member = character(PLAYER, "Alpha");
        administration.addMember(administration.guildOf(leader).orElseThrow().guild().id(), member);
        character(PLAYER, "Gamma");
        earn(5000);

        assertThat(rename("Alpha", "Les Larves").outcome()).isEqualTo(Outcome.NOT_GUILD_LEADER);
        assertThat(rename("Gamma", "Les Larves").outcome()).isEqualTo(Outcome.NOT_GUILD_LEADER);
        assertThat(rename("Beta", "Les Larves").outcome()).isEqualTo(Outcome.CHARACTER_NOT_FOUND);
        assertThat(renaming.offerTo(PLAYER).orElseThrow().guilds()).isEmpty();
    }

    @Test
    void itMustBeForSaleAndPaid() {
        CharacterId leader = character(PLAYER, "Alpha");
        administration.found("Les Bouftous", leader);
        earn(999);

        assertThat(rename("Alpha", "Les Tofus")).isEqualTo(new ShopReceipt(Outcome.NOT_ENOUGH_OGRINES, 999));
        assertThat(selling(0).offerTo(PLAYER)).isEmpty();
        assertThat(selling(0).rename(PLAYER, "Alpha", "Les Tofus").outcome()).isEqualTo(Outcome.NOT_FOR_SALE);
        assertThat(administration.guildOf(leader).orElseThrow().guild().name().value()).isEqualTo("Les Bouftous");
    }
}
