package fr.emu129.network.game;

import java.time.Instant;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.OptionalLong;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import fr.emu129.application.port.in.admin.ConsoleReply;
import fr.emu129.application.port.in.exchange.ShopOpening;
import fr.emu129.application.port.in.game.MapContents;
import fr.emu129.application.port.in.social.MarriageUseCase;
import fr.emu129.application.port.out.FightFlagNotification;
import fr.emu129.application.port.out.FightNotification;
import fr.emu129.application.port.out.ItemNotification;
import fr.emu129.application.port.out.PartyNotification;
import fr.emu129.domain.alignment.Allegiance;
import fr.emu129.domain.alignment.HonourGrades;
import fr.emu129.domain.auction.AuctionLine;
import fr.emu129.domain.auction.AuctionListing;
import fr.emu129.domain.auction.LotSize;
import fr.emu129.domain.character.BaseCharacteristics;
import fr.emu129.domain.character.CharacterSheet;
import fr.emu129.domain.character.Characteristic;
import fr.emu129.domain.character.Characteristics;
import fr.emu129.domain.character.Color;
import fr.emu129.domain.character.Energy;
import fr.emu129.domain.character.Colors;
import fr.emu129.domain.character.PlayerCharacter;
import fr.emu129.domain.character.Spellbook;
import fr.emu129.domain.character.Stat;
import fr.emu129.domain.character.Stats;
import fr.emu129.domain.character.Title;
import fr.emu129.domain.chat.ChatChannel;
import fr.emu129.domain.fight.Combatant;
import fr.emu129.domain.fight.Element;
import fr.emu129.domain.fight.FightType;
import fr.emu129.domain.fight.Fighter;
import fr.emu129.domain.guild.TaxCollector;
import fr.emu129.domain.item.Accessories;
import fr.emu129.domain.item.EquipmentSlot;
import fr.emu129.domain.item.GroundItem;
import fr.emu129.domain.item.HuntMark;
import fr.emu129.domain.item.Item;
import fr.emu129.domain.item.ItemEffect;
import fr.emu129.domain.item.ItemUse;
import fr.emu129.domain.item.Kennel;
import fr.emu129.domain.item.Keyring;
import fr.emu129.domain.item.LivingItem;
import fr.emu129.domain.item.Pets;
import fr.emu129.domain.item.SoulStone;
import fr.emu129.domain.item.SoulVessel;
import fr.emu129.domain.item.SpellModifierEffect;
import fr.emu129.domain.job.JobProgress;
import fr.emu129.domain.job.JobSkill;
import fr.emu129.domain.merchant.Shop;
import fr.emu129.domain.merchant.ShopItem;
import fr.emu129.domain.monster.MonsterGroup;
import fr.emu129.domain.monster.Resistances;
import fr.emu129.domain.mount.BreedingItem;
import fr.emu129.domain.mount.MountLook;
import fr.emu129.domain.npc.Npc;
import fr.emu129.domain.npc.NpcTemplate;
import fr.emu129.domain.scene.MapActor;
import fr.emu129.domain.world.MapCoordinates;
import fr.emu129.domain.world.MovementPath;
import fr.emu129.domain.world.Orientation;
import fr.emu129.domain.world.PathStep;
import fr.emu129.protocol.codec.PathCodec;
import fr.emu129.protocol.outgoing.ActorView;
import fr.emu129.protocol.outgoing.AuctionResponse;
import fr.emu129.protocol.outgoing.CharacterResponse;
import fr.emu129.protocol.outgoing.CharacteristicsSheet;
import fr.emu129.protocol.outgoing.ExchangeResponse;
import fr.emu129.protocol.outgoing.FightFlagResponse;
import fr.emu129.protocol.outgoing.FightResponse;
import fr.emu129.protocol.outgoing.FighterStats;
import fr.emu129.protocol.outgoing.ItemResponse;
import fr.emu129.protocol.outgoing.ItemView;
import fr.emu129.protocol.outgoing.JobResponse;
import fr.emu129.protocol.outgoing.MapResponse;
import fr.emu129.protocol.outgoing.MerchantResponse;
import fr.emu129.protocol.outgoing.MerchantView;
import fr.emu129.protocol.outgoing.MonsterFighterView;
import fr.emu129.protocol.outgoing.MonsterGroupView;
import fr.emu129.protocol.outgoing.NpcView;
import fr.emu129.protocol.outgoing.PartyResponse;
import fr.emu129.protocol.outgoing.PlayerFighterView;
import fr.emu129.protocol.outgoing.PlayerView;
import fr.emu129.protocol.outgoing.SocialResponse;
import fr.emu129.protocol.outgoing.TaxCollectorFighterView;

