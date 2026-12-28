package fr.emu129.application.port.out;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.OptionalLong;

import fr.emu129.domain.alignment.Alignment;
import fr.emu129.domain.alignment.Allegiance;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.character.CharacterSheet;
import fr.emu129.domain.character.Characteristic;
import fr.emu129.domain.character.LifeState;
import fr.emu129.domain.character.PlayerCharacter;
import fr.emu129.domain.character.Spellbook;
import fr.emu129.domain.chat.ChatChannel;
import fr.emu129.domain.chat.ChatText;
import fr.emu129.domain.chat.Dice;
import fr.emu129.domain.conquest.Prism;
import fr.emu129.domain.fight.Buff;
import fr.emu129.domain.fight.Fight;
import fr.emu129.domain.fight.FightPlaces;
import fr.emu129.domain.fight.FightRewards;
import fr.emu129.domain.fight.FightTeam;
import fr.emu129.domain.fight.FightType;
import fr.emu129.domain.fight.Fighter;
import fr.emu129.domain.fight.Mark;
import fr.emu129.domain.fight.SpellCasting;
import fr.emu129.domain.fight.TeamOption;
import fr.emu129.domain.fight.challenge.Challenge;
import fr.emu129.domain.guild.GuildIdentity;
import fr.emu129.domain.guild.TaxCollector;
import fr.emu129.domain.guild.TaxCollectorId;
import fr.emu129.domain.hunt.Hunt;
import fr.emu129.domain.hunt.HuntSearchStatus;
import fr.emu129.domain.item.Accessories;
import fr.emu129.domain.item.EquipmentSlot;
import fr.emu129.domain.item.GroundItem;
import fr.emu129.domain.item.Item;
import fr.emu129.domain.item.ItemEffect;
import fr.emu129.domain.item.ItemId;
import fr.emu129.domain.item.ItemSuperType;
import fr.emu129.domain.item.Pets;
import fr.emu129.domain.item.SpellBoost;
import fr.emu129.domain.item.WornItemSet;
import fr.emu129.domain.job.CharacterJobs;
import fr.emu129.domain.job.Forgemagic;
import fr.emu129.domain.job.JobProgress;
import fr.emu129.domain.merchant.Shop;
import fr.emu129.domain.monster.MonsterGroup;
import fr.emu129.domain.npc.Npc;
import fr.emu129.domain.social.Emotes;
import fr.emu129.domain.spell.SpellAnimation;
import fr.emu129.domain.world.GameMap;
import fr.emu129.domain.world.InteractiveObjectFrame;
import fr.emu129.domain.world.MapActor;
import fr.emu129.domain.world.MapCoordinates;
import fr.emu129.domain.world.MovementPath;
import fr.emu129.domain.world.Orientation;
import fr.emu129.domain.world.ReadableDocument;

/** Ce qu'un joueur en jeu doit apprendre de ce qui se passe autour de lui. */
public sealed interface GameNotification {

    /** Un personnage apparaît sur la carte. */
    record PlayerAppeared(MapActor actor) implements GameNotification {
        public PlayerAppeared {
            Objects.requireNonNull(actor, "actor");
        }
    }

    /** Un personnage commence à se déplacer sur la carte. */
    record PlayerMoving(CharacterId characterId, MovementPath path) implements GameNotification {
        public PlayerMoving {
            Objects.requireNonNull(characterId, "characterId");
            Objects.requireNonNull(path, "path");
        }
    }

    /** Un groupe de monstres se promène sur la carte. */
    record MonsterGroupMoving(int actorId, MovementPath path) implements GameNotification {
        public MonsterGroupMoving {
            Objects.requireNonNull(path, "path");
        }
    }

    /** Des PNJ ou des groupes de monstres apparaissent sur la carte. */
    record InhabitantsAppeared(List<Npc> npcs, List<MonsterGroup> monsterGroups) implements GameNotification {
        public InhabitantsAppeared {
            npcs = List.copyOf(npcs);
            monsterGroups = List.copyOf(monsterGroups);
        }
    }

    /** Un PNJ ou un groupe de monstres quitte la carte. */
    record InhabitantRemoved(int actorId) implements GameNotification {
    }

    /** Un personnage quitte la carte. */
    record PlayerDisappeared(CharacterId characterId) implements GameNotification {
        public PlayerDisappeared {
            Objects.requireNonNull(characterId, "characterId");
        }
    }

    /**
     * Un message de discussion.
     *
     * @param attachments objets liés au message, transmis tels quels par le client
     */
    record ChatMessageReceived(ChatChannel channel, PlayerCharacter speaker, ChatText text, String attachments)
            implements GameNotification {
        public ChatMessageReceived {
            Objects.requireNonNull(channel, "channel");
            Objects.requireNonNull(speaker, "speaker");
            Objects.requireNonNull(text, "text");
            Objects.requireNonNull(attachments, "attachments");
        }
    }

    /** Un joueur a lancé des dés sur un canal. */
    record DiceRolled(ChatChannel channel, PlayerCharacter roller, Dice dice, int total)
            implements GameNotification {
        public DiceRolled {
            Objects.requireNonNull(channel, "channel");
            Objects.requireNonNull(roller, "roller");
            Objects.requireNonNull(dice, "dice");
        }
    }

    /**
     * Un personnage se sert d'un objet du décor (puiser, couper…) : il s'anime pendant durationMillis.
     *
     * @param animation animation du personnage, numérotée comme dans le client ; vide : celle de l'outil qu'il
     *                  porte (récoltes)
     */
    record InteractiveObjectUsed(CharacterId characterId, int cellId, int durationMillis, OptionalInt animation)
            implements GameNotification {
        public InteractiveObjectUsed {
            Objects.requireNonNull(characterId, "characterId");
            Objects.requireNonNull(animation, "animation");
        }

        public InteractiveObjectUsed(CharacterId characterId, int cellId, int durationMillis, int animation) {
            this(characterId, cellId, durationMillis, OptionalInt.of(animation));
        }
    }

