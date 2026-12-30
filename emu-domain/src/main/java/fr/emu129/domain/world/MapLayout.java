package fr.emu129.domain.world;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/**
 * Les cellules d'une carte, décodées depuis {@link GameMap#cellData()}. Chaque cellule tient sur
 * 10 caractères de l'alphabet du client ; seuls les bits utiles au serveur sont lus.
 */
public final class MapLayout {

    private static final int MOVEMENT_MASK = 56;
    private static final int MOVEMENT_SHIFT = 3;
    private static final int LINE_OF_SIGHT_MASK = 1;
    private static final int ACTIVE_MASK = 32;
    private static final int OBJECT_HIGH_BIT_MASK = 2;
    private static final int OBJECT_HIGH_BIT_SHIFT = 12;
    private static final int OBJECT_INTERACTIVE_MASK = 2;
    private static final int SIX_BITS = 6;
    private static final int BYTE_MOVEMENT = 2;
    private static final int BYTE_OBJECT_FLAGS = 7;
    private static final int BYTE_OBJECT_MIDDLE = 8;
    private static final int BYTE_OBJECT_LOW = 9;

    /** Type de déplacement du sol ordinaire. */
    private static final int GROUND_MOVEMENT = 4;

    /** Distances à l'écran (une ligne vaut 1 en x, 1 en y) : voisin est-ouest 1, diagonale 1,12. */
    private static final double MAX_NEIGHBOUR_DISTANCE = 1.2;
    /** Trois cellules en diagonale. */
    private static final double MAX_CLOSE_DISTANCE = 3.5;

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
            values[i] = Math.max(0, CellAlphabet.valueOf(data.charAt(offset + i)));
        }
        int movement = (values[BYTE_MOVEMENT] & MOVEMENT_MASK) >> MOVEMENT_SHIFT;
        boolean walkable = movement != 0;
        boolean active = (values[0] & ACTIVE_MASK) != 0;
        boolean lineOfSight = (values[0] & LINE_OF_SIGHT_MASK) != 0;
        int object = ((values[0] & OBJECT_HIGH_BIT_MASK) << OBJECT_HIGH_BIT_SHIFT)
                + ((values[BYTE_OBJECT_FLAGS] & 1) << OBJECT_HIGH_BIT_SHIFT)
                + (values[BYTE_OBJECT_MIDDLE] << SIX_BITS) + values[BYTE_OBJECT_LOW];
        boolean interactive = (values[BYTE_OBJECT_FLAGS] & OBJECT_INTERACTIVE_MASK) != 0;
        return new MapCell(id, walkable, lineOfSight, interactive ? object : MapCell.NO_OBJECT, active,
                movement);
    }

    /**
     * La même carte, dont ces cellules ont changé.
     *
     * @param passages cellules qu'on peut traverser (vrai) ou non (faux), quoi qu'en disent les données du client
     */
    public MapLayout withPassages(Map<Integer, Boolean> passages) {
        if (passages.isEmpty()) {
            return this;
        }
        return new MapLayout(width, cells.stream().map(cell -> {
            Boolean open = passages.get(cell.id());
            return open == null ? cell : new MapCell(cell.id(), open, cell.lineOfSight(), cell.interactiveObject(),
                    cell.active(), open ? GROUND_MOVEMENT : 0);
        }).toList());
    }

    /** La même carte, où seules les cellules qui portent un combattant sont praticables. */
    public MapLayout forFights() {
        if (cells.stream().allMatch(cell -> cell.walkable() == cell.holdsFighters())) {
            return this;
        }
        return new MapLayout(width, cells.stream().map(cell -> new MapCell(cell.id(), cell.holdsFighters(),
                cell.lineOfSight(), cell.interactiveObject(), cell.active(), cell.movement())).toList());
    }

    public int width() {
        return width;
    }

    public int cellCount() {
        return cells.size();
    }

    public List<MapCell> cells() {
        return cells;
    }

    public Optional<MapCell> cell(int cellId) {
        return cellId >= 0 && cellId < cells.size() ? Optional.of(cells.get(cellId)) : Optional.empty();
    }

    public boolean isWalkable(int cellId) {
        return cell(cellId).map(MapCell::walkable).orElse(false);
    }

    /** Vrai si un groupe de monstres peut se tenir sur la cellule : voir {@link MapCell#holdsMonsters()}. */
    public boolean holdsMonsters(int cellId) {
        return cell(cellId).map(MapCell::holdsMonsters).orElse(false);
    }

    /**
     * La cellule praticable la plus proche de {@code cellId} (elle-même si elle l'est), pour poser
     * un personnage téléporté ; vide si la carte n'a aucune cellule praticable.
     */
    public Optional<Integer> nearestWalkable(int cellId) {
        double best = Double.MAX_VALUE;
        Integer nearest = null;
        for (MapCell cell : cells) {
            if (cell.walkable()) {
                double distance = distance(cellId, cell.id());
                if (distance < best) {
                    best = distance;
                    nearest = cell.id();
                }
            }
        }
        return Optional.ofNullable(nearest);
    }

    /** Vrai si les deux cellules se touchent à l'écran : évite de « passer » d'un bord de carte à l'autre. */
    public boolean areNeighbours(int first, int second) {
        return cell(first).isPresent() && cell(second).isPresent() && first != second
                && distance(first, second) <= MAX_NEIGHBOUR_DISTANCE;
    }

    /** Vrai si les deux cellules sont à quelques pas l'une de l'autre : assez près pour travailler à un atelier. */
    public boolean areClose(int first, int second) {
        return cell(first).isPresent() && cell(second).isPresent()
                && distance(first, second) <= MAX_CLOSE_DISTANCE;
    }

    /** Distance à l'écran : une ligne sur deux est décalée d'une demi-cellule. */
    public double distance(int from, int to) {
        double[] a = screenPosition(from);
        double[] b = screenPosition(to);
        return Math.hypot(a[0] - b[0], a[1] - b[1]);
    }

    private double[] screenPosition(int cellId) {
        int rowPair = cellId / (2 * width - 1);
        int column = cellId % (2 * width - 1);
        boolean shifted = column >= width;
        return new double[] {shifted ? column - width + 0.5 : column, rowPair * 2 + (shifted ? 1 : 0)};
    }
}