/** Traduit les objets du jeu en données du protocole. */
final class InGameMapper {

    /** Symbole du canal général, en entrée comme dans la liste des canaux. */
    private static final int DEFAULT_COLOR = -1;
    private static final int DEFAULT_SCALE = 100;

    private InGameMapper() {
    }

    static SocialResponse.Spouse toSpouse(MarriageUseCase.Spouse spouse) {
        PlayerCharacter character = spouse.character();
        return new SocialResponse.Spouse(character.id().value(), character.name().value(), character.skin(),
                List.of(rgb(character.colors().primary()), rgb(character.colors().secondary()),
                        rgb(character.colors().tertiary())),
                character.level().value(),
                spouse.presence().map(found -> OptionalInt.of(found.mapId())).orElseGet(OptionalInt::empty),
                spouse.presence().map(MarriageUseCase.Presence::fighting).orElse(false), spouse.followed());
    }

    /** Joueurs, puis PNJ, puis groupes de monstres : tout ce que le message GM d'arrivée sur la carte décrit. */
    static List<ActorView> toActors(MapContents contents, Instant now) {
        List<ActorView> actors = new ArrayList<>();
        contents.players().forEach(player -> actors.add(toActor(player)));
        contents.population().npcs().forEach(npc -> actors.add(toNpc(npc)));
        contents.population().monsterGroups().forEach(group -> actors.add(toMonsterGroup(group, now)));
        return actors;
    }

    static NpcView toNpc(Npc npc) {
        NpcTemplate template = npc.template();
        return new NpcView(npc.cellId(), npc.orientation().id(), npc.actorId(), template.id(), template.gfxId(),
                template.scaleX(), template.scaleY(), template.gender(), template.primaryColor(),
                template.secondaryColor(), template.tertiaryColor(), template.accessories(), template.extraClip(),
                template.customArtwork());
    }

    /** Le bonus des étoiles est celui du moment où le groupe est montré. */
    static MonsterGroupView toMonsterGroup(MonsterGroup group, Instant now) {
        return new MonsterGroupView(group.cellId(), group.orientation().id(), group.starBonus(now),
                group.actorId(),
                group.members().stream()
                        .map(member -> new MonsterGroupView.Member(member.monster().id(), member.monster().gfxId(),
                                DEFAULT_SCALE, member.level(), member.monster().colors()))
                        .toList());
    }

    static PlayerView toActor(MapActor actor) {
        PlayerCharacter character = actor.character();
        Colors colors = character.colors().seen(actor.appearance().isBlushing());
        boolean alive = character.energy().isAlive();
        Optional<MountLook> mount = actor.mount().filter(ridden -> alive);
        return new PlayerView(actor.cellId(), actor.orientation().id(), character.id().value(),
                character.name().value(), character.breed().id(),
                alive ? actor.appearance().morph().orElse(character.skin()) : AfterlifeMapper.skin(character),
                actor.appearance().scale(),
                character.gender().id(), character.allegiance().alignment().id(), character.level().value(),
                rgb(colors.primary()), rgb(colors.secondary()), rgb(colors.tertiary()),
                toAccessories(actor.accessories()), mount.map(MountLook::modelId).orElse(0),
                actor.title().map(InGameMapper::toTitle).orElse(""),
                mount.map(MountLook::chameleon).orElse(false),
                AfterlifeMapper.visibleRestrictions(character.energy().state()),
                actor.accessories().follower().orElse(0), actor.guild().map(GuildMapper::toBadge),
                character.allegiance().shownGrade(), character.allegiance().isDisgraced());
    }

