-- Élevage des dragodindes. Identique sur SQLite et PostgreSQL.
-- Une dragodinde en liberté dans l'enclos garde place = 'STABLE' et park_map_id, avec en plus sa cellule.
ALTER TABLE mounts ADD COLUMN park_cell_id INTEGER;
-- Jauges : l'énergie et la maturité dépassent exprès leur maximum, ramené à celui de la race à la lecture. Les
-- dragodindes d'avant l'élevage restent ainsi adultes et pleines d'énergie.
ALTER TABLE mounts ADD COLUMN energy INTEGER NOT NULL DEFAULT 10000;
ALTER TABLE mounts ADD COLUMN maturity INTEGER NOT NULL DEFAULT 10000;
ALTER TABLE mounts ADD COLUMN stamina INTEGER NOT NULL DEFAULT 0;
ALTER TABLE mounts ADD COLUMN love INTEGER NOT NULL DEFAULT 0;
ALTER TABLE mounts ADD COLUMN serenity INTEGER NOT NULL DEFAULT 0;
-- Fatigue à l'instant tired_since (secondes depuis 1970) ; elle baisse ensuite d'elle-même.
ALTER TABLE mounts ADD COLUMN tiredness INTEGER NOT NULL DEFAULT 0;
ALTER TABLE mounts ADD COLUMN tired_since BIGINT NOT NULL DEFAULT 0;

-- Objets d'élevage posés par les joueurs dans les enclos ; l'enclos et le modèle vivent dans la base monde.
CREATE TABLE mount_park_objects (
    map_id      INTEGER NOT NULL,
    cell_id     INTEGER NOT NULL,
    template_id INTEGER NOT NULL,
    owner_id    BIGINT  NOT NULL REFERENCES characters (id) ON DELETE CASCADE,
    durability  INTEGER NOT NULL CHECK (durability > 0),
    PRIMARY KEY (map_id, cell_id)
);
