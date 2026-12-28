package fr.emu129.protocol.incoming;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.function.IntFunction;

/** Lit les messages de guilde (g…). */
final class GuildMessageParser {

    private static final int CREATION_FIELDS = 5;
    private static final int PROFILE_FIELDS = 4;
    private static final int DEFENCE_FIELDS = 2;
    /** Le nom qui rend à un rang celui d'origine. */
    private static final String ORIGINAL_NAME = "0";
    /** Le rang qui les désigne tous. */
    private static final int EVERY_RANK = -1;

    private GuildMessageParser() {
    }

    /** @param raw commence par g */
    static ClientMessage parse(String raw, String body) {
        return switch (raw.charAt(1)) {
            case 'C' -> parseCreation(raw, body);
            case 'V' -> new GameRequest.GuildRequest.CreationCancel();
            case 'I' -> parseTab(raw, body);
            case 'J' -> parseInvitation(raw, body);
            case 'K' -> body.isBlank() ? new ClientMessage.Malformed(raw, "missing name")
                    : new GameRequest.GuildRequest.Dismissal(body.trim());
            case 'P' -> parseProfile(raw, body);
            case 'E' -> parseEdition(raw, body);
            case 'B' -> body.length() == 1 ? new GameRequest.GuildRequest.Improvement(body.charAt(0))
                    : new ClientMessage.Malformed(raw, "expected one characteristic");
            case 'b' -> number(raw, body, GameRequest.GuildRequest.SpellImprovement::new);
            case 'H' -> new GameRequest.TaxCollectorRequest.Hire();
            case 'F' -> number(raw, body, GameRequest.TaxCollectorRequest.Dismissal::new);
            case 'T' -> parseDefence(raw, body);
            case 'f' -> number(raw, body, GameRequest.GuildTravelRequest.ToMountPark::new);
            case 'h' -> number(raw, body, GameRequest.GuildTravelRequest.ToHouse::new);
            default -> new ClientMessage.Unknown(raw);
        };
    }

    /** gTJ percepteur|défenseur remplacé (ou -1) ; gTV percepteur, avec ou sans défenseur. */
    private static ClientMessage parseDefence(String raw, String body) {
        String[] fields = body.isEmpty() ? new String[0] : body.substring(1).split("\\|");
        Optional<int[]> joined = numbers(fields, DEFENCE_FIELDS);
        Optional<int[]> left = numbers(fields, 1);
        if (body.startsWith("J") && joined.isPresent()) {
            return new GameRequest.TaxCollectorRequest.Defence(joined.get()[0], joined.get()[1]);
        }
        return body.startsWith("V") && left.isPresent()
                ? new GameRequest.TaxCollectorRequest.DefenceEnd(left.get()[0])
                : new ClientMessage.Malformed(raw, "expected a tax collector and a defender");
    }

    private static ClientMessage number(String raw, String field, IntFunction<ClientMessage> request) {
        return Numbers.parseInt(field).map(request::apply)
                .orElseGet(() -> new ClientMessage.Malformed(raw, "id is not a number"));
    }

    /** gC fond|couleur|symbole|couleur|nom. */
    private static ClientMessage parseCreation(String raw, String body) {
        String[] fields = body.split("\\|", CREATION_FIELDS);
        Optional<int[]> look = numbers(fields, CREATION_FIELDS - 1);
        return fields.length == CREATION_FIELDS && look.isPresent()
                ? new GameRequest.GuildRequest.Creation(look.get()[0], look.get()[1], look.get()[2], look.get()[3],
                        fields[4])
                : new ClientMessage.Malformed(raw, "expected background|color|symbol|color|name");
    }

    private static Optional<int[]> numbers(String[] fields, int count) {
        if (fields.length < count) {
            return Optional.empty();
        }
        int[] values = new int[count];
        for (int i = 0; i < count; i++) {
            Optional<Integer> value = Numbers.parseInt(fields[i]);
            if (value.isEmpty()) {
                return Optional.empty();
            }
            values[i] = value.get();
        }
        return Optional.of(values);
    }

