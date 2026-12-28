package fr.emu129.application.service.character;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;
import java.util.function.UnaryOperator;

import fr.emu129.application.port.in.character.ShowWingsUseCase;
import fr.emu129.application.port.out.AllegianceNotification.AllegianceChanged.Event;
import fr.emu129.application.port.out.AllegianceNotification;
import fr.emu129.application.port.out.CharacterRepository;
import fr.emu129.application.port.out.GameNotification;
import fr.emu129.application.port.out.MapNotification;
import fr.emu129.application.port.out.OnlinePlayer;
import fr.emu129.application.port.out.PresenceRegistry;
import fr.emu129.domain.alignment.Alignment;
import fr.emu129.domain.alignment.Allegiance;
import fr.emu129.domain.alignment.AllegianceView;
import fr.emu129.domain.alignment.HonourGrades;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.character.PlayerCharacter;

/** Camp des personnages, en jeu ou non : alignement, honneur, déshonneur et ailes. */
public final class Allegiances implements ShowWingsUseCase {

    private final CharacterRepository characters;
    private final PresenceRegistry presence;
    private final Progressions progressions;
    private final Clock clock;
    private final List<Consumer<CharacterId>> listeners = new CopyOnWriteArrayList<>();

    public Allegiances(CharacterRepository characters, PresenceRegistry presence, Progressions progressions,
                       Clock clock) {
        this.characters = Objects.requireNonNull(characters, "characters");
        this.presence = Objects.requireNonNull(presence, "presence");
        this.progressions = Objects.requireNonNull(progressions, "progressions");
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    /** Prévient listener de chaque changement de camp, de grade ou d'ailes. */
    public void onChange(Consumer<CharacterId> listener) {
        listeners.add(Objects.requireNonNull(listener, "listener"));
    }

    @Override
    public Allegiance of(CharacterId id) {
        return progressions.find(id).map(PlayerCharacter::allegiance).orElse(Allegiance.NEUTRAL);
    }

    /** Ce que les conditions des dialogues regardent : son camp, depuis quand, et la cité qui manque de bras. */
    public AllegianceView viewOf(CharacterId id) {
        long days = characters.findAlignmentChange(id)
                .map(changed -> Duration.between(changed, clock.instant()).toDays())
                .orElse(AllegianceView.NEVER_CHANGED);
        return new AllegianceView(of(id), days, minority());
    }

    /** La cité qui compte le moins de citoyens ; neutre si elles sont à égalité. */
    private Alignment minority() {
        int balance = Integer.compare(characters.countByAlignment(Alignment.BONTA),
                characters.countByAlignment(Alignment.BRAKMAR));
        if (balance == 0) {
            return Alignment.NEUTRAL;
        }
        return balance < 0 ? Alignment.BONTA : Alignment.BRAKMAR;
    }

    /**
     * Il rejoint ce camp, ou redevient neutre : il y repart de zéro.
     *
     * @return faux s'il en est déjà
     */
    public synchronized boolean join(CharacterId id, Alignment alignment) {
        if (of(id).alignment() == alignment) {
            return false;
        }
        Instant now = clock.instant();
        change(id, current -> Allegiance.joining(alignment));
        characters.updateAlignmentChange(id, now);
        return true;
    }

    @Override
    public synchronized boolean showWings(CharacterId id, boolean shown) {
        Allegiance before = of(id);
        boolean fighting = presence.find(id).filter(OnlinePlayer::fighting).isPresent();
        if (fighting || !before.alignment().hasGrades() || before.wingsShown() == shown) {
            return false;
        }
        Allegiance after = change(id, shown ? Allegiance::showingWings : Allegiance::hidingWings);
        if (after.honour() < before.honour()) {
            tell(id, Event.HONOUR_GIVEN_UP, before.honour() - after.honour());
            tellGrade(id, before, after);
        }
        return true;
    }

    /** Honneur gagné (ou perdu, en négatif) au combat, et déshonneur gagné ou racheté : le joueur est prévenu. */
    public synchronized Allegiance fought(CharacterId id, int honour, int disgrace) {
        Allegiance before = of(id);
        Allegiance after = change(id, current -> current.gainingHonour(honour).gainingDisgrace(disgrace));
        int honourWon = after.honour() - before.honour();
        int disgraceWon = after.disgrace() - before.disgrace();
        if (honourWon != 0) {
            tell(id, honourWon > 0 ? Event.HONOUR_WON : Event.HONOUR_LOST, Math.abs(honourWon));
            tellGrade(id, before, after);
        }
        if (disgraceWon != 0) {
            tell(id, disgraceWon > 0 ? Event.DISGRACE_WON : Event.DISGRACE_REDEEMED, Math.abs(disgraceWon));
        }
        return after;
    }

    /** Porte son niveau d'alignement à celui-ci, s'il est de ce camp et que son niveau est plus bas. */
    public synchronized void raiseLevel(CharacterId id, Alignment alignment, int level) {
        if (of(id).alignment() == alignment) {
            raiseLevel(id, level);
        }
    }

    /** Lui donne l'honneur auquel commence ce grade, s'il a un camp et n'y est pas déjà. */
    public synchronized Allegiance reachGrade(CharacterId id, int grade) {
        Allegiance current = of(id);
        return !current.alignment().hasGrades() || current.grade() == grade ? current
                : fought(id, HonourGrades.floorOf(grade) - current.honour(), 0);
    }

    /** Porte son niveau d'alignement à celui-ci, s'il est plus bas. */
    public synchronized void raiseLevel(CharacterId id, int level) {
        Allegiance before = of(id);
        Allegiance after = change(id, current -> current.reachingLevel(level));
        if (after.level() > before.level()) {
            tell(id, Event.LEVEL_RAISED, after.level() - before.level(), after.level());
        }
    }

    /**
     * Change ce qui le lie à son camp, l'enregistre et le montre : à lui sur sa fiche, et aux autres si son allure
     * change. Pendant un combat, les autres ne le verront changer qu'à son retour sur la carte.
     */
    public synchronized Allegiance change(CharacterId id, UnaryOperator<Allegiance> change) {
        Allegiance before = of(id);
        Allegiance after = change.apply(before);
        if (after.equals(before)) {
            return after;
        }
        characters.updateAllegiance(id, after);
        Optional<OnlinePlayer> online = presence.find(id);
        online.ifPresent(player -> {
            OnlinePlayer updated = player.withCharacter(player.character().withAllegiance(after));
            presence.place(updated);
            if (before.specialization() != after.specialization()) {
                updated.connection().notify(new AllegianceNotification.SpecializationChanged(after.specialization()));
            }
            progressions.showSheet(id);
            if (looksDifferent(before, after) && !updated.fighting()) {
                GameNotification redrawn = new MapNotification.AppearanceChanged(updated.toActor());
                presence.playersOn(updated.mapId()).forEach(other -> other.connection().notify(redrawn));
            }
        });
        listeners.forEach(listener -> listener.accept(id));
        return after;
    }

    private static boolean looksDifferent(Allegiance before, Allegiance after) {
        return before.alignment() != after.alignment() || before.shownGrade() != after.shownGrade()
                || before.isDisgraced() != after.isDisgraced();
    }

    private void tellGrade(CharacterId id, Allegiance before, Allegiance after) {
        if (after.grade() != before.grade()) {
            tell(id, after.grade() > before.grade() ? Event.GRADE_UP : Event.GRADE_DOWN, after.grade());
        }
    }

    private void tell(CharacterId id, Event event, Integer... values) {
        presence.find(id).ifPresent(player -> player.connection()
                .notify(new AllegianceNotification.AllegianceChanged(event, List.of(values))));
    }
}
