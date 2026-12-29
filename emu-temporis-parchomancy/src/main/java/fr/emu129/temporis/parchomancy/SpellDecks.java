package fr.emu129.temporis.parchomancy;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import java.util.stream.Stream;

import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.character.PlayerCharacter;
import fr.emu129.domain.character.SpellSlot;
import fr.emu129.domain.character.Spellbook;
import fr.emu129.domain.spell.Spell;
import fr.emu129.plugin.api.PluginSpells;
import fr.emu129.plugin.api.PluginStorage;
import fr.emu129.temporis.common.SeasonChannel;

/**
 * Les decks : dix par personnage, de quatorze cases. Les quatre sorts de classe y restent, avec dix sorts de parchemins au
 * plus. Le deck choisi est la barre de sorts du joueur ; les autres attendent dans la sauvegarde.
 */
final class SpellDecks {

    static final int CELLS = 14;
    /** Le client les numérote de 0 à 9. */
    static final int DECKS = 10;

    private static final String CURRENT = "deck.current";
    private static final int UNDELETABLE = 1;
    private static final Pattern NAME = Pattern.compile("[\\p{L}\\p{N}][\\p{L}\\p{N} '!?.-]{0,19}");
    private static final Pattern LOAD = Pattern.compile("sql(\\d)");
    private static final Pattern MOVE = Pattern.compile("sqm(\\d)\\|(\\d{1,6})\\|(\\d{1,2})");
    private static final Pattern REMOVE = Pattern.compile("sqr(\\d)\\|(\\d{1,2})");
    private static final Pattern RENAME = Pattern.compile("sqe(\\d)\\|(.*)");

    private final SeasonChannel channel;
    private final PluginSpells spells;
    private final PluginStorage storage;
    private final Set<Integer> classSpells;
    /** Tous, sauf les passifs, qui agissent sans être dans un deck. */
    private final Set<Integer> playable;

    SpellDecks(SeasonChannel channel, PluginSpells spells, PluginStorage storage, ClassSpells classSpells,
               SpellScrolls scrolls) {
        this.channel = channel;
        this.spells = spells;
        this.storage = storage;
        this.classSpells = classSpells.byBreed().values().stream().flatMap(List::stream)
                .filter(spell -> !spell.passive()).map(Spell::id).collect(Collectors.toUnmodifiableSet());
        this.playable = Stream.concat(this.classSpells.stream(), scrolls.spells().stream().map(Spell::id))
                .collect(Collectors.toUnmodifiableSet());
    }

    /** Montre tous ses decks au joueur. */
    void show(CharacterId player) {
        Map<String, String> saved = storage.of(player);
        int current = current(saved);
        channel.send(player, "sqc" + current + IntStream.range(0, DECKS).mapToObj(deck -> "~" + deck + '|'
                + name(saved, deck) + '|' + content(deck == current ? bar(player) : saved(player, saved, deck)))
                .collect(Collectors.joining()));
    }

    /** Une demande du client. Refusée ou mal écrite, elle ne change rien et le client reçoit ses vrais decks. */
    void received(PlayerCharacter character, String request) {
        CharacterId player = character.id();
        Matcher load = LOAD.matcher(request);
        Matcher move = MOVE.matcher(request);
        Matcher remove = REMOVE.matcher(request);
        Matcher rename = RENAME.matcher(request);
        if (rename.matches()) {
            rename(player, number(rename, 1), rename.group(2).strip());
            return;
        }
        boolean done = false;
        if (load.matches()) {
            done = load(player, number(load, 1));
        } else if (move.matches()) {
            done = move(player, number(move, 1), number(move, 2), number(move, 3));
        } else if (remove.matches()) {
            done = remove(player, number(remove, 1), number(remove, 2));
        }
        if (!done) {
            show(player);
        }
    }

    private void rename(CharacterId player, int deck, String name) {
        boolean accepted = NAME.matcher(name).matches();
        if (accepted) {
            storage.put(player, nameKey(deck), name);
        }
        channel.send(player, "sqe" + (accepted ? 'K' : 'E') + deck + '|' + name(storage.of(player), deck));
    }

    /** Range la barre dans le deck quitté, puis y met le deck demandé. */
    private boolean load(CharacterId player, int deck) {
        Map<String, String> saved = storage.of(player);
        int left = current(saved);
        Map<Integer, Integer> bar = bar(player);
        if (deck == left || !spells.arrangeBar(player, saved(player, saved, deck))) {
            return false;
        }
        for (int cell = 1; cell <= CELLS; cell++) {
            String key = cellKey(left, cell);
            if (bar.containsKey(cell)) {
                storage.put(player, key, String.valueOf(bar.get(cell)));
            } else if (saved.containsKey(key)) {
                storage.remove(player, key);
            }
        }
        storage.put(player, CURRENT, String.valueOf(deck));
        show(player);
        return true;
    }