    private static ClientMessage parseTab(String raw, String body) {
        return switch (body) {
            case "G" -> new GameRequest.GuildRequest.Consultation(GameRequest.GuildRequest.Tab.GENERAL);
            case "M" -> new GameRequest.GuildRequest.Consultation(GameRequest.GuildRequest.Tab.MEMBERS);
            case "I" -> new GameRequest.GuildRequest.Consultation(GameRequest.GuildRequest.Tab.INFORMATION);
            case "B" -> new GameRequest.GuildRequest.Consultation(GameRequest.GuildRequest.Tab.BOOSTS);
            case "T" -> new GameRequest.GuildRequest.Consultation(GameRequest.GuildRequest.Tab.TAX_COLLECTORS);
            case "F" -> new GameRequest.GuildRequest.Consultation(GameRequest.GuildRequest.Tab.MOUNT_PARKS);
            case "H" -> new GameRequest.GuildRequest.Consultation(GameRequest.GuildRequest.Tab.HOUSES);
            case "TV" -> new GameRequest.TaxCollectorRequest.ListClosed();
            default -> new ClientMessage.Unknown(raw);
        };
    }

    /** gJR nom : inviter ; gJK : accepter ; gJE : refuser, ou annuler son invitation. */
    private static ClientMessage parseInvitation(String raw, String body) {
        if (body.isEmpty()) {
            return new ClientMessage.Malformed(raw, "missing invitation step");
        }
        return switch (body.charAt(0)) {
            case 'R' -> body.substring(1).isBlank() ? new ClientMessage.Malformed(raw, "missing name")
                    : new GameRequest.GuildRequest.Invite(body.substring(1).trim());
            case 'K' -> new GameRequest.GuildRequest.Accept();
            case 'E' -> new GameRequest.GuildRequest.Refuse();
            default -> new ClientMessage.Unknown(raw);
        };
    }

    /** gP membre|rang|part d'expérience|droits. */
    private static ClientMessage parseProfile(String raw, String body) {
        String[] fields = body.split("\\|");
        Optional<int[]> values = numbers(fields, PROFILE_FIELDS);
        return values.isPresent() && values.get()[0] > 0
                ? new GameRequest.GuildRequest.MemberProfile(values.get()[0], values.get()[1], values.get()[2],
                        values.get()[3])
                : new ClientMessage.Malformed(raw, "expected member|rank|experience|rights");
    }

    /** gEN texte, gEI texte, gER rang;nom|rang;nom… */
    private static ClientMessage parseEdition(String raw, String body) {
        if (body.isEmpty()) {
            return new ClientMessage.Malformed(raw, "missing edition");
        }
        String content = body.substring(1);
        return switch (body.charAt(0)) {
            case 'N' -> new GameRequest.GuildRequest.NoteEdition(content);
            case 'I' -> new GameRequest.GuildRequest.InformationEdition(content);
            case 'R' -> parseRankNames(raw, content);
            default -> new ClientMessage.Unknown(raw);
        };
    }

    private static ClientMessage parseRankNames(String raw, String content) {
        Map<Integer, String> names = new HashMap<>();
        for (String entry : content.split("\\|")) {
            String[] fields = entry.split(";", 2);
            Optional<Integer> rank = Numbers.parseInt(fields[0]);
            if (fields.length < 2 || rank.isEmpty()) {
                return new ClientMessage.Malformed(raw, "expected rank;name");
            }
            if (rank.get() == EVERY_RANK) {
                return new GameRequest.GuildRequest.RankNamesReset();
            }
            names.put(rank.get(), fields[1].equals(ORIGINAL_NAME) ? "" : fields[1]);
        }
        return new GameRequest.GuildRequest.RankNamesEdition(names);
    }
}
