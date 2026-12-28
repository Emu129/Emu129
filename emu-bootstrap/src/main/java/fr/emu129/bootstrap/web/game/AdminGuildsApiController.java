package fr.emu129.bootstrap.web.game;

import java.util.List;
import java.util.Optional;
import java.util.function.Function;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import fr.emu129.application.port.in.guild.AdministerGuildsUseCase;
import fr.emu129.application.port.in.guild.AdministerGuildsUseCase.GuildFile;
import fr.emu129.application.port.in.guild.AdministerGuildsUseCase.Outcome;
import fr.emu129.application.port.in.guild.GuildMemberSheet;
import fr.emu129.application.port.out.CharacterRepository;
import fr.emu129.bootstrap.web.ApiErrors;
import fr.emu129.bootstrap.web.GameMasterGuard;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.character.PlayerCharacter;
import fr.emu129.domain.guild.GuildId;
import fr.emu129.domain.guild.GuildRights;

import jakarta.servlet.http.HttpServletRequest;

/** Les guildes depuis le site (page /admin/), réservées aux maîtres du jeu. */
@RestController
@RequestMapping("/api/admin/guilds")
class AdminGuildsApiController {

    private static final String GUILD = "/{id:[1-9]\\d{0,17}}";
    private static final String MEMBER = "/members/{characterId:[1-9]\\d{0,17}}";

    private final AdministerGuildsUseCase guilds;
    private final CharacterRepository characters;
    private final GameMasterGuard guard;

    AdminGuildsApiController(AdministerGuildsUseCase guilds, CharacterRepository characters, GameMasterGuard guard) {
        this.guilds = guilds;
        this.characters = characters;
        this.guard = guard;
    }

    record MemberRow(long id, String name, int level, int rank, boolean leader, boolean allRights, boolean online) {
    }

    record GuildRow(long id, String name, int level, boolean sizeWaived, int maxMembers, List<MemberRow> members) {
    }

    /** @param leader nom du personnage qui la mène */
    record NewGuild(String name, String leader) {
    }

    record Rename(String name) {
    }

    record LevelChange(Integer level) {
    }

    record SizeWaiver(Boolean waived) {
    }

    record Newcomer(String character) {
    }

    record RankChange(Integer rank) {
    }

    record RightsChange(Boolean all) {
    }

    @GetMapping
    ResponseEntity<Object> list(HttpServletRequest request) {
        return guard.guarded(request, gameMaster -> ResponseEntity.ok(guilds.list().stream()
                .map(AdminGuildsApiController::toRow).toList()));
    }

    private static GuildRow toRow(GuildFile file) {
        return new GuildRow(file.guild().id().value(), file.guild().name().value(), file.level(),
                file.guild().sizeWaived(), file.maxMembers(), file.members().stream()
                .map(AdminGuildsApiController::toRow).toList());
    }

    private static MemberRow toRow(GuildMemberSheet sheet) {
        return new MemberRow(sheet.character().id().value(), sheet.character().name().value(),
                sheet.character().level().value(), sheet.member().rank(), sheet.member().isLeader(),
                sheet.member().isLeader() || sheet.member().rights().equals(GuildRights.EVERYTHING),
                sheet.presence() != GuildMemberSheet.Presence.OFFLINE);
    }

    @PostMapping
    ResponseEntity<Object> create(@RequestBody NewGuild guild, HttpServletRequest request) {
        return guard.guarded(request, gameMaster -> withCharacter(guild.leader(),
                leader -> guilds.found(guild.name() == null ? "" : guild.name().trim(), leader)));
    }

    @DeleteMapping(GUILD)
    ResponseEntity<Object> dissolve(@PathVariable long id, HttpServletRequest request) {
        return guard.guarded(request, gameMaster -> answer(guilds.dissolve(new GuildId(id))));
    }

