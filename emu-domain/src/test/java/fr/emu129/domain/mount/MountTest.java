package fr.emu129.domain.mount;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.OptionalInt;

import org.junit.jupiter.api.Test;

import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.character.ExperienceTable;
import fr.emu129.domain.character.Gender;
import fr.emu129.domain.item.ItemEffect;
import fr.emu129.domain.item.Stat;

class MountTest {

    private static final MountModel GOLDEN = new MountModel(18, "Dragodinde Dorée", 7817,
            List.of(new ItemEffect(125, 1, 50), new ItemEffect(124, 1, 40)));
    private static final CharacterId OWNER = new CharacterId(1);

    private static Mount mount(int level) {
        return new Mount(new MountId(1), OWNER, GOLDEN, Mount.DEFAULT_NAME, Gender.MALE, level, 0,
                MountPlace.EQUIPPED, OptionalInt.empty(), false, false);
    }

    private static ExperienceTable hundredPerLevel() {
        Map<Integer, Long> floors = new HashMap<>();
        for (int level = 1; level <= 100; level++) {
            floors.put(level, (level - 1) * 100L);
        }
        return ExperienceTable.of(floors);
    }

    @Test
    void bonusesGrowWithTheLevelUpToTheCertificateValues() {
        assertThat(mount(1).bonus().get(Stat.VITALITY)).isZero();
        assertThat(mount(10).bonus().get(Stat.WISDOM)).isEqualTo(4);
        assertThat(mount(100).bonus().get(Stat.VITALITY)).isEqualTo(50);
        assertThat(mount(100).bonus().get(Stat.WISDOM)).isEqualTo(40);
        assertThat(mount(100).maxEnergy()).isEqualTo(10_000);
        assertThat(mount(100).maxPods()).isEqualTo(2_000);
    }

    @Test
    void experienceRaisesTheLevelUpToOneHundred() {
        ExperienceTable table = hundredPerLevel();
        assertThat(mount(1).gainingExperience(250, table).level()).isEqualTo(3);
        Mount top = mount(1).gainingExperience(1_000_000, table);
        assertThat(top.level()).isEqualTo(100);
        assertThat(top.experience()).isEqualTo(1_000_000);
        assertThat(mount(5).gainingExperience(0, table)).isEqualTo(mount(5));
    }

    @Test
    void placesStayConsistent() {
        Mount stabled = mount(3).riding(true).stabledIn(8743, new CharacterId(2));
        assertThat(stabled.ridden()).isFalse();
        assertThat(stabled.owner()).isEqualTo(new CharacterId(2));
        assertThat(stabled.isStabledIn(8743)).isTrue();
        assertThat(stabled.certified().parkMapId()).isEmpty();
        assertThatThrownBy(() -> stabled.riding(true)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void namesAreCleanedForTheProtocol() {
        assertThat(Mount.cleanName("  Ful:gur;|~ ")).isEqualTo("Fulgur");
        assertThat(Mount.cleanName(":::")).isEqualTo(Mount.DEFAULT_NAME);
        assertThat(Mount.cleanName("x".repeat(40))).hasSize(Mount.MAX_NAME_LENGTH);
    }

    @Test
    void theRiderGivesHisShareAndTheMountGetsMoreWhenTheirLevelsAreClose() {
        assertThat(ExperienceShare.NONE.split(1_000, 60, 60)).isEqualTo(new ExperienceShare.Split(1_000, 20));
        assertThat(new ExperienceShare(90).split(1_000, 60, 60)).isEqualTo(new ExperienceShare.Split(100, 110));
        assertThat(new ExperienceShare(50).split(1_000, 150, 1)).isEqualTo(new ExperienceShare.Split(500, 7));
        assertThat(ExperienceShare.clamped(-5)).isEqualTo(ExperienceShare.NONE);
        assertThat(ExperienceShare.clamped(150).percent()).isEqualTo(ExperienceShare.MAX_PERCENT);
    }
}