    /** Un objet du décor change d'image (puits qui se vide, se remplit) ; usable : on peut cliquer dessus. */
    record InteractiveObjectChanged(int cellId, InteractiveObjectFrame frame, boolean usable)
            implements GameNotification {
        public InteractiveObjectChanged {
            Objects.requireNonNull(frame, "frame");
        }
    }

    /** Des portes de la carte s'ouvrent ou se ferment : ces cellules se traversent (open), ou ne se traversent plus. */
    record PassagesChanged(List<Integer> cellIds, boolean open) implements GameNotification {
        public PassagesChanged {
            cellIds = List.copyOf(cellIds);
        }
    }

    /** Les attitudes que le joueur peut prendre désormais. */
    record EmotesChanged(Emotes emotes) implements GameNotification {
        public EmotesChanged {
            Objects.requireNonNull(emotes, "emotes");
        }
    }

    /** Il vient d'apprendre cette attitude : le client l'annonce dans le chat. */
    record EmoteLearned(int emoteId) implements GameNotification {
    }

    /** Un personnage joue une attitude ; sans attitude, il reprend sa pose normale. */
    record EmotePlayed(CharacterId characterId, OptionalInt emoteId) implements GameNotification {
        public EmotePlayed {
            Objects.requireNonNull(characterId, "characterId");
            Objects.requireNonNull(emoteId, "emoteId");
        }
    }

    /** Un smiley apparaît au-dessus d'un personnage. */
    record SmileyShown(CharacterId characterId, int smileyId) implements GameNotification {
        public SmileyShown {
            Objects.requireNonNull(characterId, "characterId");
        }
    }

    /** Un personnage se tourne. */
    record DirectionChanged(CharacterId characterId, Orientation orientation) implements GameNotification {
        public DirectionChanged {
            Objects.requireNonNull(characterId, "characterId");
            Objects.requireNonNull(orientation, "orientation");
        }
    }

    /** Un objet apparaît dans l'inventaire du joueur. */
    record ItemAdded(Item item) implements GameNotification {
        public ItemAdded {
            Objects.requireNonNull(item, "item");
        }
    }

    /** Les effets d'un objet du joueur changent (Obvijevan associé, nourri…) : le client le remplace. */
    record ItemChanged(Item item) implements GameNotification {
        public ItemChanged {
            Objects.requireNonNull(item, "item");
        }
    }

    /** Le nombre d'exemplaires d'un objet du joueur change. */
    record ItemQuantityChanged(ItemId itemId, int quantity) implements GameNotification {
        public ItemQuantityChanged {
            Objects.requireNonNull(itemId, "itemId");
        }
    }

    /** Un objet du joueur est porté ailleurs, ou rangé dans le sac (emplacement vide). */
    record ItemMoved(ItemId itemId, Optional<EquipmentSlot> slot) implements GameNotification {
        public ItemMoved {
            Objects.requireNonNull(itemId, "itemId");
            Objects.requireNonNull(slot, "slot");
        }
    }

    /**
     * Les objets portés d'une panoplie changent : ceux qui restent portés et le bonus qu'ils donnent. Aucun
     * modèle quand le joueur n'en porte plus.
     */
    record SpellBoosted(SpellBoost boost) implements GameNotification {
        public SpellBoosted {
            Objects.requireNonNull(boost, "boost");
        }
    }

    record ItemSetChanged(int setId, List<Integer> wornTemplateIds, List<ItemEffect> bonus)
            implements GameNotification {
        public ItemSetChanged {
            wornTemplateIds = List.copyOf(wornTemplateIds);
            bonus = List.copyOf(bonus);
        }

        public static ItemSetChanged of(WornItemSet worn) {
            return new ItemSetChanged(worn.set().id(), worn.templateIds(), worn.bonus());
        }

        public static ItemSetChanged removed(int setId) {
            return new ItemSetChanged(setId, List.of(), List.of());
        }
    }

    /** Un objet du joueur disparaît. */
    record ItemRemoved(ItemId itemId) implements GameNotification {
        public ItemRemoved {
            Objects.requireNonNull(itemId, "itemId");
        }
    }

    /** Le joueur reçoit des objets (message dans la discussion). */
    record ItemsReceived(int templateId, int quantity) implements GameNotification {
    }

    /** Le joueur reçoit des kamas (message dans la discussion). */
    /** Objets remis à un PNJ (quête) : « Tu as perdu %1 '%2'. » */
    record ItemsGiven(int templateId, int quantity) implements GameNotification {
    }

    /** Un objet favori ne quitte pas l'inventaire et ne se détruit pas. */
    record FavoriteItemKept() implements GameNotification {
    }

    /** « Nouvelle quête : %1 ». */
    record QuestStarted(int questId) implements GameNotification {
    }

    /** « Quête mise à jour : %1 » : un objectif rempli, ou une étape franchie. */
    record QuestUpdated(int questId) implements GameNotification {
    }

    /** Un objectif de succès avance. */
    record AchievementAdvanced(int achievementId, int objectiveId, int progress) implements GameNotification {
    }

    /**
     * Un succès vient d'être obtenu.
     *
     * @param score total de ses points de succès
     */
    record AchievementCompleted(int achievementId, Instant at, boolean rewardAvailable, int score)
            implements GameNotification {
        public AchievementCompleted {
            Objects.requireNonNull(at, "at");
        }
    }

    /** La récompense d'un succès a été reçue. */
    record AchievementRewarded(int achievementId) implements GameNotification {
    }

    /** « Quête terminée : %1 ». */
    record QuestFinished(int questId) implements GameNotification {
    }

