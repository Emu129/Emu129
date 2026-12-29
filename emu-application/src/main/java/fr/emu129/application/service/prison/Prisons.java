package fr.emu129.application.service.prison;

import java.time.Clock;
import java.time.Duration;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.OptionalInt;

import fr.emu129.application.port.out.CharacterRepository;
import fr.emu129.application.port.out.ChatNotification;
import fr.emu129.application.port.out.MapRepository;
import fr.emu129.application.port.out.OnlinePlayer;
import fr.emu129.application.port.out.PresenceRegistry;
import fr.emu129.application.port.out.PrisonRepository;
import fr.emu129.application.port.out.PrisonerRepository;
import fr.emu129.application.service.character.Allegiances;
import fr.emu129.application.service.character.SavePoints;
import fr.emu129.application.service.conquest.Dominion;
import fr.emu129.application.service.fight.Captures;
import fr.emu129.application.service.game.MoveService;
import fr.emu129.application.service.item.Gifts;
import fr.emu129.application.service.vitality.Energies;
import fr.emu129.domain.alignment.Alignment;
import fr.emu129.domain.alignment.Allegiance;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.fight.Fight;
import fr.emu129.domain.fight.FightTeam;
import fr.emu129.domain.fight.FightType;
import fr.emu129.domain.fight.Fighter;
import fr.emu129.domain.prison.PenalCode;
import fr.emu129.domain.prison.Prison;
import fr.emu129.domain.prison.Prisoner;
import fr.emu129.domain.world.MapPosition;

/**
 * Les prisons de Bonta et de Brâkmar. Qui perd une agression dans la cité ennemie ou dans un village qu'elle tient, ou
 * échoue contre un prisme ennemi, y est enfermé. Il en sort quand sa peine est purgée, en payant sa caution, ou quand un
 * compatriote vient jusqu'à sa prison ; aux plus hauts grades, seul ce dernier moyen reste.
 */
public final class Prisons implements Captures, MoveService.Passages {

    /** « Papier de détention » */
    public static final int DETENTION_PAPER = 2207;

    private final PrisonRepository repository;
    private final PrisonerRepository prisoners;
    private final PresenceRegistry presence;
    private final CharacterRepository characters;
    private final MapRepository maps;
    private final Allegiances allegiances;
    private final Dominion dominion;
    private final Energies energies;
    private final SavePoints savePoints;
    private final Gifts gifts;
    private final Clock clock;
    private volatile PenalCode code;

