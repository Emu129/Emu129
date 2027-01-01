package fr.emu129.network.game;

import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.stream.Collectors;

import fr.emu129.application.port.out.FightNotification;
import fr.emu129.domain.fight.Buff;
import fr.emu129.domain.fight.Combatant;
import fr.emu129.domain.fight.Fight;
import fr.emu129.domain.fight.FightTeam;
import fr.emu129.domain.fight.Fighter;
import fr.emu129.domain.fight.Mark;
import fr.emu129.domain.fight.SpellCasting;
import fr.emu129.domain.fight.Statistic;
import fr.emu129.domain.fight.Weapon;
import fr.emu129.domain.spell.CardCombination;
import fr.emu129.domain.spell.SpellEffect;
import fr.emu129.network.transport.MessageSink;
import fr.emu129.protocol.outgoing.CharacterResponse;
import fr.emu129.protocol.outgoing.ChatResponse;
import fr.emu129.protocol.outgoing.FightResponse;
import fr.emu129.protocol.outgoing.MapResponse;

/** Traduit pour le client : le déroulement d'un combat, vu par ses combattants et ses spectateurs. */
final class FightNotificationTranslator {

    /** Un spectateur arrive ; le combat est ouvert, ou fermé, aux spectateurs. */
    private static final String SPECTATOR_ARRIVED = "036";
    private static final String SPECTATORS_ALLOWED = "039";
    private static final String SPECTATORS_FORBIDDEN = "040";
    static final String HUNTER_SURVIVED = "0180";
    static final String ENEMY_REVIVAL_REFUSED = "186";
    static final String FIGHTER_STILL_AWAY = "0162";
    static final String FIGHTER_GONE = "1182";
    static final String FIGHTER_BACK = "1184";
    /** Couleur des messages du serveur (combat, objets d'apparat…). */
    private static final String NOTICE_COLOR = "888888";

    private static final List<String> SUITS = List.of("Coeur", "Pique", "Carreau", "Trèfle");

    private final MessageSink sink;

    /** Camp du joueur dans son combat en cours : il décide des pièges qu'il voit. */
    private volatile FightTeam fightTeam;
    /** Cellules centrales des pièges affichés chez ce joueur. */
    private final Set<Integer> shownTraps = ConcurrentHashMap.newKeySet();
    /** Zones qui s'effacent pendant le tour, après les actions qui les précèdent. */
    private final List<Mark> leaving = new CopyOnWriteArrayList<>();

    FightNotificationTranslator(MessageSink sink) {
        this.sink = Objects.requireNonNull(sink, "sink");
    }

