package fr.emu129.application.service.npc;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.IntSupplier;
import java.util.function.IntUnaryOperator;
import java.util.function.Predicate;
import java.util.stream.Stream;

import fr.emu129.application.port.in.game.TeleportResult;
import fr.emu129.application.port.in.game.TeleportUseCase;
import fr.emu129.application.port.in.npc.DialogStep;
import fr.emu129.application.port.in.npc.TalkToNpcUseCase;
import fr.emu129.application.port.out.BankRepository;
import fr.emu129.application.port.out.ChatNotification;
import fr.emu129.application.port.out.MapRepository;
import fr.emu129.application.port.out.NpcRepository;
import fr.emu129.application.port.out.OnlinePlayer;
import fr.emu129.application.port.out.PartyNotification;
import fr.emu129.application.port.out.PresenceRegistry;
import fr.emu129.application.service.character.Allegiances;
import fr.emu129.application.service.character.ClassPlaces;
import fr.emu129.application.service.event.GiftMissions;
import fr.emu129.application.service.game.MapPopulations;
import fr.emu129.application.service.item.Gifts;
import fr.emu129.application.service.job.Jobs;
import fr.emu129.application.service.prison.Prisons;
import fr.emu129.application.service.quest.Quests;
import fr.emu129.application.service.social.KnownEmotes;
import fr.emu129.application.service.social.MarriageService;
import fr.emu129.domain.alignment.Allegiance;
import fr.emu129.domain.character.Breed;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.item.ItemConditions;
import fr.emu129.domain.monster.ArrangedFight;
import fr.emu129.domain.npc.AnswerAction;
import fr.emu129.domain.npc.DialogPassage;
import fr.emu129.domain.npc.Npc;
import fr.emu129.domain.npc.NpcAnswer;
import fr.emu129.domain.npc.NpcQuestion;
import fr.emu129.domain.npc.Vision;
import fr.emu129.domain.world.MapPosition;

/**
 * Suit la conversation de chaque joueur : seule une réponse proposée par la question en cours est acceptée.
 * Les effets d'une réponse s'enchaînent dans l'ordre : prix à payer, dons d'objets ou de kamas, métier appris, puis question
 * suivante, téléportation, ouverture du coffre en banque ou fermeture. Un maître de métier qui ne peut pas
 * apprendre son métier au joueur le lui dit (question 336) au lieu de poursuivre. Une réponse sans effet ferme simplement le
 * dialogue.
 *
 * <p>Les quêtes changent l'accueil d'un PNJ selon où en est le joueur ; une réponse peut commencer une quête,
 * remplir un objectif ou donner de l'expérience avant d'enchaîner.
 *
 * <p>Un gardien de donjon ne propose ses passages qu'à celui qui a la clef, et la prend avant de le laisser passer.
 */
public final class TalkToNpcService implements TalkToNpcUseCase {

    /** L'heure tant que le serveur ne donne pas la sienne (tellHourWith). */
    private static final int NOON = 12;
    /** « Désolé, je ne peux pas vous apprendre ce métier… » */
    static final int JOB_REFUSED_QUESTION = 336;

    private static final int DARK_VLAD = 107;

    static final String REFUSED = "Vous n'avez pas ce que cette personne demande, ou vous possédez déjà ce qu'elle offre.";

