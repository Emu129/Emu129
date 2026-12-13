package fr.emu129.core.character;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;

import fr.emu129.core.event.EventBus;

class CharacterServiceTest {

    /** Dépôt en mémoire : le cœur se teste sans base de données. */
    static final class InMemoryCharacters implements CharacterRepository {
        final List<GameCharacter> rows = new ArrayList<>();
        long nextId = 1;

        public List<GameCharacter> findByAccount(long accountId) {
            return rows.stream().filter(c -> c.accountId() == accountId).toList();
        }
        public Optional<GameCharacter> findById(long id) {
            return rows.stream().filter(c -> c.id() == id).findFirst();
        }
        public boolean existsByName(String name) {
            return rows.stream().anyMatch(c -> c.name().equalsIgnoreCase(name));
        }
        public int countByAccount(long accountId) {
            return findByAccount(accountId).size();
        }
        public GameCharacter insert(NewCharacter c) {
            GameCharacter g = new GameCharacter(nextId++, c.accountId(), c.name(), c.breed(), c.sex(), c.level(),
                    c.gfxId(), c.color1(), c.color2(), c.color3(), c.kamas(), c.mapId(), c.cellId());
            rows.add(g);
            return g;
        }
        public void delete(long id) {
            rows.removeIf(c -> c.id() == id);
        }
    }

    final InMemoryCharacters repo = new InMemoryCharacters();
    final EventBus events = new EventBus();
    final CharacterService service = new CharacterService(repo, events, new StartSettings(100, 200, 1, 0, 2));

    @Test
    void createsWithDefaults() {
        CreationResult result = service.create(1, "rawz", 8, 1, 0xff0000, -1, 999_999_999);
        assertThat(result).isInstanceOf(CreationResult.Created.class);
        GameCharacter c = ((CreationResult.Created) result).character();
        assertThat(c.name()).isEqualTo("Rawz");
        assertThat(c.breed()).isEqualTo(Breed.IOP);
        assertThat(c.gfxId()).isEqualTo(81);
        assertThat(c.color1()).isEqualTo(0xff0000);
        assertThat(c.color3()).isEqualTo(-1);
        assertThat(c.mapId()).isEqualTo(100);
    }

    @Test
    void enforcesUniquenessAndLimit() {
        service.create(1, "Alpha", 1, 0, -1, -1, -1);
        assertThat(service.create(2, "alpha", 1, 0, -1, -1, -1)).isInstanceOf(CreationResult.NameTaken.class);
        service.create(1, "Beta", 1, 0, -1, -1, -1);
        assertThat(service.create(1, "Gamma", 1, 0, -1, -1, -1)).isInstanceOf(CreationResult.AccountFull.class);
        assertThat(service.create(3, "Delta", 13, 0, -1, -1, -1)).isInstanceOf(CreationResult.Refused.class);
    }

    @Test
    void pluginsCanChangeOrCancelCreation() {
        events.subscribe(CharacterCreating.class, e -> e.setLevel(200));
        events.subscribe(CharacterCreating.class, e -> {
            if (e.breed() == Breed.SRAM) {
                e.cancel("pas de Sram aujourd'hui");
            }
        });
        GameCharacter iop = ((CreationResult.Created) service.create(1, "Iopette", 8, 1, -1, -1, -1)).character();
        assertThat(iop.level()).isEqualTo(200);
        assertThat(service.create(1, "Sramy", 4, 0, -1, -1, -1))
                .isEqualTo(new CreationResult.Refused("pas de Sram aujourd'hui"));
    }

    @Test
    void deletionAboveLevel20NeedsSecretAnswer() {
        events.subscribe(CharacterCreating.class, e -> e.setLevel(50));
        GameCharacter c = ((CreationResult.Created) service.create(1, "Haut", 1, 0, -1, -1, -1)).character();
        assertThat(service.delete(1, c.id(), "faux", "vrai")).isFalse();
        assertThat(service.delete(2, c.id(), "vrai", "vrai")).isFalse();
        assertThat(service.delete(1, c.id(), "VRAI", "vrai")).isTrue();
        assertThat(repo.rows).isEmpty();
    }
}
