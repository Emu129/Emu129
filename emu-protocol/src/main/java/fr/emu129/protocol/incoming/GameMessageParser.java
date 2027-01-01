package fr.emu129.protocol.incoming;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.OptionalLong;
import java.util.Set;
import java.util.function.BiFunction;
import java.util.function.Function;
import java.util.function.IntFunction;

import fr.emu129.protocol.codec.PathCodec;

/** Lit les messages du serveur de jeu. */
public final class GameMessageParser {

    private static final List<String> ACKNOWLEDGED_PREFIXES = List.of("Ai", "Ag", "Ak");
    private static final int CREATION_FIELDS = 6;
    private static final int ACTION_TYPE_LENGTH = 3;
    private static final String MOVEMENT_ACTION = "001";
    private static final String INTERACTION_ACTION = "500";
    private static final String INDOOR_ACTION = "507";
    private static final String SPELL_ACTION = "300";
    private static final String CLOSE_COMBAT_ACTION = "303";
    private static final String ACCEPT_MARRIAGE_ACTION = "618";
    private static final String REFUSE_MARRIAGE_ACTION = "619";
    private static final String CHALLENGE_ACTION = "900";
    private static final String ACCEPT_CHALLENGE_ACTION = "901";
    private static final String REFUSE_CHALLENGE_ACTION = "902";
    private static final String AGGRESSION_ACTION = "906";
    private static final String USE_PRISM_ACTION = "512";
    private static final String ATTACK_PRISM_ACTION = "912";
    private static final String ATTACK_TAX_COLLECTOR_ACTION = "909";
    private static final String JOIN_FIGHT_ACTION = "903";
    private static final String WATCH_FIGHT_ACTION = "976";
    private static final String DOCUMENT_QUEST_ACTION = "034";