    void translate(FightNotification notification) {
        switch (notification) {
            case FightNotification.FightJoined joined -> {
                fightTeam = joined.team();
                shownTraps.clear();
                leaving.clear();
                sink.send(new FightResponse.FightJoined(joined.placementMillis(), joined.type().code()));
                sink.send(new FightResponse.FightPlaces(joined.places().challengers(), joined.places().defenders(),
                        joined.team().id()));
                // En combat, la vie ne remonte pas : le client arrête son compteur (relancé par ILS en sortant)
                sink.send(new CharacterResponse.LifeRegenerationStopped(0));
            }
            case FightNotification.FightWatched watched -> {
                // D'aucun camp : il ne voit les pièges d'aucune équipe.
                fightTeam = null;
                shownTraps.clear();
                leaving.clear();
                sink.send(new FightResponse.FightWatched(watched.type().code()));
                sink.send(new CharacterResponse.LifeRegenerationStopped(0));
            }
            case FightNotification.SpectatorArrived arrived ->
                    sink.send(new ChatResponse.InfoMessage(SPECTATOR_ARRIVED, arrived.name()));
            case FightNotification.SpectatorsAllowed spectators -> sink.send(new ChatResponse.InfoMessage(
                    spectators.allowed() ? SPECTATORS_ALLOWED : SPECTATORS_FORBIDDEN, ""));
            case FightNotification.TeamOptionChanged changed -> sink.send(new ChatResponse.InfoMessage(
                    InGameMapper.toMessage(changed), ""));
            case FightNotification.CellPointed pointed ->
                    sink.send(new FightResponse.ChallengeTargetShown(pointed.fighterId(), pointed.cellId()));
            case FightNotification.FightersShown shown -> sink.send(new MapResponse.ActorsAdded(
                    shown.fighters().stream().filter(Fighter::alive).map(InGameMapper::toFighter).toList()));
            case FightNotification.FighterPlaced placed -> sink.send(new FightResponse.FightersPlaced(List.of(
                    new FightResponse.FightersPlaced.FighterCell(placed.fighterId(), placed.cellId()))));
            case FightNotification.FighterReadinessChanged ready ->
                    sink.send(new FightResponse.FighterReady(ready.fighterId(), ready.ready()));
            case FightNotification.FightStarted started -> {
                sink.send(new FightResponse.FightersPlaced(InGameMapper.toFighterCells(started.fighters())));
                sink.send(new FightResponse.FightStarted());
                sink.send(new FightResponse.TurnOrder(started.order()));
                sink.send(InGameMapper.toFightersState(started.fighters()));
                // Les joueurs montés gardent leur dragodinde : état « Chevauchant »
                started.fighters().stream().filter(Fighter::alive)
                        .filter(fighter -> fighter.combatant() instanceof Combatant.Player player
                                && player.riding())
                        .forEach(fighter -> sink.send(new FightResponse.StateChanged(fighter.id(), fighter.id(),
                                Fight.RIDING_STATE, true)));
            }
            case FightNotification.TurnStarted started ->
                    sink.send(new FightResponse.TurnStarted(started.fighterId(), started.turnMillis(),
                            started.round()));
            case FightNotification.LastingEffectsTriggered triggered ->
                    triggered.events().forEach(event -> showEvent(triggered.fighterId(), event));
            case FightNotification.TrapTriggered triggered -> {
                Mark mark = triggered.trap().mark();
                sink.send(new FightResponse.TrapTriggered(triggered.trap().fighterId(), mark.spell().spellId(),
                        mark.cellId(), mark.spell().grade(), mark.casterId()));
                // Après la marche qui mène au piège, pas dès l'envoi (EMU129-457)
                queueMark(triggered.trap().fighterId(), mark, false);
                triggered.trap().events().forEach(event -> showEvent(mark.casterId(), event));
            }
            case FightNotification.MarksRemoved removed -> removed.marks().forEach(mark -> showMark(mark, false));
            case FightNotification.MarksShown shown -> shown.marks().forEach(mark -> showMark(mark, true));
            case FightNotification.BuffsEnded ended -> ended.buffs().forEach(this::endBuff);
            case FightNotification.BuffsShown shown -> shown.buffs().forEach((fighterId, buffs) ->
                    buffs.forEach(buff -> showBuff(fighterId, buff, false)));
            case FightNotification.TurnEnded ended -> {
                sink.send(new FightResponse.TurnEnded(ended.fighterId()));
                sink.send(InGameMapper.toFightersState(ended.fighters()));
                // Le client a pu abandonner l'effacement avec ce qu'il n'avait pas encore montré : il est redit ici.
                leaving.forEach(mark -> erased(mark).forEach(sink::send));
                leaving.clear();
                sink.send(new FightResponse.TurnReady(ended.fighterId()));
            }
            case FightNotification.FighterMoving moving -> {
                sink.send(new FightResponse.FightActionStarted(moving.fighterId()));
                sink.send(new MapResponse.MovementStarted(InGameHandler.MOVEMENT_ACTION_ID, moving.fighterId(),
                        moving.path().start(), InGameMapper.toSegments(moving.path())));
            }
            case FightNotification.FighterMoved moved -> {
                sink.send(new FightResponse.MovementPointsUsed(moved.fighterId(), moved.movementPointsUsed()));
                sink.send(new FightResponse.FightActionFinished(moved.fighterId()));
            }
            case FightNotification.SpellCast spell -> showSpell(spell);
            case FightNotification.FighterTackled tackled -> {
                sink.send(new FightResponse.FightActionStarted(tackled.fighterId()));
                sink.send(new FightResponse.FighterTackled(tackled.fighterId()));
                if (tackled.movementPointsLost() > 0) {
                    sink.send(new FightResponse.MovementPointsUsed(tackled.fighterId(), tackled.movementPointsLost()));
                }
                sink.send(new FightResponse.FightActionFinished(tackled.fighterId()));
            }
            case FightNotification.FightEnded ended -> sink.send(InGameMapper.toFightEnd(ended));
            case FightNotification.ChallengeShown shown -> sink.send(new FightResponse.FightChallengeShown(
                    shown.challenge().type().id(), shown.challenge().target(), shown.challenge().bonus(),
                    shown.challenge().bonus()));
            case FightNotification.TrialShown trial -> sink.send(new FightResponse.FightTrialShown(
                    trial.challengeId(), trial.target(), trial.achievementId()));
            case FightNotification.ChallengeTargetShown target ->
                    sink.send(new FightResponse.ChallengeTargetShown(target.fighterId(), target.cellId()));
            case FightNotification.ChallengeResolved resolved ->
                    sink.send(new FightResponse.FightChallengeResolved(resolved.challengeId(), resolved.succeeded()));
            case FightNotification.FightLeft left -> sink.send(new FightResponse.FightLeft());
            case FightNotification.FighterFled fled -> {
                sink.send(new FightResponse.FighterDied(fled.fighterId(), fled.fighterId()));
                sink.send(new ChatResponse.ServerNotice(fled.name() + " a abandonné le combat.", NOTICE_COLOR));
            }
            case FightNotification.HunterSurvived survived ->
                    sink.send(new ChatResponse.InfoMessage(HUNTER_SURVIVED, survived.hunterName()));
            case FightNotification.EnemyRevivalRefused refused ->
                    sink.send(new ChatResponse.InfoMessage(ENEMY_REVIVAL_REFUSED, ""));
            case FightNotification.FighterDisconnected gone -> sink.send(new ChatResponse.InfoMessage(FIGHTER_GONE,
                    gone.name() + '~' + gone.turnsToComeBack()));
            case FightNotification.FighterStillAway away -> sink.send(new ChatResponse.InfoMessage(FIGHTER_STILL_AWAY,
                    away.name() + '~' + away.turnsToComeBack()));
            case FightNotification.FighterBack back ->
                    sink.send(new ChatResponse.InfoMessage(FIGHTER_BACK, back.name()));
            case FightNotification.FighterAbandoned abandoned -> {
                sink.send(new FightResponse.FighterDied(abandoned.fighterId(), abandoned.fighterId()));
                sink.send(new ChatResponse.ServerNotice(abandoned.name() + " n'est pas revenu à temps.",
                        NOTICE_COLOR));
            }
        }
    }