    private final PresenceRegistry presence;
    private final MapRepository maps;
    private final MapPopulations populations;
    private final NpcRepository npcs;
    private final TeleportUseCase teleport;
    private final Gifts gifts;
    private final BankRepository banks;
    private final Optional<Jobs> jobs;
    private final Optional<Quests> quests;
    private final Optional<Passages> passages;
    private final Optional<DialogConditions> conditions;
    private final Optional<Allegiances> allegiances;
    private volatile BiConsumer<CharacterId, AnswerAction.Reset.Kind> resets = (character, kind) -> { };
    private volatile Consumer<CharacterId> hunts = character -> { };
    private volatile Consumer<CharacterId> soulVessels = character -> { };
    private volatile BiConsumer<CharacterId, Integer> looks = (character, gfxId) -> { };
    private volatile BiConsumer<CharacterId, Integer> outfits = (character, templateId) -> { };
    private volatile IntUnaryOperator dice = sides -> {
        throw new IllegalStateException("Aucun dé : appeler gambleWith");
    };
    private volatile Predicate<Vision> fortunes = vision -> false;
    private volatile IntSupplier hour = () -> NOON;
    private volatile Optional<KnownEmotes> emotes = Optional.empty();
    private volatile Optional<SpellForgetting> forgetting = Optional.empty();
    private volatile Optional<MarriageService> marriages = Optional.empty();
    private volatile Optional<ClassPlaces> classPlaces = Optional.empty();
    private volatile Optional<Minigames> minigames = Optional.empty();
    private volatile Optional<Prisons> prisons = Optional.empty();
    private volatile Optional<GiftMissions> giftMissions = Optional.empty();
    private final Map<CharacterId, Conversation> conversations = new ConcurrentHashMap<>();

    public TalkToNpcService(PresenceRegistry presence, MapRepository maps, MapPopulations populations,
                            NpcRepository npcs, TeleportUseCase teleport, Gifts gifts, BankRepository banks) {
        this(presence, maps, populations, npcs, teleport, gifts, banks, Optional.empty());
    }

    /** @param jobs métiers, appris chez les maîtres de métier ; vide pour aucun */
    public TalkToNpcService(PresenceRegistry presence, MapRepository maps, MapPopulations populations,
                            NpcRepository npcs, TeleportUseCase teleport, Gifts gifts, BankRepository banks,
                            Optional<Jobs> jobs) {
        this(presence, maps, populations, npcs, teleport, gifts, banks, jobs, Optional.empty());
    }

    /**
     * @param jobs   métiers, appris chez les maîtres de métier ; vide pour aucun
     * @param quests quêtes, qui changent les dialogues ; vide pour aucune
     */
    public TalkToNpcService(PresenceRegistry presence, MapRepository maps, MapPopulations populations,
                            NpcRepository npcs, TeleportUseCase teleport, Gifts gifts, BankRepository banks,
                            Optional<Jobs> jobs, Optional<Quests> quests) {
        this(presence, maps, populations, npcs, teleport, gifts, banks, jobs, quests, Optional.empty());
    }

    /**
     * @param jobs     métiers, appris chez les maîtres de métier ; vide pour aucun
     * @param quests   quêtes, qui changent les dialogues ; vide pour aucune
     * @param passages entrées et sorties de donjon ; vide pour aucune
     */
    public TalkToNpcService(PresenceRegistry presence, MapRepository maps, MapPopulations populations,
                            NpcRepository npcs, TeleportUseCase teleport, Gifts gifts, BankRepository banks,
                            Optional<Jobs> jobs, Optional<Quests> quests, Optional<Passages> passages) {
        this(presence, maps, populations, npcs, teleport, gifts, banks, jobs, quests, passages, Optional.empty(),
                Optional.empty());
    }

    /**
     * @param jobs        métiers, appris chez les maîtres de métier ; vide pour aucun
     * @param quests      quêtes, qui changent les dialogues ; vide pour aucune
     * @param passages    entrées et sorties de donjon ; vide pour aucune
     * @param conditions  à qui s'adressent questions et réponses ; vide pour les ignorer
     * @param allegiances camps des personnages, que des PNJ font changer ; vide pour aucun
     */
    public TalkToNpcService(PresenceRegistry presence, MapRepository maps, MapPopulations populations,
                            NpcRepository npcs, TeleportUseCase teleport, Gifts gifts, BankRepository banks,
                            Optional<Jobs> jobs, Optional<Quests> quests, Optional<Passages> passages,
                            Optional<DialogConditions> conditions, Optional<Allegiances> allegiances) {
        this.conditions = Objects.requireNonNull(conditions, "conditions");
        this.allegiances = Objects.requireNonNull(allegiances, "allegiances");
        this.passages = Objects.requireNonNull(passages, "passages");
        this.jobs = Objects.requireNonNull(jobs, "jobs");
        this.quests = Objects.requireNonNull(quests, "quests");
        this.presence = Objects.requireNonNull(presence, "presence");
        this.maps = Objects.requireNonNull(maps, "maps");
        this.populations = Objects.requireNonNull(populations, "populations");
        this.npcs = Objects.requireNonNull(npcs, "npcs");
        this.teleport = Objects.requireNonNull(teleport, "teleport");
        this.gifts = Objects.requireNonNull(gifts, "gifts");
        this.banks = Objects.requireNonNull(banks, "banks");
    }