    record KamasReceived(long amount) implements GameNotification {
    }

    /** Pods utilisés et transportables du joueur. */
    record PodsChanged(int used, int max) implements GameNotification {
    }

    /** La fiche du joueur change (équipement, kamas…). */
    record CharacteristicsChanged(CharacterSheet sheet) implements GameNotification {
        public CharacteristicsChanged {
            Objects.requireNonNull(sheet, "sheet");
        }
    }

    /** La vie du joueur remonte désormais d'un point toutes les intervalMillis (debout ou assis). */
    record LifeRegenerationChanged(int intervalMillis) implements GameNotification {
    }

    /** Une défaite a coûté de l'énergie au joueur : message dans la discussion. */
    record EnergyLost(int points) implements GameNotification {
    }

    /** Le joueur regagne de l'énergie (potion…) : message dans la discussion. */
    record EnergyRestored(int points) implements GameNotification {
    }

    /** L'énergie du joueur est dangereusement basse : fenêtre d'avertissement. */
    record EnergyLow(int points) implements GameNotification {
    }

    /** Mort dans un donjon, où les tombes sont interdites : la sienne est à son point de sauvegarde. */
    record TombForbidden() implements GameNotification {
    }

    /** Le joueur vient de mourir, de libérer son âme ou de revenir à la vie. */
    record LifeStateChanged(LifeState state) implements GameNotification {

        public LifeStateChanged {
            Objects.requireNonNull(state, "state");
        }
    }

    /** Le joueur regagne des points de vie (pain, potion…) : message dans la discussion. */
    record LifeRestored(int points) implements GameNotification {
    }

    /** Le joueur gagne de l'expérience en utilisant un objet (parchemin…) : message dans la discussion. */
    record ExperienceGained(long points) implements GameNotification {
    }

    /** Le joueur gagne des points de base d'une caractéristique (parchemin…) : message dans la discussion. */
    record CharacteristicGained(Characteristic characteristic, int points) implements GameNotification {
        public CharacteristicGained {
            Objects.requireNonNull(characteristic, "characteristic");
        }
    }

    /** Le joueur gagne des points de caractéristiques à investir : message dans la discussion. */
    record CharacteristicPointsGained(int points) implements GameNotification {
    }

    /** Le joueur gagne des points de sorts : message dans la discussion. */
    record SpellPointsGained(int points) implements GameNotification {
    }

    /**
     * Le joueur a oublié un niveau d'un sort (potion d'oubli).
     *
     * @param level  niveau qu'avait le sort
     * @param points points de sorts rendus
     */
    record SpellLevelForgotten(int level, int points) implements GameNotification {
    }

    /** Le joueur choisit dans une fenêtre le sort qu'il veut oublier. */
    record SpellForgettingOpened() implements GameNotification {
    }

    /** L'action est interdite sur la carte où se trouve le joueur (potion de rappel en donjon…). */
    record ForbiddenOnMap() implements GameNotification {
    }

    /** Un personnage de la carte lance une fée d'artifice sur une cellule. */
    record FireworkLaunched(CharacterId characterId, int cellId, int gfx, int size) implements GameNotification {
        public FireworkLaunched {
            Objects.requireNonNull(characterId, "characterId");
        }
    }

    /** Le joueur passe à un autre niveau. */
    record LevelChanged(int level) implements GameNotification {
    }

    /** Il vient de quitter une incarnation : il doit se reposer une minute avant la suivante. */
    record IncarnationTooSoon() implements GameNotification {
    }

    /** Les sorts du joueur changent (appris, oubliés, remis au niveau 1, ou ceux d'une incarnation). */
    record SpellsChanged(Spellbook spellbook) implements GameNotification {
        public SpellsChanged {
            Objects.requireNonNull(spellbook, "spellbook");
        }
    }

    /** Le joueur apprend un sort (message dans la discussion). */
    record SpellLearned(int spellId) implements GameNotification {
    }

    /** Tout le livre des métiers : compétences, niveaux et expérience, options. */
    record JobsShown(List<JobProgress> jobs) implements GameNotification {
        public JobsShown {
            jobs = List.copyOf(jobs);
        }
    }

    /** L'expérience des métiers a changé, sans nouveau niveau. */
    record JobExperienceChanged(List<JobProgress> jobs) implements GameNotification {
        public JobExperienceChanged {
            jobs = List.copyOf(jobs);
        }
    }

    /** « Tu as appris le métier %1. » */
    record JobLearned(int jobId) implements GameNotification {
    }

    /** Le métier ne peut pas être appris. */
    record JobLearningRefused(CharacterJobs.Refusal refusal, int jobId) implements GameNotification {
    }

    /** « Ton métier %1 passe niveau %2. » */
    record JobLevelReached(int jobId, int level) implements GameNotification {
    }

    /** Le métier est oublié et quitte le livre des métiers. */
    record JobForgotten(int jobId) implements GameNotification {
    }

    /**
     * Le métier que le joueur exerce change : celui de l'outil qu'il porte, s'il exerce ce métier. Le client
     * propose les compétences de ce métier sur les objets du décor.
     */
    record CurrentJobChanged(OptionalInt jobId) implements GameNotification {
        public CurrentJobChanged {
            Objects.requireNonNull(jobId, "jobId");
        }
    }

    /** Le nombre d'exemplaires qu'un personnage vient de récolter, affiché au-dessus de sa tête. */
    record HarvestedQuantityShown(CharacterId characterId, int quantity) implements GameNotification {
        public HarvestedQuantityShown {
            Objects.requireNonNull(characterId, "characterId");
        }
    }

    /** Un personnage de la carte change d'objets visibles. */
    record AccessoriesChanged(CharacterId characterId, Accessories accessories) implements GameNotification {
        public AccessoriesChanged {
            Objects.requireNonNull(characterId, "characterId");
            Objects.requireNonNull(accessories, "accessories");
        }
    }