    /** Le sort part (ou échoue), ses effets s'affichent un à un, puis les PA dépensés. */
    private void showSpell(FightNotification.SpellCast spell) {
        long caster = spell.casterId();
        sink.send(new FightResponse.FightActionStarted(caster));
        if (spell.spellId() == Weapon.SPELL_ID) {
            showCloseCombat(spell);
            return;
        }
        if (spell.kind() == SpellCasting.Kind.CRITICAL_FAILURE) {
            sink.send(new FightResponse.CriticalFailure(caster, spell.spellId()));
        } else {
            if (spell.kind() == SpellCasting.Kind.CRITICAL_HIT) {
                sink.send(new FightResponse.CriticalHit(caster, spell.spellId()));
            }
            sink.send(new FightResponse.SpellCastShown(caster, spell.spellId(), spell.cellId(),
                    spell.animation().spriteId(), spell.spellLevel(), spell.animation().spriteInfos()));
        }
        spell.events().forEach(event -> showEvent(caster, event));
        sink.send(new FightResponse.ActionPointsUsed(caster, spell.actionPoints()));
        sink.send(new FightResponse.SpellActionFinished(caster));
    }

    /** Un coup d'arme (ou à mains nues) : ses propres paquets 303, 304 et 305, puis ses effets comme un sort. */
    private void showCloseCombat(FightNotification.SpellCast attack) {
        long caster = attack.casterId();
        if (attack.kind() == SpellCasting.Kind.CRITICAL_FAILURE) {
            sink.send(new FightResponse.CloseCombatCriticalFailure(caster));
        } else {
            if (attack.kind() == SpellCasting.Kind.CRITICAL_HIT) {
                sink.send(new FightResponse.CloseCombatCriticalHit(caster));
            }
            sink.send(new FightResponse.CloseCombatShown(caster, attack.cellId()));
        }
        attack.events().forEach(event -> showEvent(caster, event));
        sink.send(new FightResponse.ActionPointsUsed(caster, attack.actionPoints()));
        sink.send(new FightResponse.SpellActionFinished(caster));
    }

