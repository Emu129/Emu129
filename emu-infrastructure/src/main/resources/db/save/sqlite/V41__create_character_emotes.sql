-- Attitudes apprises par les personnages (EMU129-188). « S'asseoir » (1) n'y est pas : tous la connaissent.
CREATE TABLE character_emotes (
    character_id INTEGER NOT NULL REFERENCES characters (id) ON DELETE CASCADE,
    emote_id     INTEGER NOT NULL CHECK (emote_id BETWEEN 2 AND 32),
    PRIMARY KEY (character_id, emote_id)
);

-- Les personnages d'avant gardent les vingt attitudes que tous avaient.
INSERT INTO character_emotes (character_id, emote_id)
WITH known (emote_id) AS (
    VALUES (2), (3), (4), (5), (6), (7), (8), (9), (10), (11), (12), (13), (14), (15), (16), (19), (21), (22), (23)
)
SELECT characters.id, known.emote_id FROM characters CROSS JOIN known;