    public Prisons(PrisonRepository repository, PrisonerRepository prisoners, PresenceRegistry presence,
                   CharacterRepository characters, MapRepository maps, Allegiances allegiances, Dominion dominion,
                   Energies energies, SavePoints savePoints, Gifts gifts, Clock clock) {
        this.repository = Objects.requireNonNull(repository, "repository");
        this.prisoners = Objects.requireNonNull(prisoners, "prisoners");
        this.presence = Objects.requireNonNull(presence, "presence");
        this.characters = Objects.requireNonNull(characters, "characters");
        this.maps = Objects.requireNonNull(maps, "maps");
        this.allegiances = Objects.requireNonNull(allegiances, "allegiances");
        this.dominion = Objects.requireNonNull(dominion, "dominion");
        this.energies = Objects.requireNonNull(energies, "energies");
        this.savePoints = Objects.requireNonNull(savePoints, "savePoints");
        this.gifts = Objects.requireNonNull(gifts, "gifts");
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    private PenalCode code() {
        PenalCode loaded = code;
        if (loaded == null) {
            loaded = repository.load();
            code = loaded;
        }
        return loaded;
    }

    // ------------------------------------------------------------------ l'arrestation

    @Override
    public MapPosition hold(Fight fight, Fighter loser, MapPosition sentTo) {
        CharacterId id = new CharacterId(loser.id());
        Optional<Prison> held = prisonHolding(id, fight.mapId());
        if (held.isPresent()) {
            return lockUp(id, held.get());
        }
        Allegiance allegiance = allegiances.of(id);
        Optional<Prison> prison = allegiance.alignment().enemyCity()
                .filter(enemy -> isAtMercyOf(enemy, fight, loser))
                .filter(enemy -> energies.find(id).filter(character -> character.energy().isAlive()).isPresent())
                .flatMap(code()::prisonOf);
        if (prison.isEmpty()) {
            return sentTo;
        }
        prisoners.save(new Prisoner(id, prison.get().city(), allegiance.grade(), clock.instant()));
        if (presence.find(id).isPresent()) {
            gifts.giveItem(id, DETENTION_PAPER, 1, false);
            tell(id, "Vous avez été fait prisonnier. Parlez au gardien pour savoir comment sortir.");
        }
        return lockUp(id, prison.get());
    }

    private MapPosition lockUp(CharacterId id, Prison prison) {
        characters.updatePosition(id, prison.cell());
        return prison.cell();
    }

    private boolean isAtMercyOf(Alignment enemy, Fight fight, Fighter loser) {
        if (fight.type() == FightType.PRISM) {
            return loser.team() == FightTeam.CHALLENGERS;
        }
        return fight.type() == FightType.AGGRESSION && maps.findById(fight.mapId())
                .filter(map -> dominion.isStrongholdOf(enemy, map.coordinates().subAreaId())).isPresent();
    }

    // ------------------------------------------------------------------ la détention

    /** Un prisonnier ne sort pas à pied avant la fin de sa peine ; un compatriote qui entre délivre les siens. */
    @Override
    public boolean mayPass(CharacterId characterId, MapPosition from, MapPosition to) {
        Optional<Prison> prison = prisonHolding(characterId, from.mapId());
        if (prison.isPresent() && !tryRelease(characterId, false)) {
            return false;
        }
        code().prisonOn(to.mapId()).ifPresent(entered -> freeCompatriots(characterId, entered));
        return true;
    }

    private void freeCompatriots(CharacterId liberatorId, Prison prison) {
        if (allegiances.of(liberatorId).alignment().enemyCity().filter(prison.city()::equals).isEmpty()) {
            return;
        }
        String liberator = presence.find(liberatorId).map(player -> player.character().name().value()).orElse("");
        List<Prisoner> freed = prisoners.findHeldBy(prison.city());
        for (Prisoner prisoner : freed) {
            prisoners.release(prisoner.id());
            tell(prisoner.id(), liberator + " est venu vous délivrer : vous pouvez sortir de prison.");
        }
        if (!freed.isEmpty()) {
            tell(liberatorId, "Vous avez délivré les prisonniers de votre cité.");
        }
    }

    /** Ce que ce gardien dit à ce joueur, s'il le retient. */
    public OptionalInt greetingFor(OnlinePlayer player, int npcTemplateId) {
        return code().prisonOn(player.mapId()).filter(prison -> prison.guardNpcId() == npcTemplateId)
                .flatMap(prison -> prisoners.find(player.character().id()))
                .flatMap(code()::questionFor)
                .map(OptionalInt::of).orElseGet(OptionalInt::empty);
    }

    /** Vrai si ce joueur purge encore une peine dont il peut se racheter. */
    public boolean canPayBail(CharacterId characterId) {
        return prisoners.find(characterId).flatMap(prisoner -> code().remaining(prisoner, clock.instant()))
                .isPresent();
    }

    /**
     * Libère ce prisonnier, ou lui dit ce qu'il lui reste à attendre.
     *
     * @param bail il a payé sa caution
     */
    public boolean tryRelease(CharacterId characterId, boolean bail) {
        Optional<Prisoner> prisoner = prisoners.find(characterId);
        if (prisoner.isEmpty()) {
            return true;
        }
        Optional<Duration> left = code().remaining(prisoner.get(), clock.instant());
        if (left.isEmpty()) {
            tell(characterId, "Seul un compatriote peut vous délivrer.");
            return false;
        }
        if (!bail && !left.get().isZero()) {
            // Arrondi à la minute du dessus : « 0 minute » voudrait dire qu'il peut déjà sortir.
            tell(characterId, "Vous pourrez sortir de prison dans " + (left.get().minusMillis(1).toMinutes() + 1)
                    + " min.");
            return false;
        }
        prisoners.release(characterId);
        return true;
    }

    /** Où le gardien renvoie celui qu'il libère. */
    public MapPosition releasePositionOf(CharacterId characterId) {
        return savePoints.of(characterId);
    }

    /** Vrai si ce joueur purge une peine sur la carte où il se trouve. */
    public boolean holds(OnlinePlayer player) {
        return prisonHolding(player.character().id(), player.mapId()).isPresent();
    }

    /** La prison de cette carte, si ce joueur y purge une peine. */
    private Optional<Prison> prisonHolding(CharacterId characterId, int mapId) {
        return code().prisonOn(mapId).filter(prison -> prisoners.find(characterId)
                .filter(prisoner -> prisoner.city() == prison.city()).isPresent());
    }

    private void tell(CharacterId id, String text) {
        presence.find(id).ifPresent(player -> player.connection().notify(new ChatNotification.Information(text)));
    }
}