    static MerchantView toMerchant(MapActor actor) {
        PlayerCharacter character = actor.character();
        return new MerchantView(actor.cellId(), actor.orientation().id(), character.id().value(),
                character.name().value(), character.skin(), DEFAULT_SCALE, rgb(character.colors().primary()),
                rgb(character.colors().secondary()), rgb(character.colors().tertiary()),
                toAccessories(actor.accessories()), actor.guild().map(GuildMapper::toBadge));
    }

    static MerchantResponse.ShopContent toShopContent(Shop shop) {
        return new MerchantResponse.ShopContent(shop.items().stream().map(InGameMapper::toShopItem).toList());
    }

    static MerchantResponse.ShopItemView toShopItem(ShopItem item) {
        return new MerchantResponse.ShopItemView(toItem(item.item()), item.unitPrice());
    }

    /** « numéro » ou « numéro*paramètre », comme le lit le client dans GM. */
    static String toTitle(Title title) {
        return title.parameter().isEmpty() ? String.valueOf(title.id()) : title.id() + "*" + title.parameter();
    }

    /** Un membre d'équipe tel que le montrent les épées : le nom d'un joueur, le modèle d'un monstre. */
    static FightFlagResponse.FightTeamChanged.Member toTeamMember(Fighter fighter) {
        String name = switch (fighter.combatant()) {
            case Combatant.Player player -> player.character().name().value();
            case Combatant.Monster monster -> String.valueOf(monster.monster().id());
            case Combatant.Collector collector -> collector.name().encoded();
        };
        return new FightFlagResponse.FightTeamChanged.Member(fighter.id(), name, fighter.level());
    }

    /** Qui se bat sous ces épées. */
    /** Message du client (Im0…) qui annonce l'option à l'équipe. */
    static String toMessage(FightNotification.TeamOptionChanged changed) {
        return switch (changed.option()) {
            case PARTY_ONLY -> changed.enabled() ? "093" : "094";
            case CLOSED -> changed.enabled() ? "095" : "096";
            case HELP_WANTED -> changed.enabled() ? "0103" : "0104";
        };
    }

    static FightFlagResponse.FightFlagShown.Side toSide(FightFlagNotification.FightFlag flag) {
        if (flag.members().stream().anyMatch(member -> member.combatant() instanceof Combatant.Collector)) {
            return FightFlagResponse.FightFlagShown.Side.TAX_COLLECTOR;
        }
        return flag.monsters() ? FightFlagResponse.FightFlagShown.Side.MONSTERS
                : FightFlagResponse.FightFlagShown.Side.PLAYERS;
    }

    static MapResponse.MapPoint toPoint(MapCoordinates coordinates) {
        return new MapResponse.MapPoint(coordinates.x(), coordinates.y());
    }

    static PartyResponse.PartyMemberView toPartyMember(PartyNotification.PartyMember member) {
        PlayerCharacter character = member.character();
        return new PartyResponse.PartyMemberView(character.id().value(), character.name().value(), character.skin(),
                rgb(character.colors().primary()), rgb(character.colors().secondary()),
                rgb(character.colors().tertiary()), toAccessories(member.accessories()), member.life(),
                member.maxLife(), character.level().value(), member.initiative(), member.prospection());
    }

    /** Le numéro d'un élément dans les messages de combat. */
    static int toElement(Element element) {
        return switch (element) {
            case NEUTRAL -> 0;
            case EARTH -> 1;
            case FIRE -> 2;
            case WATER -> 3;
            case AIR -> 4;
        };
    }