    /** Sa place dans son camp a changé ; 0 s'il est redevenu neutre. */
    record SpecializationChanged(int specializationId) implements GameNotification {
    }

    /**
     * Ce qui vient de changer dans son honneur, son déshonneur ou son niveau d'alignement.
     *
     * @param values nombres à dire au joueur, dans l'ordre du message
     */
    record AllegianceChanged(Event event, List<Integer> values) implements GameNotification {

        public AllegianceChanged {
            Objects.requireNonNull(event, "event");
            values = List.copyOf(values);
        }

        public enum Event {
            HONOUR_WON,
            HONOUR_LOST,
            /** Perdu pour avoir rangé ses ailes. */
            HONOUR_GIVEN_UP,
            GRADE_UP,
            GRADE_DOWN,
            DISGRACE_WON,
            DISGRACE_REDEEMED,
            /** Points gagnés, puis niveau atteint. */
            LEVEL_RAISED
        }
    }

    /** Un personnage de la carte change d'allure (MORPH, SIZE) : tous le redessinent. */
    record AppearanceChanged(MapActor actor) implements GameNotification {
        public AppearanceChanged {
            Objects.requireNonNull(actor, "actor");
        }
    }

    /**
     * Un personnage de la carte change de nom ou de titre : tous le retirent puis l'ajoutent de nouveau, car le
     * client ne relit ni l'un ni l'autre sur un personnage déjà affiché.
     */
    record PlayerRedrawn(MapActor actor) implements GameNotification {
        public PlayerRedrawn {
            Objects.requireNonNull(actor, "actor");
        }
    }

    /**
     * Le client du joueur recharge son personnage comme à la sélection (ASK, sorts, panoplies…), puis recrée son
     * contexte de jeu : c'est le seul moyen de lui faire relire son propre nom.
     */
    record CharacterReloaded() implements GameNotification {
    }

    /** Le joueur se retrouve sur une autre carte (maître du jeu, potion, maison…) : son client doit la charger. */
    record TeleportedAway(CharacterId characterId, GameMap map) implements GameNotification {
        public TeleportedAway {
            Objects.requireNonNull(characterId, "characterId");
            Objects.requireNonNull(map, "map");
        }
    }

    /** Son arme éthérée, usée jusqu'au bout, vient de disparaître. */
    record WeaponVanished() implements GameNotification {
    }

    /** Une arme à deux mains et un bouclier ne se portent pas ensemble : il a dû lâcher le premier des deux. */
    record HandsFreed(ItemSuperType released) implements GameNotification {
    }

    /** La table du chanil s'ouvre. */
    record KennelOpened(int npcActorId) implements GameNotification {
    }

    /** Le joueur vient de mémoriser le zaap de la carte. */
    record ZaapDiscovered() implements GameNotification {
    }

    /** Message du serveur au seul joueur, dans son tchat. */
    record Information(String text) implements GameNotification {
        public Information {
            Objects.requireNonNull(text, "text");
        }
    }

    /** Annonce d'un maître du jeu, affichée à tous les joueurs en jeu. */
    record Announcement(String text) implements GameNotification {
        public Announcement {
            Objects.requireNonNull(text, "text");
        }
    }

    /** Un joueur propose un échange à un autre ; les deux le voient. */
    record TradeRequested(CharacterId initiator, CharacterId target) implements GameNotification {
        public TradeRequested {
            Objects.requireNonNull(initiator, "initiator");
            Objects.requireNonNull(target, "target");
        }
    }

    /** La demande est acceptée : la table d'échange s'ouvre. */
    record TradeOpened() implements GameNotification {
    }

    /**
     * Des exemplaires d'un objet sont posés sur la table, ou repris (quantité 0).
     *
     * @param own      objet du joueur lui-même ; sinon de l'autre joueur, qui doit le voir en entier
     * @param quantity exemplaires désormais sur la table
     */
    record TradeItemChanged(boolean own, Item item, int quantity) implements GameNotification {
        public TradeItemChanged {
            Objects.requireNonNull(item, "item");
        }
    }

    /** Kamas posés sur la table par le joueur lui-même ou par l'autre. */
    record TradeKamasChanged(boolean own, long kamas) implements GameNotification {
    }

    /** Un des deux joueurs valide ou dévalide l'échange. */
    record TradeReadinessChanged(CharacterId characterId, boolean ready) implements GameNotification {
        public TradeReadinessChanged {
            Objects.requireNonNull(characterId, "characterId");
        }
    }

    /** Fin du commerce (étal ou échange) ; completed si l'échange a eu lieu. */
    record ExchangeClosed(boolean completed) implements GameNotification {
    }

    /** Issue d'une recette à l'atelier. */
    enum CraftResult {
        /** L'objet est fabriqué. */
        CRAFTED,
        /** La recette existe mais a échoué. */
        FAILED,
        /** Ces ingrédients ne donnent rien. */
        NO_RECIPE
    }

    /** Une recette vient d'être tentée à l'atelier ; templateId : l'objet fabriqué (0 si aucun). */
    record CraftEnded(CraftResult result, int templateId) implements GameNotification {
        public CraftEnded {
            Objects.requireNonNull(result, "result");
        }
    }

    /**
     * Une rune ou une potion vient d'être passée : réussite critique, neutre (des effets ont baissé) ou échec (avec
     * ou sans baisse).
     */
    record ForgemagicApplied(Forgemagic.Outcome outcome, boolean lostPower) implements GameNotification {
        public ForgemagicApplied {
            Objects.requireNonNull(outcome, "outcome");
        }
    }

    /** Combien de fois la recette posée sera faite. */
    record CraftQuantityChanged(int quantity) implements GameNotification {
    }

