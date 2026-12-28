-- Dernière entrée en jeu de chaque compte, montrée à la suivante (EMU129-307). Dans la base commune des comptes.
CREATE TABLE account_connections (
    account_id     INTEGER NOT NULL PRIMARY KEY,
    connected_at   BIGINT NOT NULL,        -- millisecondes depuis 1970
    masked_address VARCHAR(64) NOT NULL    -- jamais l'adresse entière : ***.***.***.214
);