    /**
     * @param reset  rend à un joueur les points de ses caractéristiques ou de ses sorts
     * @param spells laisse un joueur choisir un sort à oublier
     */
    public void resetWith(BiConsumer<CharacterId, AnswerAction.Reset.Kind> reset, SpellForgetting spells) {
        this.resets = Objects.requireNonNull(reset, "reset");
        this.forgetting = Optional.of(spells);
    }

    /** @param weddings les mariages, que célèbre et défait un prêtre */
    public void marryWith(MarriageService weddings) {
        this.marriages = Optional.of(weddings);
    }

    /** @param games les jeux de la foire */
    public void playWith(Minigames games) {
        this.minigames = Optional.of(games);
    }

    /** @param wear fait mettre à un joueur un objet de son sac */
    public void dressWith(BiConsumer<CharacterId, Integer> wear) {
        this.outfits = Objects.requireNonNull(wear, "wear");
    }

    /** @param change donne ce dessin à ce joueur ; 0 lui rend le sien */
    public void changeLooksWith(BiConsumer<CharacterId, Integer> change) {
        this.looks = Objects.requireNonNull(change, "change");
    }

    /** @param search cherche une cible à traquer pour ce joueur */
    public void huntWith(Consumer<CharacterId> search) {
        this.hunts = Objects.requireNonNull(search, "search");
    }

    /** @param delivery remet au PNJ le fragment de Dofus plein d'âmes de ce joueur */
    public void handOverSoulVesselsWith(Consumer<CharacterId> delivery) {
        this.soulVessels = Objects.requireNonNull(delivery, "delivery");
    }

    /** @param roll tire un nombre de 0 au nombre donné, exclu ; 0 fait gagner */
    public void gambleWith(IntUnaryOperator roll) {
        this.dice = Objects.requireNonNull(roll, "roll");
    }

    /** @param places où sont les statues de chaque classe, où des PNJ envoient */
    public void leadToClassStatuesWith(ClassPlaces places) {
        this.classPlaces = Optional.of(places);
    }

    /** @param known les attitudes, que des PNJ apprennent */
    public void teachEmotesWith(KnownEmotes known) {
        this.emotes = Optional.of(known);
    }

    /** @param sees ce que les voyantes voient se vérifier */
    public void foretellWith(Predicate<Vision> sees) {
        this.fortunes = Objects.requireNonNull(sees, "sees");
    }

    /** @param currentHour l'heure du serveur, de 0 à 23 */
    public void tellHourWith(IntSupplier currentHour) {
        this.hour = Objects.requireNonNull(currentHour, "currentHour");
    }

    /** @param known les prisons, dont les gardiens parlent autrement à ceux qu'ils retiennent */
    public void guardPrisonsWith(Prisons known) {
        this.prisons = Optional.of(known);
    }

    /** @param missions les missions de Félix Nowel, qui décident de ce qu'il dit à chacun */
    public void assignGiftMissionsWith(GiftMissions missions) {
        this.giftMissions = Optional.of(missions);
    }

