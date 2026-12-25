-- Hôtels de vente : lots mis en vente par les comptes. Seules les clés auto-incrémentées
-- diffèrent de la version PostgreSQL. Les hôtels et le modèle des objets vivent dans la base monde.
CREATE TABLE auction_listings (
    id           INTEGER PRIMARY KEY AUTOINCREMENT,
    house_map_id INTEGER NOT NULL,
    account_id   INTEGER NOT NULL REFERENCES accounts (id) ON DELETE CASCADE,
    template_id  INTEGER NOT NULL,
    quantity     INTEGER NOT NULL CHECK (quantity IN (1, 10, 100)),
    price        BIGINT  NOT NULL CHECK (price > 0),
    expires_at   BIGINT  NOT NULL
);

CREATE INDEX idx_auction_listings_house ON auction_listings (house_map_id, template_id);
CREATE INDEX idx_auction_listings_account ON auction_listings (account_id);
CREATE INDEX idx_auction_listings_expiry ON auction_listings (expires_at);

-- Effets des exemplaires d'un lot, dans l'ordre du client.
CREATE TABLE auction_listing_effects (
    listing_id INTEGER NOT NULL REFERENCES auction_listings (id) ON DELETE CASCADE,
    position   INTEGER NOT NULL,
    effect_id  INTEGER NOT NULL,
    min_value  INTEGER NOT NULL,
    max_value  INTEGER NOT NULL,
    PRIMARY KEY (listing_id, position),
    CHECK (min_value <= max_value)
);

-- Ventes conclues, pour le prix moyen d'un objet.
CREATE TABLE auction_sales (
    id           INTEGER PRIMARY KEY AUTOINCREMENT,
    house_map_id INTEGER NOT NULL,
    template_id  INTEGER NOT NULL,
    quantity     INTEGER NOT NULL CHECK (quantity > 0),
    price        BIGINT  NOT NULL CHECK (price > 0),
    sold_at      BIGINT  NOT NULL
);

CREATE INDEX idx_auction_sales_house ON auction_sales (house_map_id, template_id, sold_at);

-- Ce qu'un joueur absent apprendra à sa prochaine connexion : lot vendu, ou expiré et rendu à la banque.
CREATE TABLE auction_notices (
    id          INTEGER PRIMARY KEY AUTOINCREMENT,
    account_id  INTEGER NOT NULL REFERENCES accounts (id) ON DELETE CASCADE,
    sold        INTEGER NOT NULL CHECK (sold IN (0, 1)),
    template_id INTEGER NOT NULL,
    quantity    INTEGER NOT NULL CHECK (quantity > 0),
    price       BIGINT  NOT NULL CHECK (price >= 0)
);

CREATE INDEX idx_auction_notices_account ON auction_notices (account_id);