    /** Un combattant tel que GM le montre en combat ; les combattants regardent tous vers le sud-est. */
    static ActorView toFighter(Fighter fighter) {
        Resistances resistances = fighter.resistances();
        FighterStats stats = new FighterStats(fighter.life(), fighter.actionPoints(), fighter.movementPoints(),
                resistances.neutral(), resistances.earth(), resistances.fire(), resistances.water(), resistances.air(),
                resistances.dodgeActionPoints(), resistances.dodgeMovementPoints(), fighter.team().id(),
                new FighterStats.FixedResistances(fighter.stats().neutralReduction(),
                        fighter.stats().earthReduction(), fighter.stats().fireReduction(),
                        fighter.stats().waterReduction(), fighter.stats().airReduction()));
        int orientation = Orientation.SOUTH_EAST.id();
        return switch (fighter.combatant()) {
            case Combatant.Player player -> {
                PlayerCharacter character = player.character();
                yield new PlayerFighterView(fighter.cellId(), orientation, fighter.id(), character.name().value(),
                        character.breed().id(), player.skin(), DEFAULT_SCALE, character.gender().id(),
                        fighter.level(), character.allegiance().alignment().id(),
                        rgb(player.colors().primary()), rgb(player.colors().secondary()),
                        rgb(player.colors().tertiary()),
                        toAccessories(player.accessories()), stats,
                        player.mount().map(MountLook::modelId).orElse(0),
                        player.mount().map(MountLook::chameleon).orElse(false),
                        character.allegiance().shownGrade());
            }
            case Combatant.Monster monster -> new MonsterFighterView(fighter.cellId(), orientation, fighter.id(),
                    monster.monster().id(), monster.monster().gfxId(), DEFAULT_SCALE, monster.grade(),
                    monster.monster().colors(), stats);
            case Combatant.Collector collector -> new TaxCollectorFighterView(fighter.cellId(), orientation,
                    fighter.id(), collector.name().encoded(), TaxCollector.GFX, DEFAULT_SCALE, fighter.level(), stats);
        };
    }

    static List<FightResponse.FightersPlaced.FighterCell> toFighterCells(List<Fighter> fighters) {
        return fighters.stream().filter(Fighter::alive)
                .map(fighter -> new FightResponse.FightersPlaced.FighterCell(fighter.id(), fighter.cellId()))
                .toList();
    }

    static FightResponse.FightersState toFightersState(List<Fighter> fighters) {
        return new FightResponse.FightersState(fighters.stream()
                .map(fighter -> new FightResponse.FightersState.FighterState(fighter.id(), fighter.dead(),
                        fighter.life(), fighter.actionPoints(), fighter.movementPoints(), fighter.cellId(),
                        fighter.maxLife()))
                .toList());
    }

    static FightResponse.FightEnded.FightResultLine toResultLine(FightNotification.FightResult result) {
        Fighter fighter = result.fighter();
        return new FightResponse.FightEnded.FightResultLine(result.winner(), fighter.id(), nameOf(fighter),
                fighter.level(),
                fighter.dead(), result.experienceFloor(), result.experience(), result.experienceCeiling(),
                result.reward().experience(), result.reward().guildExperience(), result.reward().mountExperience(),
                itemsOf(result),
                result.reward().kamas(), fighter.combatant().gfxId(), result.experienceLocked());
    }

    private static String itemsOf(FightNotification.FightResult result) {
        return result.reward().sortedItems().stream().map(item -> item.getKey() + "~" + item.getValue())
                .collect(Collectors.joining(","));
    }

    /** Le tableau d'une agression ou de l'attaque d'un prisme montre l'honneur ; celui des autres combats, l'expérience. */
    static FightResponse toFightEnd(FightNotification.FightEnded ended) {
        if (ended.type() != FightType.AGGRESSION && ended.type() != FightType.PRISM) {
            return new FightResponse.FightEnded(ended.durationMillis(), ended.starBonus(), ended.rounds(),
                    ended.initiatorId(), ended.results().stream().map(InGameMapper::toResultLine).toList(),
                    ended.harvest().map(InGameMapper::toResultLine));
        }
        return new FightResponse.AggressionEnded(ended.durationMillis(), ended.rounds(), ended.initiatorId(),
                ended.results().stream().map(InGameMapper::toHonourLine).toList());
    }