    /** Place un sort ; celui qui occupait la case prend l'ancienne, ou sort du deck s'il le peut. */
    private boolean move(CharacterId player, int deck, int spell, int cell) {
        Map<Integer, Integer> before = bar(player);
        boolean known = spells.spellbookOf(player).find(spell).isPresent();
        if (deck != current(storage.of(player)) || !known || cell < 1 || cell > CELLS || !playable.contains(spell)) {
            return false;
        }
        Optional<Integer> left = cellOf(before, spell);
        Optional<Integer> occupant = Optional.ofNullable(before.get(cell));
        if (left.isEmpty() && occupant.filter(classSpells::contains).isPresent()) {
            return false;
        }
        Map<Integer, Integer> after = new TreeMap<>(before);
        left.ifPresent(after::remove);
        after.put(cell, spell);
        left.filter(old -> old != cell).ifPresent(old -> occupant.ifPresent(other -> after.put(old, other)));
        return arrange(player, deck, before, after);
    }

    private boolean remove(CharacterId player, int deck, int cell) {
        Map<Integer, Integer> before = bar(player);
        Optional<Integer> spell = Optional.ofNullable(before.get(cell));
        if (deck != current(storage.of(player)) || spell.isEmpty() || classSpells.contains(spell.get())) {
            return false;
        }
        Map<Integer, Integer> after = new TreeMap<>(before);
        after.remove(cell);
        return arrange(player, deck, before, after);
    }

    private boolean arrange(CharacterId player, int deck, Map<Integer, Integer> before, Map<Integer, Integer> after) {
        if (!spells.arrangeBar(player, after)) {
            return false;
        }
        before.keySet().stream().filter(cell -> !after.containsKey(cell))
                .forEach(cell -> channel.send(player, "sqr" + deck + '|' + cell));
        after.forEach((cell, spell) -> {
            if (!spell.equals(before.get(cell))) {
                channel.send(player, "sqm" + deck + '|' + entry(cell, spell));
            }
        });
        return true;
    }

    /** Le deck choisi : les premières cases de la barre. */
    private Map<Integer, Integer> bar(CharacterId player) {
        return cellsOf(spells.spellbookOf(player));
    }

    /** Un deck en attente, tel qu'il serait une fois choisi : avec les sorts de classe, qu'il ait servi ou non. */
    private Map<Integer, Integer> saved(CharacterId player, Map<String, String> saved, int deck) {
        Map<Integer, Integer> cells = new TreeMap<>();
        for (int cell = 1; cell <= CELLS; cell++) {
            String spell = saved.get(cellKey(deck, cell));
            if (spell != null) {
                cells.put(cell, Integer.valueOf(spell));
            }
        }
        return cellsOf(spells.spellbookOf(player).withBar(cells).keptInBar(CELLS, classSpells));
    }

    private static Map<Integer, Integer> cellsOf(Spellbook spellbook) {
        return spellbook.slots().stream()
                .filter(slot -> slot.position() != SpellSlot.NOT_IN_BAR && slot.position() <= CELLS)
                .collect(Collectors.toMap(SpellSlot::position, SpellSlot::spellId, (one, other) -> one, TreeMap::new));
    }

    private String content(Map<Integer, Integer> deck) {
        return deck.entrySet().stream().map(cell -> entry(cell.getKey(), cell.getValue()))
                .collect(Collectors.joining(";"));
    }

    private String entry(int cell, int spell) {
        return spell + "," + cell + ',' + (classSpells.contains(spell) ? UNDELETABLE : 0);
    }

    private static Optional<Integer> cellOf(Map<Integer, Integer> deck, int spell) {
        return deck.entrySet().stream().filter(cell -> cell.getValue() == spell).map(Map.Entry::getKey).findFirst();
    }

    private static int current(Map<String, String> saved) {
        return Integer.parseInt(saved.getOrDefault(CURRENT, "0"));
    }

    private static String name(Map<String, String> saved, int deck) {
        return saved.getOrDefault(nameKey(deck), "Deck " + (deck + 1));
    }

    private static String nameKey(int deck) {
        return "deck." + deck + ".name";
    }

    private static String cellKey(int deck, int cell) {
        return "deck." + deck + ".cell." + cell;
    }

    private static int number(Matcher matcher, int group) {
        return Integer.parseInt(matcher.group(group));
    }
}