    @Override
    public DialogStep startDialog(CharacterId characterId, int npcActorId) {
        conversations.remove(characterId);
        Optional<OnlinePlayer> player = presence.find(characterId);
        if (player.isEmpty()) {
            return new DialogStep.Refused("not in game");
        }
        Optional<Npc> npc = npcOn(player.get().mapId(), npcActorId);
        if (npc.isEmpty()) {
            return new DialogStep.Refused("no NPC " + npcActorId + " on map " + player.get().mapId());
        }
        int templateId = npc.get().template().id();
        int mapId = player.get().mapId();
        OptionalInt greeting = prisons.map(known -> known.greetingFor(player.get(), templateId))
                .orElse(OptionalInt.empty());
        if (greeting.isEmpty()) {
            greeting = giftMissions.map(known -> known.greetingFor(player.get(), templateId))
                    .orElse(OptionalInt.empty());
        }
        if (greeting.isEmpty()) {
            greeting = quests.map(known -> known.greetingFor(characterId, templateId, mapId))
                    .orElse(OptionalInt.empty());
        }
        if (greeting.isEmpty()) {
            greeting = npcs.findGreetingOn(mapId, templateId);
        }
        if (greeting.isEmpty() && npc.get().template().talks()) {
            greeting = OptionalInt.of(npc.get().template().greetingQuestionId());
        }
        if (greeting.isEmpty()) {
            return new DialogStep.Refused("NPC " + templateId + " has no dialog");
        }
        return ask(player.get(), npcActorId, greeting.getAsInt());
    }

    private Optional<Npc> npcOn(int mapId, int npcActorId) {
        return maps.findById(mapId).map(populations::of).flatMap(population -> population.npcs().stream()
                .filter(found -> found.actorId() == npcActorId)
                .findFirst());
    }

    /** Les effets de la réponse, dont le prix est celui de ce joueur, compté dans la monnaie du PNJ. */
    private List<AnswerAction> actionsOf(NpcAnswer answer, OnlinePlayer player, int npcActorId) {
        return answer.actions().stream()
                .map(action -> action instanceof AnswerAction.Pay cost
                        ? cost.forLevel(player.character().level()) : action)
                .map(action -> action instanceof AnswerAction.Pay cost && cost.ownCurrency() > 0
                        ? npcOn(player.mapId(), npcActorId).map(npc -> npcs.findCurrency(npc.template().id()))
                                .filter(OptionalInt::isPresent)
                                .<AnswerAction>map(currency -> cost.in(currency.getAsInt()))
                                .orElseThrow(() -> new IllegalStateException(
                                        "No currency to pay answer " + answer.id() + " to NPC " + npcActorId))
                        : action)
                .toList();
    }