    private static FightResponse.AggressionEnded.Line toHonourLine(FightNotification.FightResult result) {
        Fighter fighter = result.fighter();
        FightNotification.HonourResult honour = result.honour()
                .orElse(new FightNotification.HonourResult(Allegiance.NEUTRAL, 0, 0));
        Allegiance after = honour.after();
        int grade = after.grade();
        return new FightResponse.AggressionEnded.Line(result.winner(), fighter.id(), nameOf(fighter),
                fighter.level(), fighter.dead(), grade > 0 ? HonourGrades.floorOf(grade) : 0, after.honour(),
                grade > 0 ? HonourGrades.ceilingOf(grade) : 0, honour.honourWon(), grade, after.disgrace(),
                honour.disgraceWon(), itemsOf(result), result.reward().kamas(), result.experienceFloor(),
                result.experience(), result.experienceCeiling(), result.reward().experience(),
                fighter.combatant().gfxId(), result.experienceLocked(), after.alignment().id());
    }

    /** Un joueur par son nom, un monstre par son numéro, un percepteur par les deux numéros du sien. */
    private static String nameOf(Fighter fighter) {
        return switch (fighter.combatant()) {
            case Combatant.Player player -> player.character().name().value();
            case Combatant.Monster monster -> String.valueOf(monster.monster().id());
            case Combatant.Collector collector -> collector.name().encoded();
        };
    }

    static ItemView.Accessories toAccessories(Accessories accessories) {
        return new ItemView.Accessories(templateOf(accessories.weapon()), templateOf(accessories.hat()),
                templateOf(accessories.cape()), templateOf(accessories.pet()), templateOf(accessories.shield()),
                toLook(accessories.livingHat()), toLook(accessories.livingCape()));
    }

    private static ItemView.Accessories.LivingLook toLook(Optional<Accessories.LivingLook> look) {
        return look.map(living -> new ItemView.Accessories.LivingLook(living.itemType(), living.skin()))
                .orElse(ItemView.Accessories.LivingLook.NONE);
    }

    /**
     * Un effet d'objet possédé. Le client lit la valeur des effets d'Obvijevan les clefs d'un trousseau, les
     * combats restants d'une friandise, le métier ou le sort d'une potion d'oubli dans le
     * troisième paramètre, et une date (dernier repas, arrivée au chanil) en trois paramètres : année, mois (à partir de
     * 0) × 100 + jour, heure × 100 + minute.
     */
    static ItemView.Effect toEffect(ItemEffect effect) {
        return switch (effect.effectId()) {
            case LivingItem.TEMPLATE_EFFECT, LivingItem.MOOD_EFFECT, LivingItem.SKIN_EFFECT,
                 LivingItem.ITEM_TYPE_EFFECT, LivingItem.EXPERIENCE_EFFECT, Keyring.KEY_EFFECT,
                 HuntMark.ALIGNMENT_EFFECT, HuntMark.GRADE_EFFECT, HuntMark.LEVEL_EFFECT,
                 ItemUse.REMAINING_FIGHTS, ItemUse.FORGET_JOB, ItemUse.FORGET_SPELL_LEVEL ->
                    ItemView.Effect.raw(effect.effectId(), 0, 0, effect.min());
            case ItemEffect.CRAFTED_BY, ItemEffect.MODIFIED_BY, HuntMark.NAME_EFFECT ->
                    ItemView.Effect.named(effect.effectId(), effect.text());
            case Pets.LIFE_EFFECT, Pets.LAST_FOOD_EFFECT ->
                    ItemView.Effect.raw(effect.effectId(), effect.min(), 0, effect.min());
            // obèse si le deuxième paramètre dépasse 6, maigrichon si c'est le troisième
            case Pets.CORPULENCE_EFFECT -> switch (Pets.Corpulence.of(effect)) {
                case NORMAL -> ItemView.Effect.raw(effect.effectId(), 0, 0, 0);
                case FAT -> ItemView.Effect.raw(effect.effectId(), 7, 7, 7);
                case LEAN -> ItemView.Effect.raw(effect.effectId(), 7, 0, 7);
            };
            case Pets.DEVOURED_EFFECT ->
                    ItemView.Effect.raw(effect.effectId(), Pets.monsterOf(effect), 0, Pets.countOf(effect));
            case SoulStone.CAPTURE_EFFECT -> ItemView.Effect.raw(effect.effectId(), SoulStone.chanceOf(effect), 0,
                    SoulStone.powerOf(effect));
            case SoulStone.SOUL_EFFECT -> ItemView.Effect.raw(effect.effectId(), 0, 0, effect.min());
            case LivingItem.LAST_MEAL_EFFECT, Kennel.RECEIVED_EFFECT -> {
                ZonedDateTime date = Instant.ofEpochSecond(effect.min() * 60L).atZone(ZoneId.systemDefault());
                yield ItemView.Effect.raw(effect.effectId(), date.getYear(),
                        (date.getMonthValue() - 1) * 100 + date.getDayOfMonth(),
                        date.getHour() * 100 + date.getMinute());
            }
            // « Progression : 12,5% » : la partie entière en deuxième paramètre, le dixième en troisième
            case SoulVessel.PROGRESS_EFFECT -> ItemView.Effect.raw(effect.effectId(), 0,
                    SoulVessel.perMille(effect) / 10, SoulVessel.perMille(effect) % 10);
            // « Résistance : reste / maximum » d'une arme éthérée ou d'un objet d'élevage
            case BreedingItem.DURABILITY_EFFECT, Item.COSMETIC_RESISTANCE_EFFECT ->
                    ItemView.Effect.raw(effect.effectId(), 0, effect.min(), effect.max());
            case BreedingItem.EFFICIENCY_EFFECT -> ItemView.Effect.raw(effect.effectId(), 0, 0, effect.min());
            default -> !effect.text().isEmpty() ? ItemView.Effect.named(effect.effectId(), effect.text())
                    : SpellModifierEffect.is(effect.effectId())
                    // bonus de sort d'un objet de classe : le sort en premier paramètre, la valeur en troisième
                    ? ItemView.Effect.raw(effect.effectId(), SpellModifierEffect.spellId(effect), 0,
                    SpellModifierEffect.value(effect))
                    : new ItemView.Effect(effect.effectId(), effect.min(), effect.max());
        };
    }

