package fr.emu129.network.game;

import java.util.Objects;

import fr.emu129.application.port.out.CharacterNotification;
import fr.emu129.domain.character.Characteristic;
import fr.emu129.domain.character.LifeState;
import fr.emu129.network.transport.MessageSink;
import fr.emu129.protocol.outgoing.CharacterResponse;
import fr.emu129.protocol.outgoing.ChatResponse;
import fr.emu129.protocol.outgoing.MapResponse;
import fr.emu129.protocol.outgoing.Tip;

/** Traduit pour le client : ce qui change chez le personnage : vie, énergie, expérience, sorts, monture, maison. */
final class CharacterNotificationTranslator {

    /** Une minute de repos entre deux incarnations. */
    static final String INCARNATION_TOO_SOON = "1166";
    /** « Tu as appris le sort %1 ». */
    static final String SPELL_LEARNED = "03";
    /** « Tu as récupéré %1 points de vie. » */
    static final String LIFE_RESTORED = "01";
    /** « Tu as récupéré %1 points d'énergie. » */
    static final String ENERGY_RESTORED = "07";
    /** « Tu as perdu %1 points d'énergie. » */
    static final String ENERGY_LOST = "034";
    /** « Tu viens de ressusciter, mais ton énergie est encore faible… » */
    static final String RESURRECTED = "033";
    /** « Les tombes sont interdites en donjon… » */
    static final String TOMB_FORBIDDEN = "1142";
    /** « Ton énergie est dangereusement basse ! » et « Tu as désormais rejoint le monde des esprits… » */
    static final int ENERGY_LOW_MESSAGE = 11;
    static final int GHOST_MESSAGE = 15;
    /** « Tu as gagné %1 points d'expérience. » */
    static final String EXPERIENCE_GAINED = "08";
    /** « Tu as gagné %1 points de caractéristique. » */
    static final String CHARACTERISTIC_POINTS_GAINED = "015";
    /** « Tu as gagné %1 points de sort. » */
    static final String SPELL_POINTS_GAINED = "016";
    /** « Tu as oublié un sort de niveau %1 et tu as regagné %2 points de sort. » */
    static final String SPELL_LEVEL_FORGOTTEN = "0154";

    private final MessageSink sink;

    CharacterNotificationTranslator(MessageSink sink) {
        this.sink = Objects.requireNonNull(sink, "sink");
    }

    void translate(CharacterNotification notification) {
        switch (notification) {
            case CharacterNotification.CharacteristicsChanged changed ->
                    sink.send(new CharacterResponse.Characteristics(InGameMapper.toSheet(changed.sheet())));
            case CharacterNotification.LevelChanged changed -> sink.send(new CharacterResponse.LevelChanged(changed.level()));
            case CharacterNotification.SpellsChanged changed ->
                    sink.send(new CharacterResponse.SpellList(InGameMapper.toSpells(changed.spellbook())));
            case CharacterNotification.LifeRegenerationChanged changed ->
                    sink.send(new CharacterResponse.LifeRegeneration(changed.intervalMillis()));
            case CharacterNotification.LifeRestored restored ->
                    sink.send(new ChatResponse.InfoMessage(LIFE_RESTORED, String.valueOf(restored.points())));
            case CharacterNotification.EnergyRestored restored ->
                    sink.send(new ChatResponse.InfoMessage(ENERGY_RESTORED, String.valueOf(restored.points())));
            case CharacterNotification.EnergyLost lost -> {
                sink.send(new ChatResponse.InfoMessage(ENERGY_LOST, String.valueOf(lost.points())));
                sink.send(new MapResponse.TipShown(Tip.FIGHT_LOST));
            }
            case CharacterNotification.EnergyLow low ->
                    sink.send(new ChatResponse.ServerDialog(ENERGY_LOW_MESSAGE, String.valueOf(low.points())));
            case CharacterNotification.TombForbidden forbidden ->
                    sink.send(new ChatResponse.InfoMessage(TOMB_FORBIDDEN, ""));
            case CharacterNotification.LifeStateChanged changed -> showLifeState(changed.state());
            case CharacterNotification.ExperienceGained gained ->
                    sink.send(new ChatResponse.InfoMessage(EXPERIENCE_GAINED, String.valueOf(gained.points())));
            case CharacterNotification.CharacteristicGained gained -> sink.send(new ChatResponse.InfoMessage(
                    characteristicGained(gained.characteristic()), String.valueOf(gained.points())));
            case CharacterNotification.CharacteristicPointsGained gained -> sink.send(new ChatResponse.InfoMessage(
                    CHARACTERISTIC_POINTS_GAINED, String.valueOf(gained.points())));
            case CharacterNotification.SpellPointsGained gained ->
                    sink.send(new ChatResponse.InfoMessage(SPELL_POINTS_GAINED, String.valueOf(gained.points())));
            case CharacterNotification.SpellLevelForgotten forgotten -> sink.send(new ChatResponse.InfoMessage(
                    SPELL_LEVEL_FORGOTTEN, forgotten.level() + "~" + forgotten.points()));
            case CharacterNotification.SpellForgettingOpened opened ->
                    sink.send(new CharacterResponse.SpellForgettingOpened());
            case CharacterNotification.SpellLearned learned -> {
                sink.send(new ChatResponse.InfoMessage(SPELL_LEARNED, String.valueOf(learned.spellId())));
                sink.send(new MapResponse.TipShown(Tip.SPELL_LEARNED));
            }
            case CharacterNotification.IncarnationTooSoon tooSoon ->
                    sink.send(new ChatResponse.InfoMessage(INCARNATION_TOO_SOON, ""));
            case CharacterNotification.HouseChanged changed -> HouseMapper.toMessages(changed.event()).forEach(sink::send);
            case CharacterNotification.MountChanged changed -> sink.send(MountMapper.toMessage(changed.notice()));
        }
    }

    /** « Tu as gagné %1 points de sagesse » (09) à « … d'intelligence » (014). */
    static String characteristicGained(Characteristic characteristic) {
        return switch (characteristic) {
            case WISDOM -> "09";
            case STRENGTH -> "010";
            case CHANCE -> "011";
            case AGILITY -> "012";
            case VITALITY -> "013";
            case INTELLIGENCE -> "014";
        };
    }

    private void showLifeState(LifeState state) {
        sink.send(AfterlifeMapper.toRestrictions(state));
        sink.send(switch (state) {
            case ALIVE -> new ChatResponse.InfoMessage(RESURRECTED, "");
            case TOMB -> new ChatResponse.ServerDialog(AfterlifeHandler.DEAD_MESSAGE, "");
            case GHOST -> new ChatResponse.ServerDialog(GHOST_MESSAGE, "");
        });
        if (state != LifeState.ALIVE) {
            sink.send(new MapResponse.TipShown(state == LifeState.TOMB ? Tip.TOMB : Tip.GHOST));
        }
    }
}