    public ClientMessage parse(String raw) {
        if (raw.equals("ping") || raw.equals("qping")) {
            return new GameRequest.Ping(raw.startsWith("q"));
        }
        if (raw.length() < 2) {
            return new ClientMessage.Unknown(raw);
        }
        String prefix = raw.substring(0, 2);
        String body = raw.substring(2);
        if (ACKNOWLEDGED_PREFIXES.contains(prefix)) {
            return new GameRequest.Acknowledged(prefix);
        }
        if (MountMessageParser.handles(prefix)) {
            return MountMessageParser.parse(raw, prefix, body);
        }
        return switch (prefix) {
            case "AT" -> body.isBlank()
                    ? new ClientMessage.Malformed(raw, "empty ticket")
                    : new GameRequest.Ticket(body.trim());
            case "AV" -> new GameRequest.Region();
            case "Af" -> new GameRequest.QueueStatus();
            case "AL" -> new GameRequest.CharacterList();
            case "AP" -> new GameRequest.RandomName();
            case "AA" -> parseCreation(raw, body);
            case "AD" -> parseDeletion(raw, body);
            case "GC" -> Numbers.parseInt(body)
                    .<ClientMessage>map(GameRequest.GameContextCreation::new)
                    .orElseGet(() -> new ClientMessage.Malformed(raw, "context type is not a number"));
            case "GI" -> new GameRequest.MapInformation();
            case "BM" -> parseChatMessage(raw, body);
            case "cC" -> parseChannelSubscription(raw, body);
            case "Yd" -> parseDiceRoll(raw, body);
            case "BA" -> new GameRequest.AdminCommand(body);
            case "BD" -> new GameRequest.ServerTimeRequest();
            case "BW" -> new GameRequest.WhoIsRequest(body);
            case "BY" -> switch (body) {
                case "A" -> new GameRequest.AwayToggle();
                case "I" -> new GameRequest.InvisibleToggle();
                default -> new ClientMessage.Malformed(raw, "unknown availability");
            };
            case "Ba" -> parseWorldMapTeleport(raw, body);
            case "GA" -> parseGameAction(raw, body);
            case "DC" -> Numbers.parseInt(body)
                    .<ClientMessage>map(GameRequest.DialogStart::new)
                    .orElseGet(() -> new ClientMessage.Malformed(raw, "NPC id is not a number"));
            case "DR" -> parseDialogAnswer(raw, body);
            case "dV" -> new GameRequest.DocumentClose();
            case "DV" -> new GameRequest.DialogLeave();
            case "jR" -> Numbers.parseInt(body)
                    .<ClientMessage>map(id -> new GameRequest.AchievementRewardClaim(
                            id < 0 ? OptionalInt.empty() : OptionalInt.of(id)))
                    .orElseGet(() -> new ClientMessage.Malformed(raw, "achievement id is not a number"));
            case "QL" -> new GameRequest.QuestList();
            case "QS" -> Numbers.parseInt(body.split("\\|", 2)[0])
                    .<ClientMessage>map(GameRequest.QuestSteps::new)
                    .orElseGet(() -> new ClientMessage.Malformed(raw, "quest id is not a number"));
            case "WU" -> Numbers.parseInt(body)
                    .<ClientMessage>map(GameRequest.ZaapTravel::new)
                    .orElseGet(() -> new ClientMessage.Malformed(raw, "map id is not a number"));
            case "VB" -> new GameRequest.BankAnywhere();
            case "VZ" -> new GameRequest.ZaapAnywhere();
            case "WS" -> new GameRequest.ZaapSave();
            case "WV" -> new GameRequest.ZaapClose();
            case "Wu" -> Numbers.parseInt(body)
                    .<ClientMessage>map(GameRequest.ZaapiTravel::new)
                    .orElseGet(() -> new ClientMessage.Malformed(raw, "map id is not a number"));
            case "Wp" -> Numbers.parseInt(body)
                    .<ClientMessage>map(GameRequest.ConquestRequest.PrismTravel::new)
                    .orElseGet(() -> new ClientMessage.Malformed(raw, "map id is not a number"));
            case "Ww" -> new GameRequest.ConquestRequest.PrismListClose();
            case "Wv" -> new GameRequest.ZaapiClose();
            case "Gh" -> switch (body) {
                case "r" -> GameRequest.HuntRequest.SEARCH;
                case "u" -> GameRequest.HuntRequest.CANCEL;
                case "A" -> GameRequest.HuntRequest.ACCEPT;
                default -> new ClientMessage.Malformed(raw, "unknown hunt request");
            };
            case "GK" -> parseActionEnd(raw, body);
            case "Gp" -> Numbers.parseInt(body)
                    .<ClientMessage>map(GameRequest.FightPlaceChange::new)
                    .orElseGet(() -> new ClientMessage.Malformed(raw, "cell is not a number"));
            case "GR" -> body.equals("1") || body.equals("0")
                    ? new GameRequest.FightReady(body.equals("1"))
                    : new ClientMessage.Malformed(raw, "ready must be 0 or 1");
            case "Gt" -> new GameRequest.TurnPass();
            case "GT" -> new GameRequest.TurnAcknowledged();
            case "fL" -> new GameRequest.FightList();
            case "fD" -> Numbers.parseInt(body)
                    .<ClientMessage>map(GameRequest.FightDetails::new)
                    .orElseGet(() -> new ClientMessage.Malformed(raw, "fight id is not a number"));
            case "fS" -> new GameRequest.SpectatorsToggle();
            case "fN" -> new GameRequest.TeamOptionToggle(GameRequest.TeamOptionKind.CLOSED);
            case "fP" -> new GameRequest.TeamOptionToggle(GameRequest.TeamOptionKind.PARTY_ONLY);
            case "fH" -> new GameRequest.TeamOptionToggle(GameRequest.TeamOptionKind.HELP_WANTED);
            case "Gf" -> Numbers.parseInt(body)
                    .<ClientMessage>map(GameRequest.CellPointing::new)
                    .orElseGet(() -> new ClientMessage.Malformed(raw, "cell is not a number"));
            case "Gd" -> (body.startsWith("i") ? Numbers.parseInt(body.substring(1)) : Optional.<Integer>empty())
                    .<ClientMessage>map(GameRequest.ChallengeTargetQuery::new)
                    .orElseGet(() -> new ClientMessage.Malformed(raw, "expected Gdi and a challenge number"));
            case "GQ" -> body.isEmpty() ? new GameRequest.FightLeave()
                    : Numbers.parseLong(body).<ClientMessage>map(GameRequest.FightExpulsion::new)
                            .orElseGet(() -> new ClientMessage.Malformed(raw, "fighter id is not a number"));
            case "GF" -> new GameRequest.SoulRelease();
            case "GP" -> switch (body) {
                case "*" -> new GameRequest.WingsLossQuery();
                case "+", "-" -> new GameRequest.WingsToggle(body.equals("+"));
                default -> new ClientMessage.Malformed(raw, "expected *, + or -");
            };
            case "FL" -> new GameRequest.ContactList(GameRequest.ContactListKind.FRIENDS);
            case "iL" -> new GameRequest.ContactList(GameRequest.ContactListKind.ENEMIES);
            case "FA" -> contactName(raw, body, name -> new GameRequest.ContactAddition(
                    GameRequest.ContactListKind.FRIENDS, name));
            case "iA" -> contactName(raw, body, name -> new GameRequest.ContactAddition(
                    GameRequest.ContactListKind.ENEMIES, name));
            case "FD" -> contactName(raw, body, name -> new GameRequest.ContactRemoval(
                    GameRequest.ContactListKind.FRIENDS, name));
            case "iD" -> contactName(raw, body, name -> new GameRequest.ContactRemoval(
                    GameRequest.ContactListKind.ENEMIES, name));
            case "FJ" -> parseSpouse(raw, body);
            case "FO" -> body.equals("+") || body.equals("-")
                    ? new GameRequest.FriendConnectionNotice(body.equals("+"))
                    : new ClientMessage.Malformed(raw, "expected + or -");
            case "nT" -> new GameRequest.TitleList();
            case "nt" -> parseTitleChoice(raw, body);
            case "xG" -> new GameRequest.EquipmentSetList();
            case "xE" -> parseEquipmentSetEdition(raw, body);
            case "xS" -> parseEquipmentSet(raw, body, GameRequest.EquipmentSetSave::new);
            case "xD" -> parseEquipmentSet(raw, body, GameRequest.EquipmentSetDeletion::new);
            case "xL" -> parseEquipmentSet(raw, body, GameRequest.EquipmentSetEquip::new);
            case "eU" -> Numbers.parseInt(body)
                    .<ClientMessage>map(GameRequest.EmoteUse::new)
                    .orElseGet(() -> new ClientMessage.Malformed(raw, "emote id is not a number"));
            case "BS" -> Numbers.parseInt(body)
                    .<ClientMessage>map(GameRequest.SmileyUse::new)
                    .orElseGet(() -> new ClientMessage.Malformed(raw, "smiley id is not a number"));
            case "eD" -> Numbers.parseInt(body)
                    .<ClientMessage>map(GameRequest.DirectionChange::new)
                    .orElseGet(() -> new ClientMessage.Malformed(raw, "direction is not a number"));
            case "AS" -> Numbers.parseLong(body)
                    .<ClientMessage>map(GameRequest.CharacterSelection::new)
                    .orElseGet(() -> new ClientMessage.Malformed(raw, "character id is not a number"));
            case "AB" -> parseCharacteristicBoost(raw, body);
            case "Au" -> body.equals("0") || body.equals("1")
                    ? new GameRequest.ExperienceLock(body.equals("1"))
                    : new ClientMessage.Malformed(raw, "expected 0 or 1");
            case "SB" -> Numbers.parseInt(body)
                    .<ClientMessage>map(GameRequest.SpellBoost::new)
                    .orElseGet(() -> new ClientMessage.Malformed(raw, "spell id is not a number"));
            case "TV" -> Numbers.parseInt(body.split("\\|", 2)[0])
                    .<ClientMessage>map(GameRequest.ScenarioEnd::new)
                    .orElseGet(() -> new ClientMessage.Malformed(raw, "outcome is not a number"));
            case "SF" -> parseSpellForgetting(raw, body);
            case "SM" -> parseSpellMove(raw, body);
            case "SR" -> Numbers.parseInt(body)
                    .<ClientMessage>map(GameRequest.SpellRemoval::new)
                    .orElseGet(() -> new ClientMessage.Malformed(raw, "bar position is not a number"));
            case "OM" -> parseItemMove(raw, body);
            case "Or" -> parseItemShortcut(raw, body);
            case "OD" -> parseItemQuantity(raw, body, GameRequest.ItemDrop::new);
            case "Od" -> parseItemQuantity(raw, body, GameRequest.ItemDestruction::new);
            case "Ol" -> parseItemFavorite(raw, body);
            case "ET" -> parseTransferAll(raw, body);
            case "OU" -> parseItemUse(raw, body);
            case "Ox" -> parseLivingItem(raw, body, 2, fields -> new GameRequest.LivingItemDissociation(fields[0]));
            case "Of" -> parseLivingItem(raw, body, 3,
                    fields -> new GameRequest.LivingItemFeeding(fields[0], fields[2]));
            case "Os" -> parseLivingItem(raw, body, 3,
                    fields -> new GameRequest.LivingItemSkinChange(fields[0],
                            (int) Math.clamp(fields[2], Integer.MIN_VALUE, Integer.MAX_VALUE)));
            case "ER" -> parseExchangeRequest(raw, body);
            case "EA" -> new GameRequest.ExchangeAccept();
            case "EK" -> new GameRequest.ExchangeReady();
            case "EV" -> new GameRequest.ExchangeLeave();
            case "EL" -> new GameRequest.CraftReplay();
            case "Em" -> body.equals("1") || body.equals("0") ? new GameRequest.CraftSignature(body.equals("1"))
                    : new ClientMessage.Malformed(raw, "expected 0 or 1");
            case "Ec" -> Numbers.parseInt(body)
                    .<ClientMessage>map(GameRequest.CraftQuantity::new)
                    .orElseGet(() -> new ClientMessage.Malformed(raw, "quantity is not a number"));
            case "EB" -> parseShopBuy(raw, body);
            case "ES" -> parseShopSell(raw, body);
            case "EO" -> new GameRequest.OgrineBalance();
            case "Eq" -> new GameRequest.MerchantQuote();
            case "EQ" -> new GameRequest.MerchantStart();
            case "EH" -> AuctionMessageParser.parse(raw, body);
            case "EM" -> parseExchangeMove(raw, body);
            case "EP" -> parseCraftPayment(raw, body);
            case "EF" -> parseForge(raw, body);
            case "EJ" -> body.startsWith("F") ? Numbers.parseInt(body.substring(1))
                    .<ClientMessage>map(GameRequest.CraftersOfJob::new)
                    .orElseGet(() -> new ClientMessage.Malformed(raw, "job is not a number"))
                    : new ClientMessage.Malformed(raw, "expected F");
            case "JO" -> parseJobOptions(raw, body);
            case "EW" -> body.equals("+") || body.equals("-") ? new GameRequest.CraftPublicMode(body.equals("+"))
                    : new ClientMessage.Malformed(raw, "expected + or -");
            case "FN" -> parseContactNote(raw, body, GameRequest.ContactListKind.FRIENDS);
            case "iN" -> parseContactNote(raw, body, GameRequest.ContactListKind.ENEMIES);
            case "PL" -> Numbers.parseLong(body.trim()).filter(id -> id > 0)
                    .<ClientMessage>map(GameRequest.PartyPromotion::new)
                    .orElseGet(() -> new ClientMessage.Malformed(raw, "member id must be a positive number"));
            case "PF", "PG" -> parsePartyFollow(raw, body, "PG".equals(raw.substring(0, 2)));
            case "PW" -> new GameRequest.PartyLocation();
            case "PI" -> contactName(raw, body, GameRequest.PartyInvite::new);
            case "PA" -> new GameRequest.PartyAccept();
            case "PR" -> new GameRequest.PartyRefuse();
            case "PV" -> body.isBlank() ? new GameRequest.PartyLeave(OptionalLong.empty())
                    : Numbers.parseLong(body.trim())
                            .filter(id -> id > 0)
                            .<ClientMessage>map(id -> new GameRequest.PartyLeave(OptionalLong.of(id)))
                            .orElseGet(() -> new ClientMessage.Malformed(raw, "member id is not a positive number"));
            default -> switch (raw.charAt(0)) {
                case 'C' -> ConquestMessageParser.parse(raw);
                case 'g' -> GuildMessageParser.parse(raw, body);
                case 'h' -> HouseMessageParser.parseHouse(raw, body);
                case 'K' -> HouseMessageParser.parseCode(raw, body);
                default -> new ClientMessage.Unknown(raw);
            };
        };
    }

