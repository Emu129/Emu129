package fr.emu129.application.service.character;

import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Function;

import fr.emu129.application.port.in.character.AdministerCharactersUseCase;
import fr.emu129.application.port.out.AccountRepository;
import fr.emu129.application.port.out.CharacterRepository;
import fr.emu129.application.port.out.OnlinePlayer;
import fr.emu129.application.port.out.PresenceRegistry;
import fr.emu129.domain.account.Account;
import fr.emu129.domain.alignment.Alignment;
import fr.emu129.domain.alignment.HonourGrades;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.character.Level;
import fr.emu129.domain.character.PlayerCharacter;
import fr.emu129.domain.guild.GuildIdentity;

public final class AdministerCharactersService implements AdministerCharactersUseCase {

    private final AccountRepository accounts;
    private final CharacterRepository characters;
    private final PresenceRegistry presence;
    private final Progressions progressions;
    private final Allegiances allegiances;
    private final Function<CharacterId, Optional<GuildIdentity>> guildOf;

    public AdministerCharactersService(AccountRepository accounts, CharacterRepository characters,
                                       PresenceRegistry presence, Progressions progressions, Allegiances allegiances,
                                       Function<CharacterId, Optional<GuildIdentity>> guildOf) {
        this.accounts = Objects.requireNonNull(accounts, "accounts");
        this.characters = Objects.requireNonNull(characters, "characters");
        this.presence = Objects.requireNonNull(presence, "presence");
        this.progressions = Objects.requireNonNull(progressions, "progressions");
        this.allegiances = Objects.requireNonNull(allegiances, "allegiances");
        this.guildOf = Objects.requireNonNull(guildOf, "guildOf");
    }

    @Override
    public List<CharacterFile> list() {
        return accounts.findAll().stream()
                .flatMap(account -> characters.findByAccount(account.id()).stream()
                        .map(character -> fileOf(account, character)))
                .sorted(Comparator.comparing(file -> file.character().name().value(), String.CASE_INSENSITIVE_ORDER))
                .toList();
    }

    private CharacterFile fileOf(Account account, PlayerCharacter saved) {
        Optional<OnlinePlayer> online = presence.find(saved.id());
        return new CharacterFile(online.map(OnlinePlayer::character).orElse(saved), account.username().value(),
                guildOf.apply(saved.id()), online.isPresent());
    }

    @Override
    public Outcome changeLevel(CharacterId id, int level) {
        if (level < Level.MIN || level > Level.MAX) {
            return Outcome.INVALID_LEVEL;
        }
        Optional<PlayerCharacter> character = progressions.find(id);
        if (character.isEmpty()) {
            return Outcome.CHARACTER_NOT_FOUND;
        }
        if (presence.find(id).filter(OnlinePlayer::fighting).isPresent()) {
            return Outcome.FIGHTING;
        }
        if (character.get().level().value() != level) {
            progressions.changeLevel(id, new Level(level));
        }
        return Outcome.DONE;
    }

    @Override
    public Outcome changeAlignment(CharacterId id, Alignment alignment) {
        if (progressions.find(id).isEmpty()) {
            return Outcome.CHARACTER_NOT_FOUND;
        }
        allegiances.join(id, alignment);
        return Outcome.DONE;
    }

    @Override
    public Outcome changeGrade(CharacterId id, int grade) {
        if (grade < 1 || grade > HonourGrades.MAX_GRADE) {
            return Outcome.INVALID_GRADE;
        }
        if (progressions.find(id).isEmpty()) {
            return Outcome.CHARACTER_NOT_FOUND;
        }
        if (!allegiances.of(id).alignment().hasGrades()) {
            return Outcome.NEUTRAL;
        }
        allegiances.reachGrade(id, grade);
        return Outcome.DONE;
    }
}