    /** La recette va être faite autant de fois à la suite. */
    record CraftLoopStarted(int total) implements GameNotification {
    }

    /** La recette vient d'être faite pour la done-ième fois sur total. */
    record CraftLoopProgressed(int done, int total) implements GameNotification {
    }

    /** Pourquoi la recette n'est plus refaite. */
    enum CraftLoopEnd {
        /** Tous les objets sont fabriqués. */
        DONE(1),
        /** Le joueur a arrêté. */
        INTERRUPTED(2),
        /** Plus assez d'ingrédients. */
        OUT_OF_INGREDIENTS(3),
        /** La recette ne donne rien. */
        NO_RECIPE(4);

        private final int code;

        CraftLoopEnd(int code) {
            this.code = code;
        }

        public int code() {
            return code;
        }
    }

    record CraftLoopEnded(CraftLoopEnd end) implements GameNotification {
        public CraftLoopEnded {
            Objects.requireNonNull(end, "end");
        }
    }

    /** Un objet du coffre en banque apparaît ou change de quantité : son état complet. */
    record BankItemChanged(Item item) implements GameNotification {
        public BankItemChanged {
            Objects.requireNonNull(item, "item");
        }
    }

    /** Un objet quitte le coffre en banque. */
    record BankItemRemoved(ItemId itemId) implements GameNotification {
        public BankItemRemoved {
            Objects.requireNonNull(itemId, "itemId");
        }
    }

    /** Kamas désormais dans le coffre en banque. */
    record BankKamasChanged(long kamas) implements GameNotification {
    }

    /**
     * Le joueur entre dans un combat, en phase de placement.
     *
     * @param team            son équipe
     * @param placementMillis temps laissé pour se placer
     * @param type            défi, agression ou combat contre des monstres
     */
    record FightJoined(FightTeam team, FightPlaces places, int placementMillis, FightType type)
            implements GameNotification {
        public FightJoined {
            Objects.requireNonNull(team, "team");
            Objects.requireNonNull(places, "places");
            Objects.requireNonNull(type, "type");
        }
    }

    /** Un joueur en défie un autre : le défié peut accepter ou refuser. */
    record ChallengeProposed(long challengerId, long targetId) implements GameNotification {
    }

    /** Le défi est accepté (le combat commence) ou refusé, ou annulé. */
    record ChallengeAnswered(long challengerId, long targetId, boolean accepted) implements GameNotification {
    }

    /** Un joueur en agresse un autre : le combat commence. */
    record PlayerAggressed(long attackerId, long targetId) implements GameNotification {
    }

    /** Un joueur attaque un percepteur : le combat commence. */
    record TaxCollectorAggressed(CharacterId attackerId, TaxCollectorId targetId) implements GameNotification {
    }

    /** Un joueur attaque un prisme : les joueurs de la carte le lisent. */
    record PrismAggressed(CharacterId attackerId, Prism prism) implements GameNotification {
    }

    /** Un prisme apparaît sur la carte : il vient d'être posé, ou il a résisté. */
    record PrismAppeared(Prism prism) implements GameNotification {
    }

    /** Ce qu'il advient de la conquête de territoire. */
    record ConquestChanged(ConquestEvent event) implements GameNotification {
    }

    /** Le joueur qu'il chasse ; vide s'il ne chasse plus personne. */
    record HuntTargetChanged(Optional<CharacterId> targetId) implements GameNotification {
        public HuntTargetChanged {
            Objects.requireNonNull(targetId, "targetId");
        }
    }

    /**
     * Sa recherche d'une cible avance.
     *
     * @param lastOutcome issue de son contrat le plus récent ; vide s'il n'en a jamais eu
     */
    record HuntSearchChanged(HuntSearchStatus before, HuntSearchStatus after, Optional<Hunt.Outcome> lastOutcome)
            implements GameNotification {
        public HuntSearchChanged {
            Objects.requireNonNull(before, "before");
            Objects.requireNonNull(after, "after");
            Objects.requireNonNull(lastOutcome, "lastOutcome");
        }
    }

    /** Le joueur que cherche son parchemin n'est pas en jeu. */
    record HuntTargetNotFound() implements GameNotification {
    }

    /** Les combattants du combat, à dessiner sur leurs cellules. */
    record FightersShown(List<Fighter> fighters) implements GameNotification {
        public FightersShown {
            fighters = List.copyOf(fighters);
        }
    }

    /** Un combattant change de cellule pendant le placement. */
    record FighterPlaced(long fighterId, int cellId) implements GameNotification {
    }

    /** Un combattant se déclare prêt, ou ne l'est plus. */
    record FighterReadinessChanged(long fighterId, boolean ready) implements GameNotification {
    }

    /** Fin du placement : les combattants sur leurs cellules, puis l'ordre de jeu. */
    record FightStarted(List<Fighter> fighters, List<Long> order) implements GameNotification {
        public FightStarted {
            fighters = List.copyOf(fighters);
            order = List.copyOf(order);
        }
    }

    /** Le tour d'un combattant commence, dans ce tour de table ; il a tant de temps pour jouer. */
    record TurnStarted(long fighterId, int turnMillis, int round) implements GameNotification {
    }

    /** Le tour d'un combattant s'achève : l'état de chacun suit. */
    record TurnEnded(long fighterId, List<Fighter> fighters) implements GameNotification {
        public TurnEnded {
            fighters = List.copyOf(fighters);
        }
    }

    /** Un combattant se déplace pendant son tour. */
    record FighterMoving(long fighterId, MovementPath path) implements GameNotification {
        public FighterMoving {
            Objects.requireNonNull(path, "path");
        }
    }

    /** Le déplacement est terminé : il a coûté ces PM. */
    record FighterMoved(long fighterId, int movementPointsUsed) implements GameNotification {
    }