    static ItemResponse.ItemSetChanged toItemSet(ItemNotification.ItemSetChanged changed) {
        return new ItemResponse.ItemSetChanged(changed.setId(), changed.wornTemplateIds(), changed.bonus().stream()
                .map(effect -> new ItemView.Effect(effect.effectId(), effect.min(), effect.max())).toList());
    }

    static ItemView toItem(Item item) {
        return new ItemView(item.id().value(), item.template().id(), item.quantity(), positionOf(item.slot()),
                toEffects(item.effects()));
    }

    /** Les exemplaires d'un lot en vente, numérotés comme lui. */
    static ItemView toItem(AuctionListing listing) {
        return new ItemView(listing.id(), listing.template().id(), listing.lot().quantity(), -1,
                toEffects(listing.effects()));
    }

    static AuctionResponse.LineView toLineView(AuctionLine line) {
        return new AuctionResponse.LineView(line.id(), toEffects(line.effects()), Arrays.stream(LotSize.values())
                .map(lot -> line.priceOf(lot)
                        .map(price -> new AuctionResponse.PriceView(OptionalLong.of(price), line.ownLots().contains(lot)))
                        .orElse(AuctionResponse.PriceView.NONE))
                .toList());
    }

    /** Les effets d'un objet possédé, sans ceux que le client ne doit pas voir. */
    static List<ItemView.Effect> toEffects(List<ItemEffect> effects) {
        return effects.stream().filter(effect -> !effect.isHidden()).map(InGameMapper::toEffect).toList();
    }

    static ExchangeResponse.ShopItems.ShopItem toShopItem(ShopOpening.Offer offer) {
        Stream<ItemEffect> effects = offer.isInOgrines()
                ? Stream.concat(offer.item().effects().stream(), Stream.of(ItemEffect.fixed(ItemEffect.ACCOUNT_BOUND, 0)))
                : offer.item().effects().stream();
        return new ExchangeResponse.ShopItems.ShopItem(offer.item().id(),
                effects.map(InGameMapper::toEffect).toList(), offer.token(), offer.price());
    }