    private static String describe(List<Integer> hand) {
        if (hand.isEmpty()) {
            return "Main vide.";
        }
        String worth = switch (CardCombination.of(hand)) {
            case NOTHING -> "aucune combinaison";
            case PAIR -> "paire";
            case TWO_PAIRS -> "double paire";
            case THREE_OF_A_KIND -> "brelan";
            case FOUR_OF_A_KIND -> "carré";
        };
        return "Main : " + hand.stream().map(suit -> SUITS.get(suit - 1)).collect(Collectors.joining(", "))
                + " (" + worth + ").";
    }

    /** Un effet de sort, vu depuis celui qui en est la source. */
    private void showEvent(long source, SpellCasting.Event event) {
        switch (event) {
            case SpellCasting.Event.LifeChanged life ->
                    sink.send(new FightResponse.LifeChanged(source, life.fighterId(), life.delta(),
                            life.element().map(InGameMapper::toElement)));
            case SpellCasting.Event.Died died -> sink.send(new FightResponse.FighterDied(source, died.fighterId()));
            case SpellCasting.Event.Withdrawn withdrawn ->
                    sink.send(new MapResponse.ActorRemoved(withdrawn.fighterId()));
            case SpellCasting.Event.BuffAdded added -> showBuff(added.fighterId(), added.buff(), true);
            case SpellCasting.Event.PointsDodged dodged -> sink.send(new FightResponse.PointsDodged(
                    dodged.actionPoints(), source, dodged.fighterId(), dodged.amount()));
            case SpellCasting.Event.DamageReduced reduced ->
                    sink.send(new FightResponse.DamageReduced(reduced.fighterId(), reduced.amount()));
            case SpellCasting.Event.StateRemoved removed ->
                    sink.send(new FightResponse.StateChanged(source, removed.fighterId(), removed.stateId(), false));
            case SpellCasting.Event.CardDrawn drawn -> sink.send(new ChatResponse.ServerNotice(drawn.name() + " pioche : "
                    + SUITS.get(drawn.hand().getLast() - 1) + ". " + describe(drawn.hand()), NOTICE_COLOR));
            case SpellCasting.Event.HandPlayed played -> sink.send(new ChatResponse.ServerNotice(played.name()
                    + " joue ses cartes. " + describe(played.hand()), NOTICE_COLOR));
            case SpellCasting.Event.BuffsRefreshed refreshed -> {
                // le client ne sait pas retirer un seul effet : il oublie tout, puis reprend ceux qui restent
                sink.send(new FightResponse.BuffsRemoved(refreshed.fighterId(), refreshed.fighterId()));
                refreshed.kept().stream().filter(buff -> !Fight.isRidingState(buff))
                        .forEach(buff -> showBuff(refreshed.fighterId(), buff, false));
            }
            case SpellCasting.Event.BuffsRemoved removed ->
                    sink.send(new FightResponse.BuffsRemoved(source, removed.fighterId()));
            case SpellCasting.Event.TurnSkipped skipped ->
                    sink.send(new FightResponse.TurnSkipped(source, skipped.fighterId()));
            case SpellCasting.Event.Slid slid ->
                    sink.send(new FightResponse.FighterSlid(source, slid.fighterId(), slid.cellId()));
            case SpellCasting.Event.Teleported teleported ->
                    sink.send(new FightResponse.FighterTeleported(source, teleported.fighterId(), teleported.cellId()));
            case SpellCasting.Event.Summoned summoned -> {
                sink.send(new FightResponse.FighterSummoned(summoned.summonerId(),
                        InGameMapper.toFighter(summoned.summon())));
                sink.send(new FightResponse.TurnOrder(summoned.order()));
            }
            case SpellCasting.Event.Revived revived -> {
                // comme une invocation : le client remet le combattant sur la carte, puis l'ordre de jeu
                sink.send(new FightResponse.FighterSummoned(revived.casterId(),
                        InGameMapper.toFighter(revived.fighter())));
                sink.send(new FightResponse.TurnOrder(revived.order()));
            }
            case SpellCasting.Event.KamasStolen stolen -> {
                // les kamas passent d'un inventaire à l'autre : le joueur reçoit sa fiche à jour
            }
            case SpellCasting.Event.MarkPlaced placed -> queueMark(source, placed.mark(), true);
            case SpellCasting.Event.MarkRevealed revealed -> {
                if (revealed.mark().team() != fightTeam) {
                    revealMark(revealed.mark()).forEach(shown -> queue(source, shown));
                }
            }
            case SpellCasting.Event.Revealed revealed ->
                    sink.send(new FightResponse.Invisibility(source, revealed.fighterId(), 0));
            case SpellCasting.Event.Carried carried ->
                    sink.send(new FightResponse.FighterCarried(carried.carrierId(), carried.carriedId()));
            case SpellCasting.Event.Thrown thrown ->
                    sink.send(new FightResponse.FighterThrown(thrown.carrierId(), thrown.cellId()));
        }
    }