    /**
     * Un sort est parti : son animation, puis ce qu'il a fait, dans l'ordre.
     *
     * @param actionPoints PA dépensés par le lanceur
     */
    record SpellCast(long casterId, int spellId, int spellLevel, int cellId, SpellCasting.Kind kind,
                     int actionPoints, List<SpellCasting.Event> events, SpellAnimation animation)
            implements GameNotification {
        public SpellCast {
            Objects.requireNonNull(kind, "kind");
            Objects.requireNonNull(animation, "animation");
            events = List.copyOf(events);
        }
    }

    /** Début ou fin de son tour : ses poisons (ou soins qui durent, poisons de PA) agissent, dans l'ordre. */
    record LastingEffectsTriggered(long fighterId, List<SpellCasting.Event> events) implements GameNotification {
        public LastingEffectsTriggered {
            events = List.copyOf(events);
        }
    }

    /** Un combattant est entré dans un piège : le piège disparaît et lance son sort. */
    record TrapTriggered(SpellCasting.TrapTriggered trap) implements GameNotification {
        public TrapTriggered {
            Objects.requireNonNull(trap, "trap");
        }
    }

    /**
     * Des effets qui duraient s'en vont, au bout de leur durée ou à la mort de leur lanceur : états,
     * invisibilité et apparence se retirent de l'écran.
     *
     * @param buffs les effets partis, dans l'ordre
     */
    record BuffsEnded(List<Fight.EndedBuff> buffs) implements GameNotification {
        public BuffsEnded {
            buffs = List.copyOf(buffs);
        }
    }

    /**
     * Retour en plein combat : les effets qui durent encore, pour les remettre dans la liste de chaque combattant
     * (leurs bonus sont déjà comptés dans ce qu'il voit des combattants).
     */
    record BuffsShown(Map<Long, List<Buff>> buffs) implements GameNotification {
        public BuffsShown {
            buffs = Map.copyOf(buffs);
        }
    }

    /** Retour en plein combat : les glyphes et les pièges déjà au sol ; chacun n'en voit que ce que son camp voit. */
    record MarksShown(List<Mark> marks) implements GameNotification {
        public MarksShown {
            marks = List.copyOf(marks);
        }
    }

    /** Des glyphes arrivés au bout de leur durée s'en vont. */
    record MarksRemoved(List<Mark> marks) implements GameNotification {
        public MarksRemoved {
            marks = List.copyOf(marks);
        }
    }

    /** Un joueur a quitté le jeu en plein combat : ses tours passent tant qu'il n'est pas revenu. */
    record FighterDisconnected(long fighterId, String name, int turnsToComeBack) implements GameNotification {
        public FighterDisconnected {
            Objects.requireNonNull(name, "name");
        }
    }

    /** La cible d'un chasseur de tête l'a battu. */
    record HunterSurvived(String hunterName) implements GameNotification {
        public HunterSurvived {
            Objects.requireNonNull(hunterName, "hunterName");
        }
    }

    /** On ne ressuscite pas un joueur de la cité ennemie. */
    record EnemyRevivalRefused() implements GameNotification {
    }

    /** Le tour d'un joueur déconnecté passe sans lui. */
    record FighterStillAway(String name, int turnsToComeBack) implements GameNotification {
        public FighterStillAway {
            Objects.requireNonNull(name, "name");
        }
    }

    /** Un joueur déconnecté est revenu dans le combat. */
    record FighterBack(String name) implements GameNotification {
        public FighterBack {
            Objects.requireNonNull(name, "name");
        }
    }

    /** Un ami vient d'entrer en jeu. */
    record FriendArrived(String accountNickname, String characterName) implements GameNotification {
        public FriendArrived {
            Objects.requireNonNull(accountNickname, "accountNickname");
            Objects.requireNonNull(characterName, "characterName");
        }
    }

    /** Un joueur déconnecté n'est pas revenu à temps : il est hors de combat. */
    record FighterAbandoned(long fighterId, String name) implements GameNotification {
        public FighterAbandoned {
            Objects.requireNonNull(name, "name");
        }
    }

    /** Taclé en voulant quitter le contact d'un ennemi : il perd ses PM restants. */
    record FighterTackled(long fighterId, int movementPointsLost) implements GameNotification {
    }

    /**
     * Fin du combat : le tableau des résultats.
     *
     * @param initiatorId celui qui a lancé le combat
     * @param starBonus   bonus en pour cent des étoiles du groupe vaincu (0 sans étoile)
     * @param rounds      nombre de tours joués
     * @param harvest     ce qu'a récolté le percepteur de la carte ; vide sans percepteur
     */
    record FightEnded(long durationMillis, int starBonus, int rounds, long initiatorId, FightType type,
                      List<FightResult> results, Optional<FightResult> harvest) implements GameNotification {
        public FightEnded {
            Objects.requireNonNull(type, "type");
            results = List.copyOf(results);
            Objects.requireNonNull(harvest, "harvest");
        }
    }

    /** Un challenge du combat, montré au début : son numéro, sa cible éventuelle, son bonus. */
    record ChallengeShown(Challenge challenge) implements GameNotification {
        public ChallengeShown {
            Objects.requireNonNull(challenge, "challenge");
        }
    }

    /**
     * Un challenge à réussir contre un gardien de donjon pour obtenir un succès.
     *
     * @param challengeId numéro du challenge dans le client
     */
    record TrialShown(int challengeId, OptionalLong target, int achievementId) implements GameNotification {
        public TrialShown {
            Objects.requireNonNull(target, "target");
        }
    }

    /** La cible d'un challenge, marquée sur sa cellule. */
    record ChallengeTargetShown(long fighterId, int cellId) implements GameNotification {
    }