    @Override
    public DialogStep answer(CharacterId characterId, int questionId, int answerId) {
        Conversation conversation = conversations.get(characterId);
        Optional<OnlinePlayer> player = presence.find(characterId);
        if (conversation == null || player.isEmpty() || conversation.question().id() != questionId
                || !conversation.answers().contains(answerId)) {
            conversations.remove(characterId);
            return new DialogStep.Refused("unexpected answer " + answerId + " to question " + questionId);
        }
        Optional<NpcAnswer> answer = npcs.findAnswer(answerId);
        Optional<DialogPassage> passage = conversation.passageOf(answerId);
        if (passage.isPresent()) {
            conversations.remove(characterId);
            return take(characterId, passage.get(), answer.map(NpcAnswer::actions).orElse(List.of()));
        }
        if (answer.isEmpty()) {
            conversations.remove(characterId);
            return new DialogStep.Ended();
        }
        List<AnswerAction> actions = actionsOf(answer.get(), player.get(), conversation.npcActorId());
        if (actions.contains(new AnswerAction.LeavePrison(true))
                && !prisons.map(known -> known.canPayBail(characterId)).orElse(false)) {
            conversations.remove(characterId);
            return new DialogStep.Ended();
        }
        Optional<AnswerAction.Pay> unpaid = actions.stream()
                .filter(AnswerAction.Pay.class::isInstance).map(AnswerAction.Pay.class::cast)
                .filter(cost -> !passages.map(known -> known.canPay(characterId, cost)).orElse(false))
                .findFirst();
        if (unpaid.isPresent()) {
            return refuse(player.get(), conversation.npcActorId(), unpaid.get());
        }
        if (actions.stream().anyMatch(AnswerAction.ForgetSpell.class::isInstance)) {
            conversations.remove(characterId);
            forgetting.ifPresent(known -> known.open(characterId, actions.stream()
                    .filter(AnswerAction.Pay.class::isInstance).map(AnswerAction.Pay.class::cast).findFirst()));
            return new DialogStep.Ended();
        }
        for (AnswerAction action : actions) {
            switch (action) {
                case AnswerAction.AskQuestion next -> {
                    return ask(player.get(), conversation.npcActorId(), next.questionId());
                }
                case AnswerAction.Foretell future -> {
                    Optional<Vision> seen = future.visions().stream().filter(fortunes).findFirst();
                    if (seen.isPresent()) {
                        return ask(player.get(), conversation.npcActorId(), seen.get().questionId());
                    }
                }
                case AnswerAction.Teleport destination -> {
                    conversations.remove(characterId);
                    return teleport(characterId, destination.destination());
                }
                case AnswerAction.GoToClassStatue statue -> {
                    conversations.remove(characterId);
                    return classPlaces.map(places -> teleport(characterId,
                                    statueOf(player.get().character().breed(), statue.place(), places)))
                            .orElseGet(DialogStep.Ended::new);
                }
                case AnswerAction.LeavePrison release -> {
                    conversations.remove(characterId);
                    return leavePrison(characterId, release.bail());
                }
                case AnswerAction.OpenBank bank -> {
                    conversations.remove(characterId);
                    return new DialogStep.BankRequested();
                }
                case AnswerAction.StartFight fight -> {
                    conversations.remove(characterId);
                    return request(characterId, fight.fight());
                }
                case AnswerAction.ForgetSpell forget -> {
                    // La fenêtre s'est ouverte plus haut, sans rien prendre au joueur.
                }
                case AnswerAction.Marry marry -> {
                    conversations.remove(characterId);
                    marriages.ifPresent(known -> known.beginCeremony(characterId, conversation.npcActorId()));
                    return new DialogStep.Ended();
                }
                case AnswerAction.EndDialog end -> {
                    conversations.remove(characterId);
                    return new DialogStep.Ended();
                }
                case AnswerAction.Pay cost -> passages.ifPresent(known -> known.pay(characterId, cost));
                case AnswerAction.Gift gift -> give(characterId, gift);
                case AnswerAction.Gamble gamble -> {
                    if (dice.applyAsInt(gamble.oneIn()) != 0) {
                        return ask(player.get(), conversation.npcActorId(), gamble.lostQuestion());
                    }
                    if (gamble.prize() > 0) {
                        gifts.giveKamas(characterId, gamble.prize());
                    }
                }
                case AnswerAction.PlayMinigame play -> {
                    conversations.remove(characterId);
                    return minigames.map(known -> known.start(characterId, play.game()))
                            .orElseGet(DialogStep.Ended::new);
                }
                case AnswerAction.SpinWheel spin -> {
                    conversations.remove(characterId);
                    boolean won = dice.applyAsInt(spin.jackpot().oneIn()) == 0;
                    return minigames.map(known -> known.spin(characterId, spin.jackpot(), won))
                            .orElseGet(DialogStep.Ended::new);
                }
                case AnswerAction.LearnJob learn -> {
                    boolean learned = jobs.map(known -> known.learn(characterId, learn.jobId()))
                            .filter(Jobs.Learning.Learned.class::isInstance)
                            .isPresent();
                    if (!learned) {
                        return ask(player.get(), conversation.npcActorId(), JOB_REFUSED_QUESTION);
                    }
                }
            }
        }
        conversations.remove(characterId);
        return new DialogStep.Ended();
    }

    /** Rien n'est pris ni donné ; le PNJ s'explique, ou un message le fait pour lui. */
    private DialogStep refuse(OnlinePlayer player, int npcActorId, AnswerAction.Pay cost) {
        if (cost.refusedQuestion().isPresent()) {
            return ask(player, npcActorId, cost.refusedQuestion().getAsInt());
        }
        conversations.remove(player.character().id());
        player.connection().notify(new ChatNotification.Information(REFUSED));
        return new DialogStep.Ended();
    }