    /** Position du client : celle de l'emplacement, -1 pour le sac. */
    static int positionOf(Optional<EquipmentSlot> slot) {
        return slot.map(EquipmentSlot::position).orElse(-1);
    }

    static CharacteristicsSheet toSheet(CharacterSheet sheet) {
        PlayerCharacter character = sheet.character();
        Characteristics characteristics = sheet.characteristics();
        return new CharacteristicsSheet(character.progress().experience(), sheet.experienceFloor(),
                sheet.experienceCeiling(), character.kamas().amount(), character.progress().characteristicPoints(),
                character.progress().spellPoints(), characteristics.life(), characteristics.maxLife(),
                character.energy().points(), Energy.MAX, characteristics.initiative(), characteristics.prospection(),
                toLines(characteristics.base()), scrolledLines(character.baseCharacteristics()),
                toLines(characteristics.equipment()), toLine(character.allegiance()));
    }

    private static CharacteristicsSheet.AllegianceLine toLine(Allegiance allegiance) {
        return new CharacteristicsSheet.AllegianceLine(allegiance.alignment().id(), allegiance.level(),
                allegiance.grade(), allegiance.honour(), allegiance.disgrace(), allegiance.wingsShown());
    }

    /** Chaque ligne de la fiche porte le nom de la caractéristique qu'elle affiche. */
    static Map<CharacteristicsSheet.Line, Integer> toLines(Stats stats) {
        Map<CharacteristicsSheet.Line, Integer> lines = new EnumMap<>(CharacteristicsSheet.Line.class);
        for (CharacteristicsSheet.Line line : CharacteristicsSheet.Line.values()) {
            lines.put(line, stats.get(Stat.valueOf(line.name())));
        }
        return lines;
    }

    private static Map<CharacteristicsSheet.Line, Integer> scrolledLines(BaseCharacteristics base) {
        Map<CharacteristicsSheet.Line, Integer> lines = new EnumMap<>(CharacteristicsSheet.Line.class);
        for (Characteristic characteristic : Characteristic.values()) {
            lines.put(CharacteristicsSheet.Line.valueOf(characteristic.stat().name()), base.scrolled(characteristic));
        }
        return lines;
    }

    private static int templateOf(OptionalInt templateId) {
        return templateId.orElse(-1);
    }

    /** JS : les compétences de chaque métier, avec ce que le niveau en donne. */
    static JobResponse.JobSkills toJobSkills(List<JobProgress> jobs) {
        return new JobResponse.JobSkills(jobs.stream()
                .map(progress -> new JobResponse.JobSkills.KnownJob(progress.job().jobId(), progress.skills().stream()
                        .map(skill -> toJobSkill(skill, progress))
                        .toList()))
                .toList());
    }

    private static JobResponse.JobSkills.Skill toJobSkill(JobSkill skill, JobProgress progress) {
        int level = progress.job().level();
        return skill.isHarvest()
                ? new JobResponse.JobSkills.Skill(skill.skillId(), skill.minQuantityAt(level),
                        skill.maxQuantityAt(level), skill.harvestMillisAt(level))
                : new JobResponse.JobSkills.Skill(skill.skillId(), progress.craftSlots(), 0,
                        progress.fullCraftChance());
    }

    /** JX : niveau et expérience de chaque métier. */
    static JobResponse.JobExperience toJobExperience(List<JobProgress> jobs) {
        return new JobResponse.JobExperience(jobs.stream()
                .map(progress -> new JobResponse.JobExperience.Progress(progress.job().jobId(),
                        progress.job().level(), progress.floor(), progress.job().experience(), progress.ceiling()))
                .toList());
    }

    /** JS, JX puis un JO par métier, désigné par sa place dans le livre. */
    static List<JobResponse> toJobBook(List<JobProgress> jobs) {
        List<JobResponse> messages = new ArrayList<>();
        messages.add(toJobSkills(jobs));
        messages.add(toJobExperience(jobs));
        for (int index = 0; index < jobs.size(); index++) {
            messages.add(new JobResponse.JobOptions(index, jobs.get(index).job().options().conditions(),
                    jobs.get(index).job().options().minSlots()));
        }
        return messages;
    }