    private static ClientMessage parseEquipmentSet(String raw, String body, IntFunction<GameRequest> request) {
        return Numbers.parseInt(body)
                .<ClientMessage>map(request::apply)
                .orElseGet(() -> new ClientMessage.Malformed(raw, "equipment set is not a number"));
    }

    /** xE ensemble|icône|nom. */
    private static ClientMessage parseEquipmentSetEdition(String raw, String body) {
        String[] fields = body.split("\\|", -1);
        Optional<Integer> number = fields.length == 3 ? Numbers.parseInt(fields[0]) : Optional.empty();
        Optional<Integer> icon = fields.length == 3 ? Numbers.parseInt(fields[1]) : Optional.empty();
        return number.isPresent() && icon.isPresent()
                ? new GameRequest.EquipmentSetEdition(number.get(), icon.get(), fields[2])
                : new ClientMessage.Malformed(raw, "expected set|icon|name");
    }

    /** OM id|position ou OM id|position|quantité. */
    private static ClientMessage parseItemMove(String raw, String body) {
        String[] fields = body.split("\\|");
        if (fields.length < 2 || fields.length > 3) {
            return new ClientMessage.Malformed(raw, "expected id|position[|quantity]");
        }
        Optional<Long> id = Numbers.parseLong(fields[0]);
        Optional<Integer> position = Numbers.parseInt(fields[1]);
        Optional<Integer> quantity = fields.length == 3 ? Numbers.parseInt(fields[2]) : Optional.of(1);
        return id.isPresent() && position.isPresent() && quantity.isPresent()
                ? new GameRequest.ItemMove(id.get(), position.get(), quantity.get())
                : new ClientMessage.Malformed(raw, "id, position and quantity must be numbers");
    }