    /** Le gardien prend la clef, donne ce que la réponse rapporte, puis fait passer le joueur. */
    private DialogStep take(CharacterId characterId, DialogPassage passage, List<AnswerAction> actions) {
        if (!passages.map(known -> known.pay(characterId, passage)).orElse(false)) {
            return new DialogStep.Ended();
        }
        for (AnswerAction action : actions) {
            if (action instanceof AnswerAction.Gift gift) {
                give(characterId, gift);
            }
        }
        return teleport(characterId, passage.destination());
    }

    private DialogStep leavePrison(CharacterId characterId, boolean bail) {
        return prisons.filter(known -> known.tryRelease(characterId, bail))
                .map(known -> teleport(characterId, known.releasePositionOf(characterId)))
                .orElseGet(DialogStep.Ended::new);
    }

    private static MapPosition statueOf(Breed breed, AnswerAction.GoToClassStatue.Place place, ClassPlaces places) {
        return switch (place) {
            case INCARNAM -> places.incarnam(breed);
            case ASTRUB -> places.astrub(breed);
        };
    }

    /** Un combat qui se joue ailleurs attend que le joueur y soit ; il n'a pas lieu si le joueur ne peut pas y aller. */
    private DialogStep request(CharacterId characterId, ArrangedFight fight) {
        if (fight.scene().isEmpty()) {
            return new DialogStep.FightRequested(fight, Optional.empty());
        }
        MapPosition place = fight.scene().get().place();
        return teleport.teleport(characterId, place.mapId(), OptionalInt.of(place.cellId()))
                instanceof TeleportResult.Teleported arrived
                ? new DialogStep.FightRequested(fight, Optional.of(arrived)) : new DialogStep.Ended();
    }

    private DialogStep teleport(CharacterId characterId, MapPosition destination) {
        TeleportResult result = teleport.teleport(characterId, destination.mapId(),
                OptionalInt.of(destination.cellId()));
        return result instanceof TeleportResult.Teleported teleported
                ? new DialogStep.Teleported(teleported)
                : new DialogStep.Ended();
    }

    private void give(CharacterId characterId, AnswerAction.Gift gift) {
        switch (gift) {
            case AnswerAction.GiveItem item -> gifts.giveItem(characterId, item.templateId(), item.quantity(), false);
            case AnswerAction.WearItem worn -> outfits.accept(characterId, worn.templateId());
            case AnswerAction.GiveOneOf draw -> give(characterId, draw.lots().get(dice.applyAsInt(draw.lots().size())));
            case AnswerAction.AssignGiftMission mission ->
                    giftMissions.ifPresent(known -> known.assign(characterId));
            case AnswerAction.ReturnCrate crate -> giftMissions.ifPresent(known -> known.returnCrate(characterId));
            case AnswerAction.GiveKamas kamas -> gifts.giveKamas(characterId, kamas.amount());
            case AnswerAction.GiveExperience experience ->
                    quests.ifPresent(known -> known.giveExperience(characterId, experience.amount()));
            case AnswerAction.LearnSpell spell ->
                    quests.ifPresent(known -> known.learnSpells(characterId, List.of(spell.spellId())));
            case AnswerAction.LearnBreedSpell spells -> presence.find(characterId)
                    .map(player -> spells.spellIdsByBreed().get(player.character().breed().id()))
                    .ifPresent(spellId -> quests.ifPresent(known -> known.learnSpells(characterId, List.of(spellId))));
            case AnswerAction.Reset reset -> resets.accept(characterId, reset.kind());
            case AnswerAction.StartHunt hunt -> hunts.accept(characterId);
            case AnswerAction.HandOverSoulVessel vessel -> soulVessels.accept(characterId);
            case AnswerAction.ChangeLook look -> looks.accept(characterId, look.gfxId());
            case AnswerAction.Divorce divorce -> marriages.ifPresent(known -> known.divorce(characterId));
            case AnswerAction.JoinAlignment camp ->
                    allegiances.ifPresent(known -> known.join(characterId, camp.alignment()));
            case AnswerAction.RaiseAlignment raise ->
                    allegiances.ifPresent(known -> known.raiseLevel(characterId, raise.alignment(), raise.level()));
            case AnswerAction.LeaveOrder left ->
                    allegiances.ifPresent(known -> known.change(characterId, Allegiance::leavingOrder));
            case AnswerAction.StartQuest start -> quests.ifPresent(known -> known.start(characterId, start.questId()));
            case AnswerAction.StartNextQuest next ->
                    quests.ifPresent(known -> known.startNext(characterId, next.questIds()));
            case AnswerAction.MoveToStep move ->
                    quests.ifPresent(known -> known.moveToStep(characterId, move.stepId()));
            case AnswerAction.PointCompass compass -> maps.findById(compass.mapId())
                    .ifPresent(map -> presence.find(characterId).ifPresent(player -> player.connection()
                            .notify(new PartyNotification.CompassPointed(map.coordinates()))));
            case AnswerAction.HandOverSouls souls ->
                    quests.ifPresent(known -> known.handOverSouls(characterId, souls.npcTemplateId()));
            case AnswerAction.Custom custom -> custom.effect().accept(characterId);
            case AnswerAction.CompleteObjective done ->
                    quests.ifPresent(known -> known.completeObjective(characterId, done.objectiveId()));
        }
    }