    /**
     * Le changement se voit tout de suite (texte au-dessus de la cible), puis l'effet rejoint sa liste.
     *
     * @param added l'effet vient d'être posé ; sinon il est remontré à un joueur qui revient en combat, dont la
     *              vue des combattants compte déjà ses bonus et malus
     */
    private void showBuff(long targetId, Buff buff, boolean added) {
        SpellEffect source = buff.source();
        String param1 = parameter(source.param1());
        String param2 = parameter(source.param2());
        String param3 = parameter(source.param3());
        switch (buff.effect()) {
            case Buff.Effect.Modifier modifier -> {
                if (added) {
                    sink.send(new FightResponse.StatChanged(buff.effectId(), buff.casterId(), targetId,
                            modifier.amount(), buff.remainingTurns()));
                }
                param1 = String.valueOf(Math.abs(modifier.amount()));
                param2 = "";
            }
            case Buff.Effect.State state -> {
                sink.send(new FightResponse.StateChanged(buff.casterId(), targetId, state.stateId(), true));
                param3 = String.valueOf(state.stateId());
            }
            case Buff.Effect.Armor armor -> param1 = String.valueOf(armor.shown());
            case Buff.Effect.Reflect reflect -> param1 = String.valueOf(reflect.amount());
            case Buff.Effect.Poison poison -> {
                // le jet se fait à chaque tour : les paramètres du sort suffisent
            }
            case Buff.Effect.CasterLifePoison poison -> {
                // le pourcentage est dans les paramètres du sort
            }
            case Buff.Effect.Invisible invisible -> sink.send(new FightResponse.Invisibility(buff.casterId(),
                    targetId, buff.remainingTurns()));
            case Buff.Effect.DamageMultiplier multiplier -> param1 = String.valueOf(multiplier.factor());
            case Buff.Effect.Taming taming -> param1 = String.valueOf(taming.percent());
            case Buff.Effect.SoulCapture capture -> param1 = String.valueOf(capture.percent());
            case Buff.Effect.Prey prey -> param1 = String.valueOf(prey.percent());
            case Buff.Effect.CheaperWeapon cheaper -> param1 = String.valueOf(cheaper.actionPoints());
            case Buff.Effect.StrongFists fists -> param1 = String.valueOf(fists.percent());
            case Buff.Effect.SpellCharge charge -> param1 = String.valueOf(charge.percent());
            case Buff.Effect.Rage rage -> param1 = String.valueOf(rage.damage());
            case Buff.Effect.HealingGift gift -> param1 = String.valueOf(gift.damage());
            case Buff.Effect.HealingBurn burn -> param1 = String.valueOf(burn.damage());
            case Buff.Effect.DelayedSpell delayed -> {
                // le sort et son rang sont dans les paramètres du sort
            }
            case Buff.Effect.CardDraw draw -> param1 = String.valueOf(draw.hand());
            case Buff.Effect.Card card -> {
                // sa couleur est dans le numéro de l'effet
            }
            case Buff.Effect.FinalDamage more -> param1 = String.valueOf(more.percent());
            case Buff.Effect.DamagePerSummon more -> param1 = String.valueOf(more.damage());
            case Buff.Effect.DamagePerWound more -> param1 = String.valueOf(more.percent());
            case Buff.Effect.Shelter shelter -> {
                // rien à préciser
            }
            case Buff.Effect.ReturnAtTurnEnd back -> {
                // rien à préciser
            }
            case Buff.Effect.EveryTurnSpell cast -> {
                // le sort et son rang sont dans les paramètres du sort
            }
            case Buff.Effect.Aura aura -> {
                // le sort et son rang sont dans les paramètres du sort
            }
            case Buff.Effect.Untackleable untackleable -> {
                // rien à préciser
            }
            case Buff.Effect.Erosion erosion -> param1 = String.valueOf(erosion.percent());
            case Buff.Effect.SpellBoost boost -> param1 = String.valueOf(boost.spellId());
            case Buff.Effect.Dodge dodge -> param1 = String.valueOf(dodge.percent());
            case Buff.Effect.SpellReflection reflection -> param2 = String.valueOf(reflection.maxGrade());
            case Buff.Effect.Sacrifice sacrifice -> {
                // rien à préciser
            }
            case Buff.Effect.WeaponMastery mastery -> {
                // type d'arme et pourcentage : les paramètres du sort, que le client affiche tels quels
            }
            case Buff.Effect.Appearance appearance -> {
                sink.send(new FightResponse.AppearanceChanged(buff.casterId(), targetId, appearance.defaultGfxId(),
                        appearance.gfxId(), buff.remainingTurns()));
                param3 = String.valueOf(appearance.gfxId());
            }
            case Buff.Effect.ActionPointPoison poison -> {
                param1 = String.valueOf(poison.actionPoints());
                param2 = String.valueOf(poison.life());
            }
            case Buff.Effect.Gamble gamble -> {
                param1 = String.valueOf(gamble.damageFactor());
                param2 = String.valueOf(gamble.healFactor());
                param3 = String.valueOf(gamble.percent());
            }
            case Buff.Effect.FixedRolls rolls -> {
                // rien à préciser
            }
            case Buff.Effect.HealOnAttack heal -> param3 = String.valueOf(heal.percent());
            case Buff.Effect.TriggeredSpell triggered -> {
                param1 = String.valueOf(triggered.spellId());
                param2 = String.valueOf(triggered.grade());
            }
            case Buff.Effect.Punishment punishment -> {
                param1 = String.valueOf(punishment.statEffectId());
                param2 = String.valueOf(punishment.max());
                param3 = String.valueOf(punishment.turns());
            }
        }
        sink.send(new FightResponse.BuffShown(buff.effectId(), targetId, param1, param2, param3,
                buff.remainingTurns(), buff.spellId()));
    }