    /** Caractéristique seule (client d'origine), ou caractéristique|nombre de crans (Dofus Retro). */
    private static ClientMessage parseCharacteristicBoost(String raw, String body) {
        String[] fields = body.split("\\|", -1);
        Optional<Integer> characteristic = Numbers.parseInt(fields[0]);
        if (characteristic.isEmpty()) {
            return new ClientMessage.Malformed(raw, "characteristic is not a number");
        }
        if (fields.length == 1) {
            return new GameRequest.CharacteristicBoost(characteristic.get(), OptionalInt.empty());
        }
        OptionalInt times = fields.length == 2 ? Numbers.parseIntStrict(fields[1]) : OptionalInt.empty();
        return times.isPresent() && times.getAsInt() > 0
                ? new GameRequest.CharacteristicBoost(characteristic.get(), times)
                : new ClientMessage.Malformed(raw, "expected characteristic|times");
    }

    /** SF sort, ou SF-1. */
    private static ClientMessage parseSpellForgetting(String raw, String body) {
        if (body.equals("-1")) {
            return new GameRequest.SpellForgetting(OptionalInt.empty());
        }
        return Numbers.parseInt(body)
                .<ClientMessage>map(spellId -> new GameRequest.SpellForgetting(OptionalInt.of(spellId)))
                .orElseGet(() -> new ClientMessage.Malformed(raw, "spell id is not a number"));
    }

    /** SM sort|case. */
    private static ClientMessage parseSpellMove(String raw, String body) {
        String[] fields = body.split("\\|");
        Optional<Integer> spellId = fields.length == 2 ? Numbers.parseInt(fields[0]) : Optional.empty();
        Optional<Integer> position = fields.length == 2 ? Numbers.parseInt(fields[1]) : Optional.empty();
        return spellId.isPresent() && position.isPresent()
                ? new GameRequest.SpellMove(spellId.get(), position.get())
                : new ClientMessage.Malformed(raw, "expected spell|position");
    }

    /** OrA case;objet, OrM case;nouvelle case ou OrR case. */
    private static ClientMessage parseItemShortcut(String raw, String body) {
        String[] fields = body.isEmpty() ? new String[0] : body.substring(1).split(";", -1);
        Optional<Integer> position = fields.length > 0 ? Numbers.parseInt(fields[0]) : Optional.empty();
        if (position.isPresent() && fields.length == 1 && body.charAt(0) == 'R') {
            return new GameRequest.ItemShortcutRemoval(position.get());
        }
        if (position.isPresent() && fields.length == 2 && body.charAt(0) == 'A') {
            return Numbers.parseLong(fields[1])
                    .<ClientMessage>map(itemId -> new GameRequest.ItemShortcutAddition(position.get(), itemId))
                    .orElseGet(() -> new ClientMessage.Malformed(raw, "item id is not a number"));
        }
        if (position.isPresent() && fields.length == 2 && body.charAt(0) == 'M') {
            return Numbers.parseInt(fields[1])
                    .<ClientMessage>map(to -> new GameRequest.ItemShortcutMove(position.get(), to))
                    .orElseGet(() -> new ClientMessage.Malformed(raw, "new position is not a number"));
        }
        return new ClientMessage.Malformed(raw, "expected Aposition;item, Mposition;position or Rposition");
    }

    /** Od id|quantité (détruire) ou OD id|quantité (poser au sol). */
    private static ClientMessage parseItemQuantity(String raw, String body,
                                                   BiFunction<Long, Integer, GameRequest> request) {
        String[] fields = body.split("\\|");
        if (fields.length != 2) {
            return new ClientMessage.Malformed(raw, "expected id|quantity");
        }
        Optional<Long> id = Numbers.parseLong(fields[0]);
        Optional<Integer> quantity = Numbers.parseInt(fields[1]);
        return id.isPresent() && quantity.isPresent()
                ? request.apply(id.get(), quantity.get())
                : new ClientMessage.Malformed(raw, "id and quantity must be numbers");
    }

    /**
     * Ox id|position, Of id|position|nourriture, Os id|position|apparence : objet vivant porté (position) ou dans le
     * sac (-1). Tous les champs sont des nombres.
     */
    private static ClientMessage parseLivingItem(String raw, String body, int expectedFields,
                                                 Function<long[], GameRequest> request) {
        String[] fields = body.split("\\|");
        if (fields.length != expectedFields) {
            return new ClientMessage.Malformed(raw, "expected " + expectedFields + " fields");
        }
        long[] values = new long[fields.length];
        for (int i = 0; i < fields.length; i++) {
            Optional<Long> value = Numbers.parseLong(fields[i]);
            if (value.isEmpty()) {
                return new ClientMessage.Malformed(raw, "fields must be numbers");
            }
            values[i] = value.get();
        }
        return request.apply(values);
    }

    /** Ol id,1 : marquer un objet comme favori ; Ol id,0 : retirer la marque. */
    private static ClientMessage parseItemFavorite(String raw, String body) {
        String[] fields = body.split(",");
        Optional<Long> id = Numbers.parseLong(fields[0]);
        return fields.length == 2 && id.isPresent() && (fields[1].equals("0") || fields[1].equals("1"))
                ? new GameRequest.ItemFavorite(id.get(), fields[1].equals("1"))
                : new ClientMessage.Malformed(raw, "expected id,0 or id,1");
    }