    @Override
    public void leaveDialog(CharacterId characterId) {
        conversations.remove(characterId);
    }

    @Override
    public void forgetSpell(CharacterId characterId, OptionalInt spellId) {
        forgetting.ifPresent(known -> spellId.ifPresentOrElse(spell -> known.forgetSpell(characterId, spell),
                () -> known.cancel(characterId)));
    }

    @Override
    public Optional<TeleportResult.Teleported> finishScenario(CharacterId characterId, int outcome) {
        return minigames.flatMap(known -> known.finish(characterId, outcome));
    }

    @Override
    public void leaveScenario(CharacterId characterId) {
        minigames.ifPresent(known -> known.leave(characterId));
    }

    /** Pose cette question, ou celle qui la remplace pour ce joueur. */
    private DialogStep ask(OnlinePlayer player, int npcActorId, int askedQuestionId) {
        int questionId = npcs.findQuestion(askedQuestionId).stream()
                .flatMap(asked -> asked.redirects().stream())
                .filter(redirect -> redirect.isOpenAt(hour.getAsInt()) && concerns(player, redirect.conditions()))
                .mapToInt(NpcQuestion.Redirect::questionId)
                .findFirst().orElse(askedQuestionId);
        Optional<NpcQuestion> question = npcs.findQuestion(questionId);
        if (question.isEmpty()) {
            conversations.remove(player.character().id());
            return new DialogStep.Ended();
        }
        CharacterId characterId = player.character().id();
        question.get().emotes().forEach(emoteId -> emotes.ifPresent(known -> known.learn(characterId, emoteId)));
        // La carte du moment : une réponse a pu déplacer le joueur depuis le début du dialogue.
        int mapId = presence.find(characterId).map(OnlinePlayer::mapId).orElse(player.mapId());
        List<DialogPassage> offered = passages.map(known -> known.offeredTo(characterId, mapId, questionId))
                .orElse(List.of());
        boolean takesNoCurrency = npcOn(mapId, npcActorId)
                .map(npc -> npcs.findCurrency(npc.template().id()).isEmpty()).orElse(true);
        List<Integer> replies = question.get().answers().stream()
                .filter(answerId -> !takesNoCurrency || !asksForCurrency(answerId))
                .filter(answerId -> !lacksFollower(characterId, answerId))
                .filter(answerId -> suitsMarriage(characterId, answerId))
                .filter(answerId -> suitsMission(characterId, answerId))
                .filter(answerId -> concerns(player, question.get().conditionsOf(answerId)))
                .toList();
        Conversation conversation = new Conversation(npcActorId, question.get(), replies, offered);
        conversations.put(characterId, conversation);
        long bankCost = question.get().mentionsBankCost()
                ? banks.load(player.character().accountId()).openingCost()
                : 0;
        return new DialogStep.Question(npcActorId, questionId,
                question.get().parametersFor(player.character().name().value(), bankCost, jackpotOf(question.get()),
                        minutesOf(question.get())),
                conversation.answers());
    }