    /** Un challenge vient d'être réussi ou raté. */
    record ChallengeResolved(int challengeId, boolean succeeded) implements GameNotification {
    }

    /**
     * Une ligne du tableau de fin de combat.
     *
     * @param experienceFloor   pour un joueur, expérience du début de son niveau (0 pour un monstre)
     * @param experienceCeiling pour un joueur, expérience du niveau suivant (0 pour un monstre)
     * @param experienceLocked  vrai pour un joueur qui a verrouillé son expérience
     * @param reward            ce qu'il a gagné (rien pour un perdant ou un monstre)
     * @param honour            dans une agression, ce qu'elle change à son honneur
     */
    record FightResult(Fighter fighter, boolean winner, long experienceFloor, long experience,
                       long experienceCeiling, boolean experienceLocked, FightRewards.Reward reward,
                       Optional<HonourResult> honour) {

        public FightResult {
            Objects.requireNonNull(fighter, "fighter");
            Objects.requireNonNull(reward, "reward");
            Objects.requireNonNull(honour, "honour");
        }
    }

    /**
     * Honneur et déshonneur d'un joueur après une agression.
     *
     * @param honourWon   honneur gagné, négatif s'il en a perdu
     * @param disgraceWon déshonneur gagné, négatif s'il en a racheté
     */
    record HonourResult(Allegiance after, int honourWon, int disgraceWon) {
        public HonourResult {
            Objects.requireNonNull(after, "after");
        }
    }

    /** Le joueur quitte le combat sans attendre sa fin (fuite). */
    record FightLeft() implements GameNotification {
    }

    // ------------------------------------------------------------------ groupe

    /** Une invitation dans un groupe, vue par celui qui invite et par l'invité. */
    record PartyInvited(String inviterName, String invitedName) implements GameNotification {
    }

    /** L'invitation est refusée, annulée ou acceptée : la fenêtre se ferme. */
    record PartyInvitationClosed() implements GameNotification {
    }

    /** Le joueur entre dans un groupe : son chef, puis tous les membres. */
    record PartyJoined(String leaderName, long leaderId, List<PartyMember> members) implements GameNotification {
        public PartyJoined {
            members = List.copyOf(members);
        }
    }

    /** Un nouveau membre arrive dans le groupe. */
    record PartyMemberJoined(PartyMember member) implements GameNotification {
    }

    /** Un membre quitte le groupe. */
    record PartyMemberLeft(long memberId) implements GameNotification {
    }

    /** La vie, le niveau ou l'allure d'un membre du groupe a changé. */
    record PartyMemberChanged(PartyMember member) implements GameNotification {
        public PartyMemberChanged {
            Objects.requireNonNull(member, "member");
        }
    }

    /** La boussole du joueur suit un membre du groupe ; vide quand il arrête de suivre. */
    record PartyMemberFollowed(OptionalLong memberId, Optional<MapCoordinates> position) implements GameNotification {
        public PartyMemberFollowed {
            Objects.requireNonNull(memberId, "memberId");
            Objects.requireNonNull(position, "position");
        }
    }

    /** Le membre du groupe que le joueur suit est arrivé sur une autre carte. */
    record FollowedMemberMoved(MapCoordinates position) implements GameNotification {
        public FollowedMemberMoved {
            Objects.requireNonNull(position, "position");
        }
    }

    /** La boussole du joueur ne montre plus rien. */
    record CompassCleared() implements GameNotification {
    }

    /** Devant toute la carte, le prêtre demande à un personnage s'il veut épouser l'autre ; lui seul peut répondre. */
    record MarriageAsked(long askedId, long otherId, int priestActorId) implements GameNotification {
    }

    /** Devant toute la carte, le prêtre déclare deux personnages mariés, ou renonce à les marier. */
    record MarriageConcluded(long firstId, long secondId, int priestActorId, boolean married)
            implements GameNotification {
    }

    /** Le mariage du joueur est défait. */
    record Divorced(String formerSpouse) implements GameNotification {
        public Divorced {
            Objects.requireNonNull(formerSpouse, "formerSpouse");
        }
    }

    /** Un personnage indique un lieu : la boussole du joueur le montre. */
    record CompassPointed(MapCoordinates position) implements GameNotification {
        public CompassPointed {
            Objects.requireNonNull(position, "position");
        }
    }

    /** Où sont les membres du groupe du joueur. */
    record PartyLocated(List<MemberLocation> members) implements GameNotification {
        public PartyLocated {
            members = List.copyOf(members);
        }
    }

    record MemberLocation(long id, String name, int mapId, MapCoordinates position) {
        public MemberLocation {
            Objects.requireNonNull(name, "name");
            Objects.requireNonNull(position, "position");
        }
    }

    /** Le groupe a un nouveau chef. */
    record PartyLeaderChanged(long leaderId) implements GameNotification {
    }

    /** Le joueur n'est plus dans le groupe : parti, exclu par le chef ({@code kickerId}) ou groupe dissous. */
    record PartyLeft(OptionalLong kickerId) implements GameNotification {
    }

    /** Ce que le groupe montre d'un membre. */
    record PartyMember(PlayerCharacter character, Accessories accessories, int life, int maxLife, int initiative,
                       int prospection) {
        public PartyMember {
            Objects.requireNonNull(character, "character");
            Objects.requireNonNull(accessories, "accessories");
        }
    }

    /** Un livre, un avis ou un panneau s'ouvre à l'écran. */
    record DocumentOpened(ReadableDocument document) implements GameNotification {
        public DocumentOpened {
            Objects.requireNonNull(document, "document");
        }
    }

    // ------------------------------------------------------------------ combats visibles sur la carte

    /** Le joueur commence à regarder un combat, sans y prendre part. */
    record FightWatched(FightType type) implements GameNotification {
        public FightWatched {
            Objects.requireNonNull(type, "type");
        }
    }

