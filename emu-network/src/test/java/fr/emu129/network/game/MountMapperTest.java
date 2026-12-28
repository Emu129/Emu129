package fr.emu129.network.game;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalInt;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import fr.emu129.application.port.out.MountMessage;
import fr.emu129.application.port.out.MountNotice;
import fr.emu129.application.port.out.ParkSign;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.character.Gender;
import fr.emu129.domain.guild.Guild;
import fr.emu129.domain.guild.GuildEmblem;
import fr.emu129.domain.guild.GuildId;
import fr.emu129.domain.guild.GuildIdentity;
import fr.emu129.domain.guild.GuildName;
import fr.emu129.domain.item.ItemEffect;
import fr.emu129.domain.mount.Mount;
import fr.emu129.domain.mount.MountAbility;
import fr.emu129.domain.mount.MountId;
import fr.emu129.domain.mount.MountModel;
import fr.emu129.domain.mount.MountPark;
import fr.emu129.domain.mount.MountPlace;
import fr.emu129.domain.mount.MountSheet;
import fr.emu129.domain.mount.ParkSale;
import fr.emu129.protocol.outgoing.MountResponse;

class MountMapperTest {

    private static final Mount FULGUR = new Mount(new MountId(7), new CharacterId(1),
            new MountModel(3, "Dragodinde Ebène", 7808, List.of(new ItemEffect(125, 1, 50))), "Fulgur", Gender.FEMALE,
            50, 600, MountPlace.EQUIPPED, OptionalInt.empty(), false);

    @Test
    void aChameleonMountShowsItsAbilityOnItsSheet() {
        String ordinary = new MountResponse.Equipped(MountMapper.toView(new MountSheet(FULGUR, 500, 700))).encode();
        String chameleon = new MountResponse.Equipped(
                MountMapper.toView(new MountSheet(FULGUR.withAbility(MountAbility.CHAMELEON, true), 500, 700))).encode();

        assertThat(ordinary).startsWith("Re+7:3:,,,,,,,,,,,,,::Fulgur:");
        assertThat(chameleon).startsWith("Re+7:3:,,,,,,,,,,,,,:9:Fulgur:");
    }

    @Test
    void aParkSignTellsItsGuildAndItsPrice() {
        GuildIdentity guild = Guild.founded(new GuildId(4), new GuildName("Les Bouftous"),
                new GuildEmblem(9, 255, 36, 0)).identity();
        MountPark open = new MountPark(8743, 605, 10, 567, Map.of());

        assertThat(MountMapper.toPark(new ParkSign(open, Optional.empty(), 0)).encode()).isEqualTo("Rp-1;0;10;0;;");
        assertThat(MountMapper.toPark(new ParkSign(FakeGuildParks.PARK, Optional.empty(), 785_000)).encode())
                .isEqualTo("Rp0;785000;5;5;;");
        assertThat(MountMapper.toPark(new ParkSign(FakeGuildParks.PARK, Optional.of(guild), 0)).encode())
                .isEqualTo("Rp4;0;5;5;Les Bouftous;9,73,10,0");
    }

    @ParameterizedTest
    @CsvSource({"WRONG_GUILD,1100", "MISSING_RIGHT,1101", "PARK_NOT_YOURS,193", "PUBLIC_PARK_NOT_SOLD,194",
            "PARK_NOT_YOURS_TO_SELL,195", "PUBLIC_PARK_NOT_BOUGHT,196", "PARK_NOT_FOR_SALE,197", "LEADER_BUYS,198",
            "PARK_LIMIT,1103", "NOT_ENOUGH_KAMAS,182", "GUILD_REQUIRED,1135", "OUT_OF_PARK_POTION,1159"})
    void everyRefusalAtAParkHasItsText(MountMessage message, String textId) {
        assertThat(encode(new MountNotice.Told(message))).isEqualTo("Im" + textId);
    }

    @Test
    void aParkSaleOpensItsWindowAndIsTold() {
        assertThat(encode(new MountNotice.ParkSaleOpened(1000, 785_000))).isEqualTo("RD1000|785000");
        assertThat(encode(new MountNotice.ParkSaleClosed())).isEqualTo("Rv");
        assertThat(encode(new MountNotice.ParkSold(new ParkSale(5, "Les Rivaux")))).isEqualTo("M117|5;Les Rivaux|");
        assertThat(encode(new MountNotice.Told(MountMessage.STABLED_BY_SALE, "Fulgur"))).isEqualTo("Im0158;Fulgur");
        assertThat(encode(new MountNotice.Told(MountMessage.STABLED_BY_GUILDMATE, "Fulgur", "4,-7", "Bob")))
                .startsWith("Im0181;Fulgur~4,-7~Bob");
    }

    private static String encode(MountNotice notice) {
        return MountMapper.toMessage(notice).encode();
    }
}