    static List<CharacterResponse.SpellList.Spell> toSpells(Spellbook spellbook) {
        return spellbook.byPosition().stream()
                .map(slot -> new CharacterResponse.SpellList.Spell(slot.spellId(), slot.level(), slot.position()))
                .toList();
    }

    /** Caractéristique désignée par le client (AB) : 10 force, 11 vitalité… 15 intelligence. */
    static Optional<Characteristic> characteristic(int id) {
        return switch (id) {
            case 10 -> Optional.of(Characteristic.STRENGTH);
            case 11 -> Optional.of(Characteristic.VITALITY);
            case 12 -> Optional.of(Characteristic.WISDOM);
            case 13 -> Optional.of(Characteristic.CHANCE);
            case 14 -> Optional.of(Characteristic.AGILITY);
            case 15 -> Optional.of(Characteristic.INTELLIGENCE);
            default -> Optional.empty();
        };
    }

    static List<PathCodec.Segment> toSegments(MovementPath path) {
        return path.steps().stream()
                .map(step -> new PathCodec.Segment(step.direction().id(), step.cellId()))
                .toList();
    }

    /** Vide si une direction est inconnue. */
    static Optional<List<PathStep>> toSteps(List<PathCodec.Segment> segments) {
        List<PathStep> steps = new ArrayList<>(segments.size());
        for (PathCodec.Segment segment : segments) {
            Optional<Orientation> direction = Orientation.fromId(segment.direction());
            if (direction.isEmpty()) {
                return Optional.empty();
            }
            steps.add(new PathStep(direction.get(), segment.cellId()));
        }
        return Optional.of(steps);
    }

    /** Symbole affiché par le client pour ce canal ; le canal général n'en a pas en sortie. */
    static String outgoingSymbol(ChatChannel channel) {
        return switch (channel) {
            case MAP -> "";
            case PRIVATE -> "F";
            default -> String.valueOf(subscriptionSymbol(channel));
        };
    }

    /** Canal désigné par le client (BM) : un symbole, sinon le nom du destinataire d'un message privé. */
    static ChatChannel incomingChannel(String symbol) {
        return switch (symbol) {
            case "*" -> ChatChannel.MAP;
            case ":" -> ChatChannel.TRADE;
            case "?" -> ChatChannel.RECRUITMENT;
            case "!" -> ChatChannel.ALIGNMENT;
            case "$" -> ChatChannel.PARTY;
            case "%" -> ChatChannel.GUILD;
            case "#" -> ChatChannel.TEAM;
            case "@" -> ChatChannel.ADMIN;
            case "&" -> ChatChannel.VIP;
            default -> ChatChannel.PRIVATE;
        };
    }

    /** Lettre du canal dans cC+ / cC- (activer ou couper un canal). */
    static char subscriptionSymbol(ChatChannel channel) {
        return switch (channel) {
            case MAP -> '*';
            case TRADE -> ':';
            case RECRUITMENT -> '?';
            case ALIGNMENT -> '!';
            case PARTY -> '$';
            case GUILD -> '%';
            case TEAM -> '#';
            case ADMIN -> '@';
            case VIP -> '&';
            case PRIVATE -> 'p';
        };
    }

    static int rgb(Color color) {
        return color.rgb().orElse(DEFAULT_COLOR);
    }

    /** Type de ligne attendu par la console du client : 0 information, 1 erreur, 2 réussite. */
    static int consoleType(ConsoleReply.Level level) {
        return switch (level) {
            case INFO -> 0;
            case ERROR -> 1;
            case SUCCESS -> 2;
        };
    }

    static MapResponse.GroundItemsShown toGroundItems(List<GroundItem> items) {
        return new MapResponse.GroundItemsShown(items.stream()
                .map(item -> new MapResponse.GroundItemsShown.GroundItemView(item.cellId(), item.template().id()))
                .toList());
    }
}