    /**
     * Un effet parti : le client compte lui-même les tours de sa liste, mais il faut lui dire de retirer états,
     * invisibilité et apparence ; et, quand le lanceur est tombé avant la fin, de rendre les PA et PM.
     */
    private void endBuff(Fight.EndedBuff ended) {
        long fighterId = ended.fighterId();
        Buff buff = ended.buff();
        switch (buff.effect()) {
            case Buff.Effect.State state ->
                    sink.send(new FightResponse.StateChanged(fighterId, fighterId, state.stateId(), false));
            case Buff.Effect.Invisible invisible ->
                    sink.send(new FightResponse.Invisibility(buff.casterId(), fighterId, 0));
            case Buff.Effect.Appearance appearance -> sink.send(new FightResponse.AppearanceChanged(fighterId,
                    fighterId, appearance.defaultGfxId(), appearance.defaultGfxId(), 0));
            case Buff.Effect.Modifier modifier when ended.casterFell() && modifier.amount() != 0
                    && (modifier.statistic() == Statistic.ACTION_POINTS
                    || modifier.statistic() == Statistic.MOVEMENT_POINTS) -> {
                boolean actionPoints = modifier.statistic() == Statistic.ACTION_POINTS;
                int effectId = modifier.amount() > 0 ? (actionPoints ? 101 : 127) : (actionPoints ? 111 : 128);
                sink.send(new FightResponse.PointsChanged(effectId, fighterId, fighterId, -modifier.amount()));
            }
            default -> {
                // le client retire l'effet de sa liste tout seul
            }
        }
    }