    /** ET 1|objets : les déposer dans le coffre ; ET 2|objets : seulement ce qui s'y trouve déjà. Séparés par « , ». */
    private static ClientMessage parseTransferAll(String raw, String body) {
        if (!body.startsWith("1|") && !body.startsWith("2|")) {
            return new ClientMessage.Malformed(raw, "expected 1|items or 2|items");
        }
        Set<Long> itemIds = new HashSet<>();
        for (String field : body.substring(2).split(",")) {
            Optional<Long> itemId = Numbers.parseLong(field);
            if (itemId.isEmpty()) {
                return new ClientMessage.Malformed(raw, "item id is not a number");
            }
            itemIds.add(itemId.get());
        }
        return new GameRequest.TransferAll(body.startsWith("2"), itemIds);
    }

    /** OU id[|cible[|cellule[|quantité]]] : la cible est vide quand on vise une cellule. */
    private static ClientMessage parseItemUse(String raw, String body) {
        String[] fields = body.split("\\|", -1);
        Optional<Long> id = Numbers.parseLong(fields[0]);
        if (id.isEmpty()) {
            return new ClientMessage.Malformed(raw, "item id is not a number");
        }
        OptionalInt cell = fields.length > 2
                ? Numbers.parseInt(fields[2]).map(OptionalInt::of).orElseGet(OptionalInt::empty)
                : OptionalInt.empty();
        OptionalLong target = fields.length > 1
                ? Numbers.parseLong(fields[1]).map(OptionalLong::of).orElseGet(OptionalLong::empty)
                : OptionalLong.empty();
        int quantity = fields.length > 3 ? Numbers.parseInt(fields[3]).orElse(1) : 1;
        return new GameRequest.ItemUse(id.get(), target, cell, quantity);
    }

    /** ER type|cible, parfois suivi d'une cellule, ou de la compétence d'un atelier. */
    private static ClientMessage parseExchangeRequest(String raw, String body) {
        String[] fields = body.split("\\|");
        if (fields.length == 0) {
            return new ClientMessage.Malformed(raw, "expected type|target");
        }
        if (fields[0].equals(String.valueOf(GameRequest.ExchangeRequest.OWN_SHOP))) {
            return new GameRequest.ExchangeRequest(GameRequest.ExchangeRequest.OWN_SHOP, 0);
        }
        if (fields[0].equals(String.valueOf(GameRequest.ExchangeRequest.MOUNT_BAG))) {
            return new GameRequest.ExchangeRequest(GameRequest.ExchangeRequest.MOUNT_BAG, 0);
        }
        if (fields.length < 2) {
            return new ClientMessage.Malformed(raw, "expected type|target");
        }
        Optional<Integer> type = Numbers.parseInt(fields[0]);
        Optional<Long> target = Numbers.parseLong(fields[1]);
        boolean jointCraft = type.filter(value -> value == GameRequest.ExchangeRequest.CRAFT_FOR_CLIENT
                || value == GameRequest.ExchangeRequest.ASK_CRAFTER).isPresent();
        int skill = jointCraft && fields.length > 2 ? Numbers.parseInt(fields[2]).orElse(0) : 0;
        return type.isPresent() && target.isPresent()
                ? new GameRequest.ExchangeRequest(type.get(), target.get(), skill)
                : new ClientMessage.Malformed(raw, "type and target must be numbers");
    }

    /** EB modèle|quantité. */
    private static ClientMessage parseShopBuy(String raw, String body) {
        String[] fields = body.split("\\|");
        if (fields.length != 2) {
            return new ClientMessage.Malformed(raw, "expected template|quantity");
        }
        Optional<Integer> template = Numbers.parseInt(fields[0]);
        Optional<Integer> quantity = Numbers.parseInt(fields[1]);
        return template.isPresent() && quantity.isPresent()
                ? new GameRequest.ShopBuy(template.get(), quantity.get())
                : new ClientMessage.Malformed(raw, "template and quantity must be numbers");
    }

    /** ES objet|quantité. */
    private static ClientMessage parseShopSell(String raw, String body) {
        String[] fields = body.split("\\|");
        if (fields.length != 2) {
            return new ClientMessage.Malformed(raw, "expected item|quantity");
        }
        Optional<Long> item = Numbers.parseLong(fields[0]);
        Optional<Integer> quantity = Numbers.parseInt(fields[1]);
        return item.isPresent() && quantity.isPresent()
                ? new GameRequest.ShopSell(item.get(), quantity.get())
                : new ClientMessage.Malformed(raw, "item and quantity must be numbers");
    }

    private static ClientMessage parseJobOptions(String raw, String body) {
        String[] fields = body.split("\\|", -1);
        Optional<Integer> index = Numbers.parseInt(fields[0]);
        Optional<Integer> conditions = fields.length == 3 ? Numbers.parseInt(fields[1]) : Optional.empty();
        Optional<Integer> minSlots = fields.length == 3 ? Numbers.parseInt(fields[2]) : Optional.empty();
        if (index.isEmpty() || conditions.isEmpty() || minSlots.isEmpty()) {
            return new ClientMessage.Malformed(raw, "expected index|conditions|slots");
        }
        return new GameRequest.JobOptionsChange(index.get(), conditions.get(), minSlots.get());
    }

    /** EMO+objet|quantité, EMO-objet|quantité, EMG montant, EMR nombre ou EMr. */
    private static ClientMessage parseCraftPayment(String raw, String body) {
        if (!body.startsWith("1") && !body.startsWith("2")) {
            return new ClientMessage.Malformed(raw, "unknown payment");
        }
        boolean onSuccess = body.startsWith("2");
        return switch (parseExchangeMove(raw, body.substring(1))) {
            case GameRequest.ExchangeItemMove move ->
                    new GameRequest.CraftPaymentItem(onSuccess, move.added(), move.itemId(), move.quantity());
            case GameRequest.ExchangeKamas kamas -> new GameRequest.CraftPaymentKamas(onSuccess, kamas.amount());
            default -> new ClientMessage.Malformed(raw, "expected an item or kamas");
        };
    }