    @PostMapping(GUILD + "/name")
    ResponseEntity<Object> rename(@PathVariable long id, @RequestBody Rename change, HttpServletRequest request) {
        return guard.guarded(request, gameMaster -> answer(guilds.rename(new GuildId(id),
                change.name() == null ? "" : change.name().trim())));
    }

    @PostMapping(GUILD + "/level")
    ResponseEntity<Object> changeLevel(@PathVariable long id, @RequestBody LevelChange change,
                                       HttpServletRequest request) {
        return guard.guarded(request, gameMaster -> answer(guilds.changeLevel(new GuildId(id),
                change.level() == null ? 0 : change.level())));
    }

    @PostMapping(GUILD + "/size-waiver")
    ResponseEntity<Object> waiveSize(@PathVariable long id, @RequestBody SizeWaiver change,
                                     HttpServletRequest request) {
        return guard.guarded(request, gameMaster -> answer(guilds.waiveSize(new GuildId(id),
                Boolean.TRUE.equals(change.waived()))));
    }

    @PostMapping(GUILD + "/members")
    ResponseEntity<Object> addMember(@PathVariable long id, @RequestBody Newcomer newcomer,
                                     HttpServletRequest request) {
        return guard.guarded(request, gameMaster -> withCharacter(newcomer.character(),
                character -> guilds.addMember(new GuildId(id), character)));
    }

    @DeleteMapping(MEMBER)
    ResponseEntity<Object> removeMember(@PathVariable long characterId, HttpServletRequest request) {
        return guard.guarded(request, gameMaster -> answer(guilds.removeMember(new CharacterId(characterId))));
    }

    @PostMapping(MEMBER + "/rank")
    ResponseEntity<Object> changeRank(@PathVariable long characterId, @RequestBody RankChange change,
                                      HttpServletRequest request) {
        return guard.guarded(request, gameMaster -> answer(guilds.changeRank(new CharacterId(characterId),
                change.rank() == null ? -1 : change.rank())));
    }

    @PostMapping(MEMBER + "/rights")
    ResponseEntity<Object> changeRights(@PathVariable long characterId, @RequestBody RightsChange change,
                                        HttpServletRequest request) {
        return guard.guarded(request, gameMaster -> answer(guilds.changeRights(new CharacterId(characterId),
                Boolean.TRUE.equals(change.all()) ? GuildRights.EVERYTHING : GuildRights.NONE)));
    }

    private ResponseEntity<Object> withCharacter(String name, Function<CharacterId, Outcome> action) {
        Optional<PlayerCharacter> character = name == null ? Optional.empty() : characters.findByName(name.trim());
        return answer(character.map(PlayerCharacter::id).map(action).orElse(Outcome.CHARACTER_NOT_FOUND));
    }

    private static ResponseEntity<Object> answer(Outcome outcome) {
        return switch (outcome) {
            case DONE -> ResponseEntity.noContent().build();
            case GUILD_NOT_FOUND -> ApiErrors.error(HttpStatus.NOT_FOUND, "guild_not_found");
            case CHARACTER_NOT_FOUND -> ApiErrors.error(HttpStatus.NOT_FOUND, "character_not_found");
            case NOT_A_MEMBER -> ApiErrors.error(HttpStatus.CONFLICT, "not_a_member");
            case ALREADY_IN_GUILD -> ApiErrors.error(HttpStatus.CONFLICT, "already_in_guild");
            case INVALID_NAME -> ApiErrors.error(HttpStatus.BAD_REQUEST, "invalid_guild_name");
            case NAME_TAKEN -> ApiErrors.error(HttpStatus.CONFLICT, "guild_name_taken");
            case FULL -> ApiErrors.error(HttpStatus.CONFLICT, "guild_full");
            case LEADER_STAYS -> ApiErrors.error(HttpStatus.CONFLICT, "leader_stays");
            case INVALID_RANK -> ApiErrors.error(HttpStatus.BAD_REQUEST, "invalid_rank");
            case INVALID_LEVEL -> ApiErrors.error(HttpStatus.BAD_REQUEST, "invalid_level");
        };
    }
}