    /**
     * Un glyphe se montre à tous. Un piège ne se montre qu'au camp de son poseur, et à ceux d'en face qui l'ont
     * découvert (Repérage, Perception) ; il ne disparaît que de l'écran de ceux qui le voyaient.
     */
    private List<FightResponse> markChanges(Mark mark, boolean added) {
        if (added) {
            return !mark.trap() ? drawn(mark) : mark.team() == fightTeam ? revealMark(mark) : List.of();
        }
        return !mark.trap() || shownTraps.remove(mark.cellId()) ? erased(mark) : List.of();
    }

    private void showMark(Mark mark, boolean added) {
        markChanges(mark, added).forEach(sink::send);
    }

    /** Comme {@link #showMark}, mais à la suite de ce que le client est en train de montrer. */
    private void queueMark(long source, Mark mark, boolean added) {
        List<FightResponse> changes = markChanges(mark, added);
        changes.forEach(change -> queue(source, change));
        if (added) {
            // Un nouveau piège sur la même cellule ne doit pas s'effacer avec l'ancien.
            leaving.removeIf(gone -> gone.cellId() == mark.cellId());
        } else if (!changes.isEmpty()) {
            leaving.add(mark);
        }
    }

    private void queue(long source, FightResponse change) {
        sink.send(new FightResponse.Queued(source, change));
    }

    private List<FightResponse> revealMark(Mark mark) {
        return shownTraps.add(mark.cellId()) ? drawn(mark) : List.of();
    }

    /** La zone colorée et, pour un piège, la mine plantée en son centre. */
    private static List<FightResponse> drawn(Mark mark) {
        FightResponse zone = new FightResponse.ZoneMarked(true, mark.cellId(), mark.size(), mark.color());
        return mark.trap() ? List.of(zone, new FightResponse.TrapMine(true, mark.cellId())) : List.of(zone);
    }

    private static List<FightResponse> erased(Mark mark) {
        FightResponse zone = new FightResponse.ZoneMarked(false, mark.cellId(), mark.size(), mark.color());
        return mark.trap() ? List.of(zone, new FightResponse.TrapMine(false, mark.cellId())) : List.of(zone);
    }

    private static String parameter(int value) {
        return value == 0 ? "" : String.valueOf(value);
    }
}
