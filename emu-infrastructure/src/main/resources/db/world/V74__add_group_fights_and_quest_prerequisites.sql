-- Dialogues de quête (EMU129-117) : un PNJ peut lancer plusieurs monstres, et n'accueillir ainsi que celui qui a
-- terminé une autre quête.
CREATE TABLE dialog_answer_fights_new (
    answer_id  INTEGER NOT NULL REFERENCES dialog_answers (id),
    position   INTEGER NOT NULL CHECK (position >= 0),
    monster_id INTEGER NOT NULL,
    grade      INTEGER NOT NULL,
    PRIMARY KEY (answer_id, position),
    FOREIGN KEY (monster_id, grade) REFERENCES monster_grades (monster_id, grade)
);
INSERT INTO dialog_answer_fights_new (answer_id, position, monster_id, grade)
SELECT answer_id, 0, monster_id, grade FROM dialog_answer_fights;
DROP TABLE dialog_answer_fights;
ALTER TABLE dialog_answer_fights_new RENAME TO dialog_answer_fights;

ALTER TABLE npc_quest_greetings ADD COLUMN finished_quest_id INTEGER REFERENCES quests (id);