    /** EFa, EFr, EFm, EFb et EFl : la forgemagie pour un client. */
    private static ClientMessage parseForge(String raw, String body) {
        switch (body) {
            case "b0", "b1" -> {
                return new GameRequest.ForgeBagLock(body.equals("b1"));
            }
            case "l0", "l1" -> {
                return new GameRequest.ForgeAll(body.equals("l1"));
            }
            default -> {
                // Un déplacement d'objet.
            }
        }
        boolean onBench = body.startsWith("m0;") || body.startsWith("m1;");
        if (!onBench && !body.startsWith("a") && !body.startsWith("r")) {
            return new ClientMessage.Unknown(raw);
        }
        String[] fields = body.substring(onBench ? 3 : 1).split(";");
        Optional<Long> item = Numbers.parseLong(fields[0]);
        Optional<Integer> quantity = fields.length == 2 ? Numbers.parseInt(fields[1]) : Optional.empty();
        if (item.isEmpty() || quantity.isEmpty()) {
            return new ClientMessage.Malformed(raw, "expected item;quantity");
        }
        return onBench ? new GameRequest.ForgeBenchMove(item.get(), quantity.get(), body.startsWith("m1"))
                : new GameRequest.ForgeBagChange(item.get(), quantity.get(), body.startsWith("a"));
    }

    private static ClientMessage parseExchangeMove(String raw, String body) {
        if (body.startsWith("R")) {
            return Numbers.parseInt(body.substring(1))
                    .<ClientMessage>map(GameRequest.CraftRepeat::new)
                    .orElseGet(() -> new ClientMessage.Malformed(raw, "repetitions are not a number"));
        }
        if (body.equals("r")) {
            return new GameRequest.CraftRepeatStop();
        }
        if (body.startsWith("G")) {
            return Numbers.parseLong(body.substring(1))
                    .<ClientMessage>map(GameRequest.ExchangeKamas::new)
                    .orElseGet(() -> new ClientMessage.Malformed(raw, "kamas are not a number"));
        }
        if (body.length() < 2 || body.charAt(0) != 'O' || body.charAt(1) != '+' && body.charAt(1) != '-') {
            return new ClientMessage.Unknown(raw);
        }
        String[] moves = body.substring(1).split("(?=[+-])");
        if (moves.length > 1) {
            return parseExchangeMoves(raw, moves);
        }
        String[] fields = body.substring(2).split("\\|");
        if (fields.length < 2) {
            return new ClientMessage.Malformed(raw, "expected item|quantity");
        }
        Optional<Long> item = Numbers.parseLong(fields[0]).filter(id -> id > 0);
        Optional<Integer> quantity = Numbers.parseInt(fields[1]);
        if (body.charAt(1) == '+' && fields.length > 2) {
            Optional<Long> price = Numbers.parseLong(fields[2]);
            return item.isPresent() && quantity.isPresent() && price.isPresent()
                    ? new GameRequest.PricedItemOffer(item.get(), quantity.get(), price.get())
                    : new ClientMessage.Malformed(raw, "item, quantity and price must be numbers");
        }
        return item.isPresent() && quantity.isPresent()
                ? new GameRequest.ExchangeItemMove(body.charAt(1) == '+', item.get(), quantity.get())
                : new ClientMessage.Malformed(raw, "item and quantity must be numbers");
    }

    private static ClientMessage parseExchangeMoves(String raw, String[] moves) {
        List<GameRequest.ExchangeItemMove> parsed = new ArrayList<>(moves.length);
        for (String move : moves) {
            if (!(parseExchangeMove(raw, 'O' + move) instanceof GameRequest.ExchangeItemMove item)) {
                return new ClientMessage.Malformed(raw, "every item needs a quantity and no price");
            }
            parsed.add(item);
        }
        return new GameRequest.ExchangeItemMoves(parsed);
    }

    /** pseudo|note ; la note peut être vide. */
    private static ClientMessage parseContactNote(String raw, String body, GameRequest.ContactListKind kind) {
        int separator = body.indexOf('|');
        return separator > 0
                ? new GameRequest.ContactNoteChange(kind, body.substring(0, separator), body.substring(separator + 1))
                : new ClientMessage.Malformed(raw, "expected account|note");
    }

    /** + ou - suivi de l'identifiant du membre. */
    private static ClientMessage parsePartyFollow(String raw, String body, boolean everyone) {
        Optional<Long> member = body.isEmpty() ? Optional.empty() : Numbers.parseLong(body.substring(1)).filter(id -> id > 0);
        return member.isPresent() && (body.charAt(0) == '+' || body.charAt(0) == '-')
                ? new GameRequest.PartyFollow(member.get(), body.charAt(0) == '+', everyone)
                : new ClientMessage.Malformed(raw, "expected + or - and a member id");
    }

    private static ClientMessage contactName(String raw, String body, Function<String, GameRequest> request) {
        String name = body.trim();
        return name.isEmpty() || name.equals("*") || name.equals("%")
                ? new ClientMessage.Malformed(raw, "missing name")
                : request.apply(name);
    }

    /** AA nom|classe|genre|couleur1|couleur2|couleur3 */
    private static ClientMessage parseCreation(String raw, String body) {
        String[] fields = body.split("\\|", -1);
        if (fields.length < CREATION_FIELDS) {
            return new ClientMessage.Malformed(raw, "expected " + CREATION_FIELDS + " fields");
        }
        int[] numbers = new int[CREATION_FIELDS - 1];
        for (int i = 1; i < CREATION_FIELDS; i++) {
            OptionalInt number = Numbers.parseIntStrict(fields[i]);
            if (number.isEmpty()) {
                return new ClientMessage.Malformed(raw, "field " + i + " is not a number");
            }
            numbers[i - 1] = number.getAsInt();
        }
        return new GameRequest.CharacterCreation(fields[0], numbers[0], numbers[1], numbers[2], numbers[3], numbers[4]);
    }

    /** AD id|réponse */
    private static ClientMessage parseDeletion(String raw, String body) {
        String[] fields = body.split("\\|", 2);
        Optional<Long> id = Numbers.parseLong(fields[0]);
        if (id.isEmpty()) {
            return new ClientMessage.Malformed(raw, "character id is not a number");
        }
        return new GameRequest.CharacterDeletion(id.get(), fields.length > 1 ? fields[1] : "");
    }

