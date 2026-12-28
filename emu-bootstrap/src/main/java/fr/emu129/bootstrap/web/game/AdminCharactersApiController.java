package fr.emu129.bootstrap.web.game;

import java.util.Optional;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import fr.emu129.application.port.in.character.AdministerCharactersUseCase;
import fr.emu129.application.port.in.character.AdministerCharactersUseCase.CharacterFile;
import fr.emu129.application.port.in.character.AdministerCharactersUseCase.Outcome;
import fr.emu129.bootstrap.web.ApiErrors;
import fr.emu129.bootstrap.web.GameMasterGuard;
import fr.emu129.domain.alignment.Alignment;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.character.PlayerCharacter;

import jakarta.servlet.http.HttpServletRequest;

/** Les personnages depuis le site (page /admin/) : niveau, camp et grade, réservés aux maîtres du jeu. */
@RestController
@RequestMapping("/api/admin/characters")
class AdminCharactersApiController {

    private static final String CHARACTER = "/{id:[1-9]\\d{0,17}}";

    private final AdministerCharactersUseCase characters;
    private final GameMasterGuard guard;

    AdminCharactersApiController(AdministerCharactersUseCase characters, GameMasterGuard guard) {
        this.characters = characters;
        this.guard = guard;
    }

    /** @param alignment 0 neutre, 1 Bonta, 2 Brâkmar, 3 mercenaire ; grade 0 pour un neutre */
    record CharacterRow(long id, String name, String username, int breed, int level, int alignment, int grade,
                        int honour, String guild, boolean online) {
    }

    record LevelChange(Integer level) {
    }

    record AlignmentChange(Integer alignment) {
    }

    record GradeChange(Integer grade) {
    }

    @GetMapping
    ResponseEntity<Object> list(HttpServletRequest request) {
        return guard.guarded(request, gameMaster -> ResponseEntity.ok(characters.list().stream()
                .map(AdminCharactersApiController::toRow).toList()));
    }

    private static CharacterRow toRow(CharacterFile file) {
        PlayerCharacter character = file.character();
        return new CharacterRow(character.id().value(), character.name().value(), file.username(),
                character.breed().id(), character.level().value(), character.allegiance().alignment().id(),
                character.allegiance().grade(), character.allegiance().honour(),
                file.guild().map(guild -> guild.name().value()).orElse(null), file.online());
    }

    @PostMapping(CHARACTER + "/level")
    ResponseEntity<Object> changeLevel(@PathVariable long id, @RequestBody LevelChange change,
                                       HttpServletRequest request) {
        return guard.guarded(request, gameMaster -> answer(characters.changeLevel(new CharacterId(id),
                change.level() == null ? 0 : change.level())));
    }

    @PostMapping(CHARACTER + "/alignment")
    ResponseEntity<Object> changeAlignment(@PathVariable long id, @RequestBody AlignmentChange change,
                                           HttpServletRequest request) {
        return guard.guarded(request, gameMaster -> {
            Optional<Alignment> alignment = Optional.ofNullable(change.alignment()).flatMap(Alignment::fromId);
            return alignment.isEmpty() ? ApiErrors.error(HttpStatus.BAD_REQUEST, "invalid_alignment")
                    : answer(characters.changeAlignment(new CharacterId(id), alignment.get()));
        });
    }

    @PostMapping(CHARACTER + "/grade")
    ResponseEntity<Object> changeGrade(@PathVariable long id, @RequestBody GradeChange change,
                                       HttpServletRequest request) {
        return guard.guarded(request, gameMaster -> answer(characters.changeGrade(new CharacterId(id),
                change.grade() == null ? 0 : change.grade())));
    }

    private static ResponseEntity<Object> answer(Outcome outcome) {
        return switch (outcome) {
            case DONE -> ResponseEntity.noContent().build();
            case CHARACTER_NOT_FOUND -> ApiErrors.error(HttpStatus.NOT_FOUND, "character_not_found");
            case NEUTRAL -> ApiErrors.error(HttpStatus.CONFLICT, "neutral");
            case INVALID_GRADE -> ApiErrors.error(HttpStatus.BAD_REQUEST, "invalid_grade");
            case INVALID_LEVEL -> ApiErrors.error(HttpStatus.BAD_REQUEST, "invalid_level");
            case FIGHTING -> ApiErrors.error(HttpStatus.CONFLICT, "fighting");
        };
    }
}
