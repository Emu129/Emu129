package fr.emu129.domain.world;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * Les cellules d'une carte, décodées depuis {@link GameMap#cellData()}. Chaque cellule tient sur
 * 10 caractères de l'alphabet du client ; seuls les bits utiles au serveur sont lus.
 */
public final class MapLayout {

    private static final String ALPHABET = "abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789-_";
    private static final int MOVEMENT_MASK = 56;
    private static final int MOVEMENT_SHIFT = 3;
    private static final int SIGHT_BLOCKER_MASK = 1;
    private static final int OBJECT_HIGH_BIT_MASK = 2;
    private static final int OBJECT_HIGH_BIT_SHIFT = 12;
    private static final int OBJECT_INTERACTIVE_MASK = 2;
    private static final int SIX_BITS = 6;
    private static final int BYTE_MOVEMENT = 2;
    private static final int BYTE_OBJECT_FLAGS = 7;
    private static final int BYTE_OBJECT_MIDDLE = 8;
    private static final int BYTE_OBJECT_LOW = 9;

    private final int width;
    private final List<MapCell> cells;

    private MapLayout(int width, List<MapCell> cells) {
        this.width = width;
        this.cells = List.copyOf(cells);
    }

    public static MapLayout of(GameMap map) {
        Objects.requireNonNull(map, "map");
        String data = map.cellData();
        List<MapCell> cells = new ArrayList<>(map.cellCount());
        for (int offset = 0; offset + GameMap.ENCODED_CELL_LENGTH <= data.length();
             offset += GameMap.ENCODED_CELL_LENGTH) {
            cells.add(decode(offset / GameMap.ENCODED_CELL_LENGTH, data, offset));
        }
        return new MapLayout(map.width(), cells);
    }

    private static MapCell decode(int id, String data, int offset) {
        int[] values = new int[GameMap.ENCODED_CELL_LENGTH];
        for (int i = 0; i < values.length; i++) {
            values[i] = Math.max(0, ALPHABET.indexOf(data.charAt(offset + i)));
        }
        boolean walkable = ((values[BYTE_MOVEMENT] & MOVEMENT_MASK) >> MOVEMENT_SHIFT) != 0;
        boolean blocksLineOfSight = (values[0] & SIGHT_BLOCKER_MASK) != 0;
        int object = ((values[0] & OBJECT_HIGH_BIT_MASK) << OBJECT_HIGH_BIT_SHIFT)
                + ((values[BYTE_OBJECT_FLAGS] & 1) << OBJECT_HIGH_BIT_SHIFT)
                + (values[BYTE_OBJECT_MIDDLE] << SIX_BITS) + values[BYTE_OBJECT_LOW];
        boolean interactive = (values[BYTE_OBJECT_FLAGS] & OBJECT_INTERACTIVE_MASK) != 0;
        return new MapCell(id, walkable, blocksLineOfSight, interactive ? object : MapCell.NO_OBJECT);
    }

    public int width() {
        return width;
    }

    public int cellCount() {
        return cells.size();
    }

    public Optional<MapCell> cell(int cellId) {
        return cellId >= 0 && cellId < cells.size() ? Optional.of(cells.get(cellId)) : Optional.empty();
    }

    public boolean isWalkable(int cellId) {
        return cell(cellId).map(MapCell::walkable).orElse(false);
    }
}