    /** BM canal|texte|objets ; le texte peut lui-même contenir des « | ». */
    private static ClientMessage parseChatMessage(String raw, String body) {
        int firstSeparator = body.indexOf('|');
        if (firstSeparator < 1) {
            return new ClientMessage.Malformed(raw, "missing chat channel");
        }
        String channel = body.substring(0, firstSeparator);
        String rest = body.substring(firstSeparator + 1);
        int lastSeparator = rest.lastIndexOf('|');
        return lastSeparator < 0
                ? new GameRequest.ChatMessage(channel, rest, "")
                : new GameRequest.ChatMessage(channel, rest.substring(0, lastSeparator),
                        rest.substring(lastSeparator + 1));
    }

    /** cC+canaux ou cC-canaux */
    private static ClientMessage parseChannelSubscription(String raw, String body) {
        if (body.length() < 2 || body.charAt(0) != '+' && body.charAt(0) != '-') {
            return new ClientMessage.Malformed(raw, "expected +channels or -channels");
        }
        return new GameRequest.ChannelSubscription(body.charAt(0) == '+', body.substring(1));
    }

    /** Yd nombre|faces|canal */
    private static ClientMessage parseDiceRoll(String raw, String body) {
        String[] fields = body.split("\\|", 3);
        if (fields.length != 3) {
            return new ClientMessage.Malformed(raw, "expected count|faces|channel");
        }
        Optional<Integer> count = Numbers.parseInt(fields[0]);
        Optional<Integer> faces = Numbers.parseInt(fields[1]);
        return count.isPresent() && faces.isPresent()
                ? new GameRequest.DiceRollRequest(count.get(), faces.get(), fields[2])
                : new ClientMessage.Malformed(raw, "dice are not numbers");
    }

    /** BaM x,y */
    private static ClientMessage parseWorldMapTeleport(String raw, String body) {
        if (!body.startsWith("M")) {
            return new ClientMessage.Unknown(raw);
        }
        String[] coordinates = body.substring(1).split(",");
        if (coordinates.length != 2) {
            return new ClientMessage.Malformed(raw, "expected x,y");
        }
        Optional<Integer> x = Numbers.parseInt(coordinates[0]);
        Optional<Integer> y = Numbers.parseInt(coordinates[1]);
        return x.isPresent() && y.isPresent()
                ? new GameRequest.AdminWorldMapTeleport(x.get(), y.get())
                : new ClientMessage.Malformed(raw, "coordinates are not numbers");
    }

    /** DR question|réponse */
    private static ClientMessage parseDialogAnswer(String raw, String body) {
        String[] fields = body.split("\\|");
        if (fields.length != 2) {
            return new ClientMessage.Malformed(raw, "expected question|answer");
        }
        Optional<Integer> question = Numbers.parseInt(fields[0]);
        Optional<Integer> answer = Numbers.parseInt(fields[1]);
        return question.isPresent() && answer.isPresent()
                ? new GameRequest.DialogAnswer(question.get(), answer.get())
                : new ClientMessage.Malformed(raw, "question and answer must be numbers");
    }

    /** GA500 cellule;compétence : utiliser un objet interactif (zaap, puits…). */
    private static ClientMessage parseInteraction(String raw, String body) {
        String[] fields = body.substring(ACTION_TYPE_LENGTH).split(";");
        if (fields.length != 2) {
            return new ClientMessage.Malformed(raw, "expected cell;skill");
        }
        Optional<Integer> cell = Numbers.parseInt(fields[0]);
        Optional<Integer> skill = Numbers.parseInt(fields[1]);
        return cell.isPresent() && skill.isPresent()
                ? new GameRequest.Interaction(cell.get(), skill.get())
                : new ClientMessage.Malformed(raw, "cell and skill must be numbers");
    }

    /**
     * GA903 combat;équipe : rejoindre un combat, dans l'équipe désignée par l'identifiant de son meneur.
     * GA976 combat;joueur : regarder le combat d'un ami.
     */
    private static ClientMessage parseFight(String raw, String body, String expected,
                                            BiFunction<Integer, Long, ClientMessage> request) {
        String[] fields = body.substring(ACTION_TYPE_LENGTH).split(";");
        Optional<Integer> fight = Numbers.parseInt(fields[0]);
        Optional<Long> leader = fields.length > 1 ? Numbers.parseLong(fields[1]) : Optional.empty();
        return fight.isPresent() && leader.isPresent() && fields.length == 2
                ? request.apply(fight.get(), leader.get())
                : new ClientMessage.Malformed(raw, "expected " + expected);
    }

    /** GA900, GA901, GA902 ou GA906 suivi de l'identifiant de l'autre joueur : défi, réponse, agression. */
    private static ClientMessage parsePlayerAction(String raw, String body) {
        Optional<Integer> other = Numbers.parseInt(body.substring(ACTION_TYPE_LENGTH)).filter(id -> id > 0);
        if (other.isEmpty()) {
            return new ClientMessage.Malformed(raw, "player id must be a positive number");
        }
        return switch (body.substring(0, ACTION_TYPE_LENGTH)) {
            case CHALLENGE_ACTION -> new GameRequest.Challenge(other.get());
            case ACCEPT_CHALLENGE_ACTION -> new GameRequest.ChallengeAnswer(other.get(), true);
            case REFUSE_CHALLENGE_ACTION -> new GameRequest.ChallengeAnswer(other.get(), false);
            case AGGRESSION_ACTION -> new GameRequest.Aggression(other.get());
            default -> new ClientMessage.Unknown(raw);
        };
    }

    /** GA300 sort;cellule : lancer un sort en combat. */
    private static ClientMessage parseSpellCast(String raw, String body) {
        String[] fields = body.substring(ACTION_TYPE_LENGTH).split(";");
        if (fields.length != 2) {
            return new ClientMessage.Malformed(raw, "expected spell;cell");
        }
        Optional<Integer> spell = Numbers.parseInt(fields[0]);
        Optional<Integer> cell = Numbers.parseInt(fields[1]);
        return spell.isPresent() && cell.isPresent()
                ? new GameRequest.SpellCastRequest(spell.get(), cell.get())
                : new ClientMessage.Malformed(raw, "spell and cell must be numbers");
    }

