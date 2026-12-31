-- Un tour de roue par compte et par jour, heure de Paris (EMU129-361).
CREATE TABLE ogrine_wheel_spins (
    account_id BIGINT      NOT NULL REFERENCES accounts (id) ON DELETE CASCADE,
    spin_day   VARCHAR(10) NOT NULL,   -- 2026-12-31
    ogrines    BIGINT      NOT NULL,
    PRIMARY KEY (account_id, spin_day)
);