    /** Arrondi à la minute du dessus : « 0 minute » voudrait dire qu'il est déjà là. */
    private long minutesOf(NpcQuestion question) {
        return question.mentionsDarkVlad()
                ? populations.timeBeforeReturnOf(DARK_VLAD).map(left -> left.toMinutes() + 1).orElse(1L)
                : 0;
    }

    /** La cagnotte que met en jeu l'une des réponses de cette question. */
    private long jackpotOf(NpcQuestion question) {
        if (!question.mentionsJackpot() || minigames.isEmpty()) {
            return 0;
        }
        return question.answers().stream().flatMap(answerId -> npcs.findAnswer(answerId).stream())
                .flatMap(answer -> answer.actions().stream())
                .filter(AnswerAction.SpinWheel.class::isInstance).map(AnswerAction.SpinWheel.class::cast)
                .mapToLong(spin -> minigames.get().amountOf(spin.jackpot()))
                .findFirst().orElse(0);
    }

    /** Le personnage tel qu'il est maintenant : une réponse a pu le changer depuis le début du dialogue. */
    private boolean concerns(OnlinePlayer player, ItemConditions asked) {
        OnlinePlayer current = presence.find(player.character().id()).orElse(player);
        return conditions.map(known -> known.areMetBy(current, asked)).orElse(true);
    }

    /** Une réponse payée dans la monnaie du PNJ ne se propose que chez ceux qui en ont une. */
    private boolean asksForCurrency(int answerId) {
        return npcs.findAnswer(answerId).stream().flatMap(answer -> answer.actions().stream())
                .anyMatch(action -> action instanceof AnswerAction.Pay cost && cost.ownCurrency() > 0);
    }

    /** On ne marie que les célibataires, et l'on ne divorce que marié. */
    private boolean suitsMarriage(CharacterId characterId, int answerId) {
        return npcs.findAnswer(answerId).stream().flatMap(answer -> answer.actions().stream())
                .allMatch(action -> switch (action) {
                    case AnswerAction.Marry marry -> !isMarried(characterId);
                    case AnswerAction.Divorce divorce -> isMarried(characterId);
                    default -> true;
                });
    }

    /** Félix ne change d'avis qu'au bout de deux heures, et ne reprend que la caisse qu'on lui rapporte. */
    private boolean suitsMission(CharacterId characterId, int answerId) {
        return npcs.findAnswer(answerId).stream().flatMap(answer -> answer.actions().stream())
                .allMatch(action -> switch (action) {
                    case AnswerAction.AssignGiftMission mission ->
                            giftMissions.map(known -> known.mayAssign(characterId)).orElse(false);
                    case AnswerAction.ReturnCrate crate ->
                            giftMissions.map(known -> known.bringsCrate(characterId)).orElse(false);
                    default -> true;
                });
    }

    private boolean isMarried(CharacterId characterId) {
        return marriages.map(known -> known.isMarried(characterId)).orElse(false);
    }

    private boolean lacksFollower(CharacterId characterId, int answerId) {
        return passages.isPresent() && npcs.findAnswer(answerId).stream()
                .flatMap(answer -> answer.actions().stream())
                .filter(AnswerAction.Pay.class::isInstance).map(AnswerAction.Pay.class::cast)
                .anyMatch(cost -> passages.get().lacksFollower(characterId, cost));
    }

    /**
     * @param replies  réponses de la question qui s'adressent à ce joueur
     * @param passages passages que le joueur peut payer, proposés avant les autres réponses
     */
    private record Conversation(int npcActorId, NpcQuestion question, List<Integer> replies,
                                List<DialogPassage> passages) {

        List<Integer> answers() {
            return Stream.concat(passages.stream().map(DialogPassage::answerId), replies.stream())
                    .distinct()
                    .toList();
        }

        Optional<DialogPassage> passageOf(int answerId) {
            return passages.stream().filter(passage -> passage.answerId() == answerId).findFirst();
        }
    }
}