    /**
     * GA + type d'action sur 3 chiffres + arguments : déplacement (001), sort (300), coup d'arme (303), objets interactifs
     * (500), défis (900 à 902), agression (906) et attaque d'un percepteur (909).
     */
    private static ClientMessage parseGameAction(String raw, String body) {
        if (body.startsWith(INTERACTION_ACTION)) {
            return parseInteraction(raw, body);
        }
        if (body.startsWith(INDOOR_ACTION)) {
            return Numbers.parseInt(body.substring(ACTION_TYPE_LENGTH))
                    .<ClientMessage>map(GameRequest.HouseRequest.IndoorAction::new)
                    .orElseGet(() -> new ClientMessage.Malformed(raw, "skill is not a number"));
        }
        if (body.startsWith(SPELL_ACTION)) {
            return parseSpellCast(raw, body);
        }
        if (body.startsWith(ACCEPT_MARRIAGE_ACTION) || body.startsWith(REFUSE_MARRIAGE_ACTION)) {
            return new GameRequest.SpouseRequest.PriestAnswer(body.startsWith(ACCEPT_MARRIAGE_ACTION));
        }
        if (body.startsWith(CLOSE_COMBAT_ACTION)) {
            return Numbers.parseInt(body.substring(ACTION_TYPE_LENGTH))
                    .<ClientMessage>map(GameRequest.CloseCombatRequest::new)
                    .orElseGet(() -> new ClientMessage.Malformed(raw, "cell must be a number"));
        }
        if (body.startsWith(JOIN_FIGHT_ACTION)) {
            if (body.indexOf(';') < 0) {
                return Numbers.parseInt(body.substring(ACTION_TYPE_LENGTH))
                        .<ClientMessage>map(GameRequest.FightWatching::new)
                        .orElseGet(() -> new ClientMessage.Malformed(raw, "fight id is not a number"));
            }
            return parseFight(raw, body, "fight;team", GameRequest.FightJoin::new);
        }
        if (body.startsWith(DOCUMENT_QUEST_ACTION)) {
            return Numbers.parseInt(body.substring(ACTION_TYPE_LENGTH))
                    .<ClientMessage>map(GameRequest.DocumentQuest::new)
                    .orElseGet(() -> new ClientMessage.Malformed(raw, "quest id is not a number"));
        }
        if (body.startsWith(WATCH_FIGHT_ACTION)) {
            return parseFight(raw, body, "fight;player", GameRequest.FriendFightWatching::new);
        }
        if (body.startsWith(ATTACK_TAX_COLLECTOR_ACTION)) {
            return Numbers.parseInt(body.substring(ACTION_TYPE_LENGTH))
                    .<ClientMessage>map(GameRequest.TaxCollectorRequest.Attack::new)
                    .orElseGet(() -> new ClientMessage.Malformed(raw, "tax collector is not a number"));
        }
        if (body.startsWith(USE_PRISM_ACTION) || body.startsWith(ATTACK_PRISM_ACTION)) {
            return Numbers.parseInt(body.substring(ACTION_TYPE_LENGTH))
                    .<ClientMessage>map(body.startsWith(USE_PRISM_ACTION) ? GameRequest.ConquestRequest.PrismUse::new
                            : GameRequest.ConquestRequest.PrismAttack::new)
                    .orElseGet(() -> new ClientMessage.Malformed(raw, "prism is not a number"));
        }
        if (body.length() > ACTION_TYPE_LENGTH && body.charAt(0) == '9') {
            return parsePlayerAction(raw, body);
        }
        if (body.length() < ACTION_TYPE_LENGTH || !body.startsWith(MOVEMENT_ACTION)) {
            return new ClientMessage.Unknown(raw);
        }
        return PathCodec.decode(body.substring(ACTION_TYPE_LENGTH))
                .<ClientMessage>map(GameRequest.MovementRequest::new)
                .orElseGet(() -> new ClientMessage.Malformed(raw, "invalid path"));
    }

    /** FJS : rejoindre son conjoint ; FJC+ ou FJC- : le suivre à la boussole ou non. */
    private static ClientMessage parseSpouse(String raw, String body) {
        return switch (body) {
            case "S" -> new GameRequest.SpouseRequest.Join();
            case "C+", "C-" -> new GameRequest.SpouseRequest.Follow(body.equals("C+"));
            default -> new ClientMessage.Malformed(raw, "expected S, C+ or C-");
        };
    }

    /** GKK id, ou GKE id|cellule. */
    private static ClientMessage parseActionEnd(String raw, String body) {
        if (body.isEmpty()) {
            return new ClientMessage.Malformed(raw, "missing action end");
        }
        String[] fields = body.substring(1).split("\\|", -1);
        Optional<Integer> actionId = Numbers.parseInt(fields[0]);
        if (actionId.isEmpty()) {
            return new ClientMessage.Malformed(raw, "action id is not a number");
        }
        return switch (body.charAt(0)) {
            case 'K' -> new GameRequest.ActionFinished(actionId.get());
            case 'E' -> fields.length > 1 && Numbers.parseInt(fields[1]).isPresent()
                    ? new GameRequest.ActionInterrupted(actionId.get(), Numbers.parseInt(fields[1]).get())
                    : new ClientMessage.Malformed(raw, "missing cell");
            default -> new ClientMessage.Unknown(raw);
        };
    }

    private static ClientMessage parseTitleChoice(String raw, String body) {
        if (body.isBlank()) {
            return new GameRequest.TitleChoice(OptionalInt.empty());
        }
        return Numbers.parseInt(body.trim())
                .<ClientMessage>map(id -> new GameRequest.TitleChoice(id > 0 ? OptionalInt.of(id) : OptionalInt.empty()))
                .orElseGet(() -> new ClientMessage.Malformed(raw, "title id is not a number"));
    }

}