    /** Un spectateur arrive dans le combat. */
    record SpectatorArrived(String name) implements GameNotification {
        public SpectatorArrived {
            Objects.requireNonNull(name, "name");
        }
    }

    /** Le combat est ouvert ou fermé aux spectateurs. */
    record SpectatorsAllowed(boolean allowed) implements GameNotification {
    }

    /** Sur la carte, les épées de ce meneur montrent si le combat est fermé aux spectateurs. */
    record FlagClosedToSpectators(long leaderId, boolean closed) implements GameNotification {
    }

    /** Le meneur de l'équipe a changé une option ; seule son équipe reçoit ce message. */
    record TeamOptionChanged(TeamOption option, boolean enabled) implements GameNotification {
        public TeamOptionChanged {
            Objects.requireNonNull(option, "option");
        }
    }

    /** Sur la carte, les épées de ce meneur montrent, ou non, cette option. */
    record FlagOptionChanged(long leaderId, TeamOption option, boolean enabled) implements GameNotification {
        public FlagOptionChanged {
            Objects.requireNonNull(option, "option");
        }
    }

    /** Un combattant montre une case à son équipe. */
    record CellPointed(long fighterId, int cellId) implements GameNotification {
    }

    /** Nombre de combats en cours sur la carte. */
    record FightCountChanged(int fights) implements GameNotification {
    }

    /** Les épées d'un combat en placement sur la carte, une par équipe, avec qui est dedans. */
    record FightFlagShown(int fightId, FightType type, List<FightFlag> flags) implements GameNotification {
        public FightFlagShown {
            flags = List.copyOf(flags);
        }
    }

    /**
     * Une équipe vue de la carte.
     *
     * @param leaderId identifiant à renvoyer pour rejoindre cette équipe
     * @param cellId   où sont plantées ses épées
     * @param alignment camp de l'équipe dans une agression ; vide dans un autre combat
     */
    record FightFlag(long leaderId, int cellId, boolean monsters, Optional<Alignment> alignment,
                     List<Fighter> members) {
        public FightFlag {
            Objects.requireNonNull(alignment, "alignment");
            members = List.copyOf(members);
        }
    }

    /** Le combat a commencé ou s'est terminé : ses épées disparaissent. */
    record FightFlagRemoved(int fightId) implements GameNotification {
    }

    /** Un joueur arrive dans une équipe d'un combat en placement, ou en repart. */
    record FightTeamChanged(long leaderId, List<Fighter> added, List<Long> removed) implements GameNotification {
        public FightTeamChanged {
            added = List.copyOf(added);
            removed = List.copyOf(removed);
        }
    }

    /** Un joueur abandonne le combat en cours : il tombe et quitte le combat. */
    record FighterFled(long fighterId, String name) implements GameNotification {
    }

    /** Dragodindes : voir {@link MountNotice}. */
    record MountChanged(MountNotice notice) implements GameNotification {
        public MountChanged {
            Objects.requireNonNull(notice, "notice");
        }
    }

    /** Guilde : voir {@link GuildEvent}. */
    record GuildChanged(GuildEvent event) implements GameNotification {
        public GuildChanged {
            Objects.requireNonNull(event, "event");
        }
    }

    /** Maisons, leurs coffres et leurs codes : voir {@link HouseEvent}. */
    record HouseChanged(HouseEvent event) implements GameNotification {
        public HouseChanged {
            Objects.requireNonNull(event, "event");
        }
    }

    /** Un percepteur se pose sur la carte, ou y revient après un combat. */
    record TaxCollectorAppeared(TaxCollector collector, GuildIdentity guild, int level) implements GameNotification {
        public TaxCollectorAppeared {
            Objects.requireNonNull(collector, "collector");
            Objects.requireNonNull(guild, "guild");
        }
    }

    /** Un joueur de la carte est passé en mode marchand. */
    record MerchantAppeared(MapActor merchant) implements GameNotification {
        public MerchantAppeared {
            Objects.requireNonNull(merchant, "merchant");
        }
    }

    /** Ce qu'il reste à l'étal que le joueur consulte. */
    record MerchantShopChanged(Shop shop) implements GameNotification {
        public MerchantShopChanged {
            Objects.requireNonNull(shop, "shop");
        }
    }

    /** Hôtels de vente : voir {@link AuctionEvent}. */
    record AuctionChanged(AuctionEvent event) implements GameNotification {
        public AuctionChanged {
            Objects.requireNonNull(event, "event");
        }
    }

    /** Travail à deux dans un atelier : voir {@link JointCraftEvent}. */
    record JointCraftChanged(JointCraftEvent event) implements GameNotification {
        public JointCraftChanged {
            Objects.requireNonNull(event, "event");
        }
    }

    /** Le familier du joueur réagit : content, affamé, oublié, mort… */
    record PetReacted(Pets.Reaction reaction) implements GameNotification {
        public PetReacted {
            Objects.requireNonNull(reaction, "reaction");
        }
    }

    /** La table de troc de ce PNJ s'ouvre. */
    record BarterOpened(int npcActorId) implements GameNotification {
    }

    /** Le PNJ accepte ce que le joueur a posé sur la table, ou ne l'accepte plus. */
    record BarterReadinessChanged(int npcActorId, boolean ready) implements GameNotification {
    }

    /** La table où ressusciter un familier s'ouvre auprès de ce PNJ. */
    record PetResurrectionOpened(int npcActorId) implements GameNotification {
    }

    /** Des objets sont posés au sol. */
    record GroundItemsShown(List<GroundItem> items) implements GameNotification {
        public GroundItemsShown {
            items = List.copyOf(items);
        }
    }

    /** Ce qui était au sol sur cette cellule n'y est plus. */
    record GroundItemGone(int cellId) implements GameNotification {
    }
}
