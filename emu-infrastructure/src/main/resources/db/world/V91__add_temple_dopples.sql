-- Dopeuls des temples et échange de leurs doplons (EMU129-194), générés par tools/generate_quest_dialogs_migration.py dopples.
-- Ne pas modifier à la main : relancer le générateur.

-- Quêtes qui se refont, ce nombre d'heures après les avoir finies.
CREATE TABLE quest_repeats (
    quest_id INTEGER NOT NULL PRIMARY KEY REFERENCES quests (id),
    hours    INTEGER NOT NULL CHECK (hours >= 0)
);
-- Expérience et kamas qui s'ajoutent à la récompense d'une étape à partir de ce niveau, jusqu'à la part suivante.
CREATE TABLE quest_step_level_rewards (
    step_id    INTEGER NOT NULL REFERENCES quest_steps (id),
    min_level  INTEGER NOT NULL CHECK (min_level >= 0),
    experience BIGINT  NOT NULL CHECK (experience >= 0),
    kamas      BIGINT  NOT NULL CHECK (kamas >= 0),
    PRIMARY KEY (step_id, min_level)
);
-- Monstre que la réponse fait combattre, dans le grade qui convient au niveau du joueur.
CREATE TABLE dialog_answer_matching_fights (
    answer_id  INTEGER NOT NULL PRIMARY KEY REFERENCES dialog_answers (id),
    monster_id INTEGER NOT NULL REFERENCES monsters (id)
);
-- Objet qui sert de monnaie à un PNJ, et nombre de ces pièces que coûte une réponse.
CREATE TABLE npc_currencies (
    npc_template_id  INTEGER NOT NULL PRIMARY KEY REFERENCES npc_templates (id),
    item_template_id INTEGER NOT NULL REFERENCES item_templates (id)
);
ALTER TABLE dialog_answer_costs ADD COLUMN own_currency INTEGER NOT NULL DEFAULT 0;

INSERT INTO dialog_questions (id, text) VALUES
    (1784, 'Reviens me voir plus tard, quand tu seras capable d''utiliser au moins six sorts de classe différents...'),
    (7106, 'Tu as vaincu le dopeul ? Félicitations ! Voici ta récompense bien méritée.'),
    (7135, 'C''est un long périple que tu as achevé là.'),
    (7512, 'Quelle caractéristique doit modifier ce parchemin ?'),
    (7520, 'Contre quels doplons souhaites-tu faire l''échange ?'),
    (7521, 'Contre quels doplons souhaites-tu faire l''échange ?'),
    (7522, 'Contre quels doplons souhaites-tu faire l''échange ?'),
    (7524, 'Contre quels doplons souhaites-tu faire l''échange ?'),
    (7525, 'Contre quels doplons souhaites-tu faire l''échange ?'),
    (7527, 'Contre quels doplons souhaites-tu faire l''échange ?'),
    (7528, 'Contre quels doplons souhaites-tu faire l''échange ?'),
    (7529, 'Contre quels doplons souhaites-tu faire l''échange ?'),
    (7530, 'Contre quels doplons souhaites-tu faire l''échange ?'),
    (7531, 'Contre quels doplons souhaites-tu faire l''échange ?'),
    (7532, 'Contre quels doplons souhaites-tu faire l''échange ?'),
    (7533, 'Contre quels doplons souhaites-tu faire l''échange ?'),
    (7534, 'Contre quels doplons souhaites-tu faire l''échange ?'),
    (7535, 'Contre quels doplons souhaites-tu faire l''échange ?'),
    (7536, 'Contre quels doplons souhaites-tu faire l''échange ?'),
    (7537, 'Contre quels doplons souhaites-tu faire l''échange ?'),
    (7539, 'Contre quels doplons souhaites-tu faire l''échange ?'),
    (7540, 'Contre quels doplons souhaites-tu faire l''échange ?'),
    (7541, 'Contre quels doplons souhaites-tu faire l''échange ?'),
    (7542, 'Contre quels doplons souhaites-tu faire l''échange ?'),
    (7543, 'Contre quels doplons souhaites-tu faire l''échange ?');
DELETE FROM dialog_question_answers WHERE question_id IN (1758, 1764, 1766, 1767, 1768, 1769, 1770, 1771, 1772, 1773, 1799, 1834, 6963, 7108, 7135, 7511, 7512, 7513, 7514, 7520, 7521, 7522, 7523, 7524, 7525, 7526, 7527, 7528, 7529, 7530, 7531, 7532, 7533, 7534, 7535, 7536, 7537, 7538, 7539, 7540, 7541, 7542, 7543);
INSERT INTO dialog_question_answers (question_id, position, answer_id) VALUES
    (1758, 0, 1415),
    (1758, 1, 6697),
    (1758, 2, 6772),
    (1758, 3, 1419),
    (1764, 0, 2264),
    (1764, 1, 6697),
    (1764, 2, 6772),
    (1764, 3, 1419),
    (1766, 0, 1485),
    (1766, 1, 6697),
    (1766, 2, 6772),
    (1766, 3, 1419),
    (1767, 0, 1509),
    (1767, 1, 6697),
    (1767, 2, 6772),
    (1767, 3, 1419),
    (1768, 0, 6747),
    (1768, 1, 6697),
    (1768, 2, 6772),
    (1768, 3, 1419),
    (1769, 0, 6407),
    (1769, 1, 6697),
    (1769, 2, 6772),
    (1769, 3, 1419),
    (1770, 0, 1581),
    (1770, 1, 6697),
    (1770, 2, 6772),
    (1770, 3, 1419),
    (1771, 0, 1559),
    (1771, 1, 6697),
    (1771, 2, 6772),
    (1771, 3, 1419),
    (1772, 0, 1515),
    (1772, 1, 6697),
    (1772, 2, 6772),
    (1772, 3, 1419),
    (1773, 0, 1575),
    (1773, 1, 6697),
    (1773, 2, 6772),
    (1773, 3, 1419),
    (1799, 0, 1520),
    (1799, 1, 6697),
    (1799, 2, 6772),
    (1799, 3, 1419),
    (1834, 0, 6697),
    (1834, 1, 6772),
    (6963, 0, 6429),
    (6963, 1, 6697),
    (6963, 2, 6772),
    (6963, 3, 1419),
    (7108, 0, 7355),
    (7108, 1, 6768),
    (7135, 0, 5378),
    (7511, 0, 7360),
    (7511, 1, 7361),
    (7511, 2, 7362),
    (7511, 3, 7363),
    (7511, 4, 7364),
    (7511, 5, 7365),
    (7512, 0, 7371),
    (7512, 1, 7372),
    (7512, 2, 7373),
    (7512, 3, 7374),
    (7512, 4, 7375),
    (7512, 5, 7376),
    (7513, 0, 7379),
    (7513, 1, 7380),
    (7513, 2, 7381),
    (7513, 3, 7382),
    (7513, 4, 7383),
    (7513, 5, 7384),
    (7514, 0, 7387),
    (7514, 1, 7388),
    (7514, 2, 7389),
    (7514, 3, 7390),
    (7514, 4, 7391),
    (7514, 5, 7392),
    (7520, 0, 7395),
    (7520, 1, 7396),
    (7521, 0, 7397),
    (7521, 1, 7398),
    (7522, 0, 7399),
    (7522, 1, 7400),
    (7523, 0, 7401),
    (7523, 1, 7402),
    (7524, 0, 7403),
    (7524, 1, 7404),
    (7525, 0, 7405),
    (7525, 1, 7406),
    (7526, 0, 7407),
    (7526, 1, 7408),
    (7527, 0, 7409),
    (7527, 1, 7410),
    (7528, 0, 7411),
    (7528, 1, 7412),
    (7529, 0, 7413),
    (7529, 1, 7414),
    (7530, 0, 7415),
    (7530, 1, 7416),
    (7531, 0, 7417),
    (7531, 1, 7418),
    (7532, 0, 7419),
    (7532, 1, 7420),
    (7533, 0, 7421),
    (7533, 1, 7422),
    (7534, 0, 7423),
    (7534, 1, 7424),
    (7535, 0, 7425),
    (7535, 1, 7426),
    (7536, 0, 7427),
    (7536, 1, 7428),
    (7537, 0, 7429),
    (7537, 1, 7430),
    (7538, 0, 7431),
    (7538, 1, 7432),
    (7539, 0, 7433),
    (7539, 1, 7434),
    (7540, 0, 7435),
    (7540, 1, 7436),
    (7541, 0, 7437),
    (7541, 1, 7438),
    (7542, 0, 7439),
    (7542, 1, 7440),
    (7543, 0, 7441),
    (7543, 1, 7442);
DELETE FROM dialog_answer_cost_items WHERE answer_id IN (1415, 1419, 1485, 1509, 1515, 1520, 1559, 1575, 1581, 2264, 5378, 6407, 6429, 6697, 6747, 6770, 6771, 6772, 7356, 7357, 7358, 7359, 7360, 7361, 7362, 7363, 7364, 7365, 7371, 7372, 7373, 7374, 7375, 7376, 7379, 7380, 7381, 7382, 7383, 7384, 7387, 7388, 7389, 7390, 7391, 7392, 7395, 7396, 7397, 7398, 7399, 7400, 7401, 7402, 7403, 7404, 7405, 7406, 7407, 7408, 7409, 7410, 7411, 7412, 7413, 7414, 7415, 7416, 7417, 7418, 7419, 7420, 7421, 7422, 7423, 7424, 7425, 7426, 7427, 7428, 7429, 7430, 7431, 7432, 7433, 7434, 7435, 7436, 7437, 7438, 7439, 7440, 7441, 7442);
DELETE FROM dialog_answer_costs WHERE answer_id IN (1415, 1419, 1485, 1509, 1515, 1520, 1559, 1575, 1581, 2264, 5378, 6407, 6429, 6697, 6747, 6770, 6771, 6772, 7356, 7357, 7358, 7359, 7360, 7361, 7362, 7363, 7364, 7365, 7371, 7372, 7373, 7374, 7375, 7376, 7379, 7380, 7381, 7382, 7383, 7384, 7387, 7388, 7389, 7390, 7391, 7392, 7395, 7396, 7397, 7398, 7399, 7400, 7401, 7402, 7403, 7404, 7405, 7406, 7407, 7408, 7409, 7410, 7411, 7412, 7413, 7414, 7415, 7416, 7417, 7418, 7419, 7420, 7421, 7422, 7423, 7424, 7425, 7426, 7427, 7428, 7429, 7430, 7431, 7432, 7433, 7434, 7435, 7436, 7437, 7438, 7439, 7440, 7441, 7442);
DELETE FROM dialog_answer_effects WHERE answer_id IN (1415, 1419, 1485, 1509, 1515, 1520, 1559, 1575, 1581, 2264, 5378, 6407, 6429, 6697, 6747, 6770, 6771, 6772, 7356, 7357, 7358, 7359, 7360, 7361, 7362, 7363, 7364, 7365, 7371, 7372, 7373, 7374, 7375, 7376, 7379, 7380, 7381, 7382, 7383, 7384, 7387, 7388, 7389, 7390, 7391, 7392, 7395, 7396, 7397, 7398, 7399, 7400, 7401, 7402, 7403, 7404, 7405, 7406, 7407, 7408, 7409, 7410, 7411, 7412, 7413, 7414, 7415, 7416, 7417, 7418, 7419, 7420, 7421, 7422, 7423, 7424, 7425, 7426, 7427, 7428, 7429, 7430, 7431, 7432, 7433, 7434, 7435, 7436, 7437, 7438, 7439, 7440, 7441, 7442);
DELETE FROM dialog_answer_rewards WHERE answer_id IN (1415, 1419, 1485, 1509, 1515, 1520, 1559, 1575, 1581, 2264, 5378, 6407, 6429, 6697, 6747, 6770, 6771, 6772, 7356, 7357, 7358, 7359, 7360, 7361, 7362, 7363, 7364, 7365, 7371, 7372, 7373, 7374, 7375, 7376, 7379, 7380, 7381, 7382, 7383, 7384, 7387, 7388, 7389, 7390, 7391, 7392, 7395, 7396, 7397, 7398, 7399, 7400, 7401, 7402, 7403, 7404, 7405, 7406, 7407, 7408, 7409, 7410, 7411, 7412, 7413, 7414, 7415, 7416, 7417, 7418, 7419, 7420, 7421, 7422, 7423, 7424, 7425, 7426, 7427, 7428, 7429, 7430, 7431, 7432, 7433, 7434, 7435, 7436, 7437, 7438, 7439, 7440, 7441, 7442);
DELETE FROM dialog_answer_quests WHERE answer_id IN (1415, 1419, 1485, 1509, 1515, 1520, 1559, 1575, 1581, 2264, 5378, 6407, 6429, 6697, 6747, 6770, 6771, 6772, 7356, 7357, 7358, 7359, 7360, 7361, 7362, 7363, 7364, 7365, 7371, 7372, 7373, 7374, 7375, 7376, 7379, 7380, 7381, 7382, 7383, 7384, 7387, 7388, 7389, 7390, 7391, 7392, 7395, 7396, 7397, 7398, 7399, 7400, 7401, 7402, 7403, 7404, 7405, 7406, 7407, 7408, 7409, 7410, 7411, 7412, 7413, 7414, 7415, 7416, 7417, 7418, 7419, 7420, 7421, 7422, 7423, 7424, 7425, 7426, 7427, 7428, 7429, 7430, 7431, 7432, 7433, 7434, 7435, 7436, 7437, 7438, 7439, 7440, 7441, 7442);
DELETE FROM dialog_answer_fights WHERE answer_id IN (1415, 1419, 1485, 1509, 1515, 1520, 1559, 1575, 1581, 2264, 5378, 6407, 6429, 6697, 6747, 6770, 6771, 6772, 7356, 7357, 7358, 7359, 7360, 7361, 7362, 7363, 7364, 7365, 7371, 7372, 7373, 7374, 7375, 7376, 7379, 7380, 7381, 7382, 7383, 7384, 7387, 7388, 7389, 7390, 7391, 7392, 7395, 7396, 7397, 7398, 7399, 7400, 7401, 7402, 7403, 7404, 7405, 7406, 7407, 7408, 7409, 7410, 7411, 7412, 7413, 7414, 7415, 7416, 7417, 7418, 7419, 7420, 7421, 7422, 7423, 7424, 7425, 7426, 7427, 7428, 7429, 7430, 7431, 7432, 7433, 7434, 7435, 7436, 7437, 7438, 7439, 7440, 7441, 7442);
DELETE FROM dialog_answer_experience WHERE answer_id IN (1415, 1419, 1485, 1509, 1515, 1520, 1559, 1575, 1581, 2264, 5378, 6407, 6429, 6697, 6747, 6770, 6771, 6772, 7356, 7357, 7358, 7359, 7360, 7361, 7362, 7363, 7364, 7365, 7371, 7372, 7373, 7374, 7375, 7376, 7379, 7380, 7381, 7382, 7383, 7384, 7387, 7388, 7389, 7390, 7391, 7392, 7395, 7396, 7397, 7398, 7399, 7400, 7401, 7402, 7403, 7404, 7405, 7406, 7407, 7408, 7409, 7410, 7411, 7412, 7413, 7414, 7415, 7416, 7417, 7418, 7419, 7420, 7421, 7422, 7423, 7424, 7425, 7426, 7427, 7428, 7429, 7430, 7431, 7432, 7433, 7434, 7435, 7436, 7437, 7438, 7439, 7440, 7441, 7442);
DELETE FROM dialog_answer_jobs WHERE answer_id IN (1415, 1419, 1485, 1509, 1515, 1520, 1559, 1575, 1581, 2264, 5378, 6407, 6429, 6697, 6747, 6770, 6771, 6772, 7356, 7357, 7358, 7359, 7360, 7361, 7362, 7363, 7364, 7365, 7371, 7372, 7373, 7374, 7375, 7376, 7379, 7380, 7381, 7382, 7383, 7384, 7387, 7388, 7389, 7390, 7391, 7392, 7395, 7396, 7397, 7398, 7399, 7400, 7401, 7402, 7403, 7404, 7405, 7406, 7407, 7408, 7409, 7410, 7411, 7412, 7413, 7414, 7415, 7416, 7417, 7418, 7419, 7420, 7421, 7422, 7423, 7424, 7425, 7426, 7427, 7428, 7429, 7430, 7431, 7432, 7433, 7434, 7435, 7436, 7437, 7438, 7439, 7440, 7441, 7442);
INSERT INTO dialog_answer_effects (answer_id, position, effect, next_question_id, map_id, cell_id) VALUES
    (1415, 0, 'CLOSE', NULL, NULL, NULL),
    (1419, 0, 'ASK_QUESTION', 205, NULL, NULL),
    (1485, 0, 'CLOSE', NULL, NULL, NULL),
    (1509, 0, 'CLOSE', NULL, NULL, NULL),
    (1515, 0, 'CLOSE', NULL, NULL, NULL),
    (1520, 0, 'CLOSE', NULL, NULL, NULL),
    (1559, 0, 'CLOSE', NULL, NULL, NULL),
    (1575, 0, 'CLOSE', NULL, NULL, NULL),
    (1581, 0, 'CLOSE', NULL, NULL, NULL),
    (2264, 0, 'CLOSE', NULL, NULL, NULL),
    (5378, 0, 'CLOSE', NULL, NULL, NULL),
    (6407, 0, 'CLOSE', NULL, NULL, NULL),
    (6429, 0, 'CLOSE', NULL, NULL, NULL),
    (6697, 0, 'ASK_QUESTION', 7108, NULL, NULL),
    (6747, 0, 'CLOSE', NULL, NULL, NULL),
    (6770, 0, 'CLOSE', NULL, NULL, NULL),
    (6771, 0, 'CLOSE', NULL, NULL, NULL),
    (6772, 0, 'ASK_QUESTION', 7136, NULL, NULL),
    (7356, 0, 'ASK_QUESTION', 7511, NULL, NULL),
    (7357, 0, 'ASK_QUESTION', 7512, NULL, NULL),
    (7358, 0, 'ASK_QUESTION', 7513, NULL, NULL),
    (7359, 0, 'ASK_QUESTION', 7514, NULL, NULL),
    (7360, 0, 'ASK_QUESTION', 7520, NULL, NULL),
    (7361, 0, 'ASK_QUESTION', 7521, NULL, NULL),
    (7362, 0, 'ASK_QUESTION', 7522, NULL, NULL),
    (7363, 0, 'ASK_QUESTION', 7523, NULL, NULL),
    (7364, 0, 'ASK_QUESTION', 7524, NULL, NULL),
    (7365, 0, 'ASK_QUESTION', 7525, NULL, NULL),
    (7371, 0, 'ASK_QUESTION', 7532, NULL, NULL),
    (7372, 0, 'ASK_QUESTION', 7533, NULL, NULL),
    (7373, 0, 'ASK_QUESTION', 7534, NULL, NULL),
    (7374, 0, 'ASK_QUESTION', 7535, NULL, NULL),
    (7375, 0, 'ASK_QUESTION', 7536, NULL, NULL),
    (7376, 0, 'ASK_QUESTION', 7537, NULL, NULL),
    (7379, 0, 'ASK_QUESTION', 7526, NULL, NULL),
    (7380, 0, 'ASK_QUESTION', 7527, NULL, NULL),
    (7381, 0, 'ASK_QUESTION', 7528, NULL, NULL),
    (7382, 0, 'ASK_QUESTION', 7529, NULL, NULL),
    (7383, 0, 'ASK_QUESTION', 7530, NULL, NULL),
    (7384, 0, 'ASK_QUESTION', 7531, NULL, NULL),
    (7387, 0, 'ASK_QUESTION', 7538, NULL, NULL),
    (7388, 0, 'ASK_QUESTION', 7539, NULL, NULL),
    (7389, 0, 'ASK_QUESTION', 7540, NULL, NULL),
    (7390, 0, 'ASK_QUESTION', 7541, NULL, NULL),
    (7391, 0, 'ASK_QUESTION', 7542, NULL, NULL),
    (7392, 0, 'ASK_QUESTION', 7543, NULL, NULL),
    (7395, 0, 'CLOSE', NULL, NULL, NULL),
    (7396, 0, 'CLOSE', NULL, NULL, NULL),
    (7397, 0, 'CLOSE', NULL, NULL, NULL),
    (7398, 0, 'CLOSE', NULL, NULL, NULL),
    (7399, 0, 'CLOSE', NULL, NULL, NULL),
    (7400, 0, 'CLOSE', NULL, NULL, NULL),
    (7401, 0, 'CLOSE', NULL, NULL, NULL),
    (7402, 0, 'CLOSE', NULL, NULL, NULL),
    (7403, 0, 'CLOSE', NULL, NULL, NULL),
    (7404, 0, 'CLOSE', NULL, NULL, NULL),
    (7405, 0, 'CLOSE', NULL, NULL, NULL),
    (7406, 0, 'CLOSE', NULL, NULL, NULL),
    (7407, 0, 'CLOSE', NULL, NULL, NULL),
    (7408, 0, 'CLOSE', NULL, NULL, NULL),
    (7409, 0, 'CLOSE', NULL, NULL, NULL),
    (7410, 0, 'CLOSE', NULL, NULL, NULL),
    (7411, 0, 'CLOSE', NULL, NULL, NULL),
    (7412, 0, 'CLOSE', NULL, NULL, NULL),
    (7413, 0, 'CLOSE', NULL, NULL, NULL),
    (7414, 0, 'CLOSE', NULL, NULL, NULL),
    (7415, 0, 'CLOSE', NULL, NULL, NULL),
    (7416, 0, 'CLOSE', NULL, NULL, NULL),
    (7417, 0, 'CLOSE', NULL, NULL, NULL),
    (7418, 0, 'CLOSE', NULL, NULL, NULL),
    (7419, 0, 'CLOSE', NULL, NULL, NULL),
    (7420, 0, 'CLOSE', NULL, NULL, NULL),
    (7421, 0, 'CLOSE', NULL, NULL, NULL),
    (7422, 0, 'CLOSE', NULL, NULL, NULL),
    (7423, 0, 'CLOSE', NULL, NULL, NULL),
    (7424, 0, 'CLOSE', NULL, NULL, NULL),
    (7425, 0, 'CLOSE', NULL, NULL, NULL),
    (7426, 0, 'CLOSE', NULL, NULL, NULL),
    (7427, 0, 'CLOSE', NULL, NULL, NULL),
    (7428, 0, 'CLOSE', NULL, NULL, NULL),
    (7429, 0, 'CLOSE', NULL, NULL, NULL),
    (7430, 0, 'CLOSE', NULL, NULL, NULL),
    (7431, 0, 'CLOSE', NULL, NULL, NULL),
    (7432, 0, 'CLOSE', NULL, NULL, NULL),
    (7433, 0, 'CLOSE', NULL, NULL, NULL),
    (7434, 0, 'CLOSE', NULL, NULL, NULL),
    (7435, 0, 'CLOSE', NULL, NULL, NULL),
    (7436, 0, 'CLOSE', NULL, NULL, NULL),
    (7437, 0, 'CLOSE', NULL, NULL, NULL),
    (7438, 0, 'CLOSE', NULL, NULL, NULL),
    (7439, 0, 'CLOSE', NULL, NULL, NULL),
    (7440, 0, 'CLOSE', NULL, NULL, NULL),
    (7441, 0, 'CLOSE', NULL, NULL, NULL),
    (7442, 0, 'CLOSE', NULL, NULL, NULL);
INSERT INTO dialog_answer_costs (answer_id, kamas, unless_owned_item_id, refused_question_id, own_currency) VALUES
    (7395, 0, NULL, 7519, 0),
    (7396, 0, NULL, 7519, 7),
    (7397, 0, NULL, 7519, 0),
    (7398, 0, NULL, 7519, 7),
    (7399, 0, NULL, 7519, 0),
    (7400, 0, NULL, 7519, 7),
    (7401, 0, NULL, 7519, 0),
    (7402, 0, NULL, 7519, 7),
    (7403, 0, NULL, 7519, 0),
    (7404, 0, NULL, 7519, 7),
    (7405, 0, NULL, 7519, 0),
    (7406, 0, NULL, 7519, 7),
    (7407, 0, NULL, 7519, 0),
    (7408, 0, NULL, 7519, 28),
    (7409, 0, NULL, 7519, 0),
    (7410, 0, NULL, 7519, 28),
    (7411, 0, NULL, 7519, 0),
    (7412, 0, NULL, 7519, 28),
    (7413, 0, NULL, 7519, 0),
    (7414, 0, NULL, 7519, 28),
    (7415, 0, NULL, 7519, 0),
    (7416, 0, NULL, 7519, 28),
    (7417, 0, NULL, 7519, 0),
    (7418, 0, NULL, 7519, 28),
    (7419, 0, NULL, 7519, 0),
    (7420, 0, NULL, 7519, 14),
    (7421, 0, NULL, 7519, 0),
    (7422, 0, NULL, 7519, 14),
    (7423, 0, NULL, 7519, 0),
    (7424, 0, NULL, 7519, 14),
    (7425, 0, NULL, 7519, 0),
    (7426, 0, NULL, 7519, 14),
    (7427, 0, NULL, 7519, 0),
    (7428, 0, NULL, 7519, 14),
    (7429, 0, NULL, 7519, 0),
    (7430, 0, NULL, 7519, 14),
    (7431, 0, NULL, 7519, 0),
    (7432, 0, NULL, 7519, 70),
    (7433, 0, NULL, 7519, 0),
    (7434, 0, NULL, 7519, 70),
    (7435, 0, NULL, 7519, 0),
    (7436, 0, NULL, 7519, 70),
    (7437, 0, NULL, 7519, 0),
    (7438, 0, NULL, 7519, 70),
    (7439, 0, NULL, 7519, 0),
    (7440, 0, NULL, 7519, 70),
    (7441, 0, NULL, 7519, 0),
    (7442, 0, NULL, 7519, 70);
INSERT INTO dialog_answer_cost_items (answer_id, item_template_id, quantity, consumed) VALUES
    (7395, 10306, 1, 1),
    (7395, 10308, 1, 1),
    (7395, 10305, 1, 1),
    (7395, 10312, 1, 1),
    (7395, 10313, 1, 1),
    (7395, 10303, 1, 1),
    (7395, 10304, 1, 1),
    (7395, 10307, 1, 1),
    (7395, 10302, 1, 1),
    (7395, 10311, 1, 1),
    (7395, 10310, 1, 1),
    (7395, 10309, 1, 1),
    (7397, 10306, 1, 1),
    (7397, 10308, 1, 1),
    (7397, 10305, 1, 1),
    (7397, 10312, 1, 1),
    (7397, 10313, 1, 1),
    (7397, 10303, 1, 1),
    (7397, 10304, 1, 1),
    (7397, 10307, 1, 1),
    (7397, 10302, 1, 1),
    (7397, 10311, 1, 1),
    (7397, 10310, 1, 1),
    (7397, 10309, 1, 1),
    (7399, 10306, 1, 1),
    (7399, 10308, 1, 1),
    (7399, 10305, 1, 1),
    (7399, 10312, 1, 1),
    (7399, 10313, 1, 1),
    (7399, 10303, 1, 1),
    (7399, 10304, 1, 1),
    (7399, 10307, 1, 1),
    (7399, 10302, 1, 1),
    (7399, 10311, 1, 1),
    (7399, 10310, 1, 1),
    (7399, 10309, 1, 1),
    (7401, 10306, 1, 1),
    (7401, 10308, 1, 1),
    (7401, 10305, 1, 1),
    (7401, 10312, 1, 1),
    (7401, 10313, 1, 1),
    (7401, 10303, 1, 1),
    (7401, 10304, 1, 1),
    (7401, 10307, 1, 1),
    (7401, 10302, 1, 1),
    (7401, 10311, 1, 1),
    (7401, 10310, 1, 1),
    (7401, 10309, 1, 1),
    (7403, 10306, 1, 1),
    (7403, 10308, 1, 1),
    (7403, 10305, 1, 1),
    (7403, 10312, 1, 1),
    (7403, 10313, 1, 1),
    (7403, 10303, 1, 1),
    (7403, 10304, 1, 1),
    (7403, 10307, 1, 1),
    (7403, 10302, 1, 1),
    (7403, 10311, 1, 1),
    (7403, 10310, 1, 1),
    (7403, 10309, 1, 1),
    (7405, 10306, 1, 1),
    (7405, 10308, 1, 1),
    (7405, 10305, 1, 1),
    (7405, 10312, 1, 1),
    (7405, 10313, 1, 1),
    (7405, 10303, 1, 1),
    (7405, 10304, 1, 1),
    (7405, 10307, 1, 1),
    (7405, 10302, 1, 1),
    (7405, 10311, 1, 1),
    (7405, 10310, 1, 1),
    (7405, 10309, 1, 1),
    (7407, 10306, 4, 1),
    (7407, 10308, 4, 1),
    (7407, 10305, 4, 1),
    (7407, 10312, 4, 1),
    (7407, 10313, 4, 1),
    (7407, 10303, 4, 1),
    (7407, 10304, 4, 1),
    (7407, 10307, 4, 1),
    (7407, 10302, 4, 1),
    (7407, 10311, 4, 1),
    (7407, 10310, 4, 1),
    (7407, 10309, 4, 1),
    (7409, 10306, 4, 1),
    (7409, 10308, 4, 1),
    (7409, 10305, 4, 1),
    (7409, 10312, 4, 1),
    (7409, 10313, 4, 1),
    (7409, 10303, 4, 1),
    (7409, 10304, 4, 1),
    (7409, 10307, 4, 1),
    (7409, 10302, 4, 1),
    (7409, 10311, 4, 1),
    (7409, 10310, 4, 1),
    (7409, 10309, 4, 1),
    (7411, 10306, 4, 1),
    (7411, 10308, 4, 1),
    (7411, 10305, 4, 1),
    (7411, 10312, 4, 1),
    (7411, 10313, 4, 1),
    (7411, 10303, 4, 1),
    (7411, 10304, 4, 1),
    (7411, 10307, 4, 1),
    (7411, 10302, 4, 1),
    (7411, 10311, 4, 1),
    (7411, 10310, 4, 1),
    (7411, 10309, 4, 1),
    (7413, 10306, 4, 1),
    (7413, 10308, 4, 1),
    (7413, 10305, 4, 1),
    (7413, 10312, 4, 1),
    (7413, 10313, 4, 1),
    (7413, 10303, 4, 1),
    (7413, 10304, 4, 1),
    (7413, 10307, 4, 1),
    (7413, 10302, 4, 1),
    (7413, 10311, 4, 1),
    (7413, 10310, 4, 1),
    (7413, 10309, 4, 1),
    (7415, 10306, 4, 1),
    (7415, 10308, 4, 1),
    (7415, 10305, 4, 1),
    (7415, 10312, 4, 1),
    (7415, 10313, 4, 1),
    (7415, 10303, 4, 1),
    (7415, 10304, 4, 1),
    (7415, 10307, 4, 1),
    (7415, 10302, 4, 1),
    (7415, 10311, 4, 1),
    (7415, 10310, 4, 1),
    (7415, 10309, 4, 1),
    (7417, 10306, 4, 1),
    (7417, 10308, 4, 1),
    (7417, 10305, 4, 1),
    (7417, 10312, 4, 1),
    (7417, 10313, 4, 1),
    (7417, 10303, 4, 1),
    (7417, 10304, 4, 1),
    (7417, 10307, 4, 1),
    (7417, 10302, 4, 1),
    (7417, 10311, 4, 1),
    (7417, 10310, 4, 1),
    (7417, 10309, 4, 1),
    (7419, 10306, 2, 1),
    (7419, 10308, 2, 1),
    (7419, 10305, 2, 1),
    (7419, 10312, 2, 1),
    (7419, 10313, 2, 1),
    (7419, 10303, 2, 1),
    (7419, 10304, 2, 1),
    (7419, 10307, 2, 1),
    (7419, 10302, 2, 1),
    (7419, 10311, 2, 1),
    (7419, 10310, 2, 1),
    (7419, 10309, 2, 1),
    (7421, 10306, 2, 1),
    (7421, 10308, 2, 1),
    (7421, 10305, 2, 1),
    (7421, 10312, 2, 1),
    (7421, 10313, 2, 1),
    (7421, 10303, 2, 1),
    (7421, 10304, 2, 1),
    (7421, 10307, 2, 1),
    (7421, 10302, 2, 1),
    (7421, 10311, 2, 1),
    (7421, 10310, 2, 1),
    (7421, 10309, 2, 1),
    (7423, 10306, 2, 1),
    (7423, 10308, 2, 1),
    (7423, 10305, 2, 1),
    (7423, 10312, 2, 1),
    (7423, 10313, 2, 1),
    (7423, 10303, 2, 1),
    (7423, 10304, 2, 1),
    (7423, 10307, 2, 1),
    (7423, 10302, 2, 1),
    (7423, 10311, 2, 1),
    (7423, 10310, 2, 1),
    (7423, 10309, 2, 1),
    (7425, 10306, 2, 1),
    (7425, 10308, 2, 1),
    (7425, 10305, 2, 1),
    (7425, 10312, 2, 1),
    (7425, 10313, 2, 1),
    (7425, 10303, 2, 1),
    (7425, 10304, 2, 1),
    (7425, 10307, 2, 1),
    (7425, 10302, 2, 1),
    (7425, 10311, 2, 1),
    (7425, 10310, 2, 1),
    (7425, 10309, 2, 1),
    (7427, 10306, 2, 1),
    (7427, 10308, 2, 1),
    (7427, 10305, 2, 1),
    (7427, 10312, 2, 1),
    (7427, 10313, 2, 1),
    (7427, 10303, 2, 1),
    (7427, 10304, 2, 1),
    (7427, 10307, 2, 1),
    (7427, 10302, 2, 1),
    (7427, 10311, 2, 1),
    (7427, 10310, 2, 1),
    (7427, 10309, 2, 1),
    (7429, 10306, 2, 1),
    (7429, 10308, 2, 1),
    (7429, 10305, 2, 1),
    (7429, 10312, 2, 1),
    (7429, 10313, 2, 1),
    (7429, 10303, 2, 1),
    (7429, 10304, 2, 1),
    (7429, 10307, 2, 1),
    (7429, 10302, 2, 1),
    (7429, 10311, 2, 1),
    (7429, 10310, 2, 1),
    (7429, 10309, 2, 1),
    (7431, 10306, 10, 1),
    (7431, 10308, 10, 1),
    (7431, 10305, 10, 1),
    (7431, 10312, 10, 1),
    (7431, 10313, 10, 1),
    (7431, 10303, 10, 1),
    (7431, 10304, 10, 1),
    (7431, 10307, 10, 1),
    (7431, 10302, 10, 1),
    (7431, 10311, 10, 1),
    (7431, 10310, 10, 1),
    (7431, 10309, 10, 1),
    (7433, 10306, 10, 1),
    (7433, 10308, 10, 1),
    (7433, 10305, 10, 1),
    (7433, 10312, 10, 1),
    (7433, 10313, 10, 1),
    (7433, 10303, 10, 1),
    (7433, 10304, 10, 1),
    (7433, 10307, 10, 1),
    (7433, 10302, 10, 1),
    (7433, 10311, 10, 1),
    (7433, 10310, 10, 1),
    (7433, 10309, 10, 1),
    (7435, 10306, 10, 1),
    (7435, 10308, 10, 1),
    (7435, 10305, 10, 1),
    (7435, 10312, 10, 1),
    (7435, 10313, 10, 1),
    (7435, 10303, 10, 1),
    (7435, 10304, 10, 1),
    (7435, 10307, 10, 1),
    (7435, 10302, 10, 1),
    (7435, 10311, 10, 1),
    (7435, 10310, 10, 1),
    (7435, 10309, 10, 1),
    (7437, 10306, 10, 1),
    (7437, 10308, 10, 1),
    (7437, 10305, 10, 1),
    (7437, 10312, 10, 1),
    (7437, 10313, 10, 1),
    (7437, 10303, 10, 1),
    (7437, 10304, 10, 1),
    (7437, 10307, 10, 1),
    (7437, 10302, 10, 1),
    (7437, 10311, 10, 1),
    (7437, 10310, 10, 1),
    (7437, 10309, 10, 1),
    (7439, 10306, 10, 1),
    (7439, 10308, 10, 1),
    (7439, 10305, 10, 1),
    (7439, 10312, 10, 1),
    (7439, 10313, 10, 1),
    (7439, 10303, 10, 1),
    (7439, 10304, 10, 1),
    (7439, 10307, 10, 1),
    (7439, 10302, 10, 1),
    (7439, 10311, 10, 1),
    (7439, 10310, 10, 1),
    (7439, 10309, 10, 1),
    (7441, 10306, 10, 1),
    (7441, 10308, 10, 1),
    (7441, 10305, 10, 1),
    (7441, 10312, 10, 1),
    (7441, 10313, 10, 1),
    (7441, 10303, 10, 1),
    (7441, 10304, 10, 1),
    (7441, 10307, 10, 1),
    (7441, 10302, 10, 1),
    (7441, 10311, 10, 1),
    (7441, 10310, 10, 1),
    (7441, 10309, 10, 1);
INSERT INTO dialog_answer_rewards (answer_id, position, item_template_id, quantity, kamas) VALUES
    (7395, 0, 798, 2, NULL),
    (7396, 0, 798, 2, NULL),
    (7397, 0, 686, 2, NULL),
    (7398, 0, 686, 2, NULL),
    (7399, 0, 809, 2, NULL),
    (7400, 0, 809, 2, NULL),
    (7401, 0, 683, 2, NULL),
    (7402, 0, 683, 2, NULL),
    (7403, 0, 802, 2, NULL),
    (7404, 0, 802, 2, NULL),
    (7405, 0, 806, 2, NULL),
    (7406, 0, 806, 2, NULL),
    (7407, 0, 800, 1, NULL),
    (7408, 0, 800, 1, NULL),
    (7409, 0, 816, 1, NULL),
    (7410, 0, 816, 1, NULL),
    (7411, 0, 812, 1, NULL),
    (7412, 0, 812, 1, NULL),
    (7413, 0, 796, 1, NULL),
    (7414, 0, 796, 1, NULL),
    (7415, 0, 804, 1, NULL),
    (7416, 0, 804, 1, NULL),
    (7417, 0, 808, 1, NULL),
    (7418, 0, 808, 1, NULL),
    (7419, 0, 799, 1, NULL),
    (7420, 0, 799, 1, NULL),
    (7421, 0, 815, 1, NULL),
    (7422, 0, 815, 1, NULL),
    (7423, 0, 811, 1, NULL),
    (7424, 0, 811, 1, NULL),
    (7425, 0, 795, 1, NULL),
    (7426, 0, 795, 1, NULL),
    (7427, 0, 803, 1, NULL),
    (7428, 0, 803, 1, NULL),
    (7429, 0, 807, 1, NULL),
    (7430, 0, 807, 1, NULL),
    (7431, 0, 801, 1, NULL),
    (7432, 0, 801, 1, NULL),
    (7433, 0, 817, 1, NULL),
    (7434, 0, 817, 1, NULL),
    (7435, 0, 814, 1, NULL),
    (7436, 0, 814, 1, NULL),
    (7437, 0, 797, 1, NULL),
    (7438, 0, 797, 1, NULL),
    (7439, 0, 805, 1, NULL),
    (7440, 0, 805, 1, NULL),
    (7441, 0, 810, 1, NULL),
    (7442, 0, 810, 1, NULL);
INSERT INTO dialog_answer_quests (answer_id, position, action, quest_id, objective_id) VALUES
    (1415, 0, 'START_QUEST', 468, NULL),
    (1485, 0, 'START_QUEST', 461, NULL),
    (1509, 0, 'START_QUEST', 458, NULL),
    (1515, 0, 'START_QUEST', 459, NULL),
    (1520, 0, 'START_QUEST', 463, NULL),
    (1559, 0, 'START_QUEST', 460, NULL),
    (1575, 0, 'START_QUEST', 467, NULL),
    (1581, 0, 'START_QUEST', 465, NULL),
    (2264, 0, 'START_QUEST', 464, NULL),
    (6407, 0, 'START_QUEST', 469, NULL),
    (6429, 0, 'START_QUEST', 466, NULL),
    (6747, 0, 'START_QUEST', 462, NULL),
    (6770, 0, 'START_QUEST', 470, NULL),
    (5378, 1, 'COMPLETE_OBJECTIVE', NULL, 3200);
INSERT INTO dialog_answer_matching_fights (answer_id, monster_id) VALUES
    (1415, 164),
    (1485, 161),
    (1509, 168),
    (1515, 165),
    (1520, 455),
    (1559, 167),
    (1575, 163),
    (1581, 169),
    (2264, 162),
    (6407, 160),
    (6429, 2691),
    (6747, 166);
INSERT INTO npc_currencies (npc_template_id, item_template_id) VALUES
    (433, 10306),
    (434, 10307),
    (435, 10304),
    (436, 10308),
    (437, 10313),
    (438, 10303),
    (439, 10302),
    (440, 10305),
    (441, 10312),
    (442, 10311),
    (443, 10310),
    (672, 10309);
DELETE FROM dialog_answer_conditions WHERE answer_id IN (6772);
INSERT INTO dialog_answer_conditions (answer_id, expression) VALUES
    (6772, 'Qa!470');
DELETE FROM dialog_question_redirects WHERE question_id IN (1758, 1764, 1766, 1767, 1768, 1769, 1770, 1771, 1772, 1773, 1799, 6963);
INSERT INTO dialog_question_redirects (question_id, position, expression, target_question_id) VALUES
    (1758, 0, 'PL<9', 1784),
    (1764, 0, 'PL<9', 1784),
    (1766, 0, 'PL<9', 1784),
    (1767, 0, 'PL<9', 1784),
    (1768, 0, 'PL<9', 1784),
    (1769, 0, 'PL<9', 1784),
    (1770, 0, 'PL<9', 1784),
    (1771, 0, 'PL<9', 1784),
    (1772, 0, 'PL<9', 1784),
    (1773, 0, 'PL<9', 1784),
    (1799, 0, 'PL<9', 1784),
    (6963, 0, 'PL<9', 1784);
DELETE FROM npc_quest_greetings WHERE npc_template_id IN (433, 434, 435, 436, 437, 438, 439, 440, 441, 442, 443, 672);
DELETE FROM npc_quest_greetings WHERE quest_id IN (458, 459, 460, 461, 462, 463, 464, 465, 466, 467, 468, 469, 470);
INSERT INTO npc_quest_greetings (npc_template_id, position, quest_id, situation, question_id, step_id, breed_id, min_level, item_template_id, map_id, finished_quest_id, expression) VALUES
    (433, 0, 469, 'VISITED', 7106, NULL, NULL, NULL, NULL, NULL, 469, NULL),
    (433, 1, 470, 'ONGOING', 7135, 995, NULL, NULL, NULL, NULL, NULL, 'Qo=3196&Qo=3192&Qo=3189&Qo=3199&Qo=3198&Qo=3190&Qo=3193&Qo=3191&Qo=3197&Qo=3195&Qo=3194&Qo=3188'),
    (433, 2, 469, 'FINISHED', 1834, NULL, NULL, NULL, NULL, NULL, NULL, NULL),
    (434, 0, 460, 'VISITED', 7106, NULL, NULL, NULL, NULL, NULL, 460, NULL),
    (434, 1, 470, 'ONGOING', 7135, 995, NULL, NULL, NULL, NULL, NULL, 'Qo=3196&Qo=3192&Qo=3189&Qo=3199&Qo=3198&Qo=3190&Qo=3193&Qo=3191&Qo=3197&Qo=3195&Qo=3194&Qo=3188'),
    (434, 2, 460, 'FINISHED', 1834, NULL, NULL, NULL, NULL, NULL, NULL, NULL),
    (435, 0, 462, 'VISITED', 7106, NULL, NULL, NULL, NULL, NULL, 462, NULL),
    (435, 1, 470, 'ONGOING', 7135, 995, NULL, NULL, NULL, NULL, NULL, 'Qo=3196&Qo=3192&Qo=3189&Qo=3199&Qo=3198&Qo=3190&Qo=3193&Qo=3191&Qo=3197&Qo=3195&Qo=3194&Qo=3188'),
    (435, 2, 462, 'FINISHED', 1834, NULL, NULL, NULL, NULL, NULL, NULL, NULL),
    (436, 0, 461, 'VISITED', 7106, NULL, NULL, NULL, NULL, NULL, 461, NULL),
    (436, 1, 470, 'ONGOING', 7135, 995, NULL, NULL, NULL, NULL, NULL, 'Qo=3196&Qo=3192&Qo=3189&Qo=3199&Qo=3198&Qo=3190&Qo=3193&Qo=3191&Qo=3197&Qo=3195&Qo=3194&Qo=3188'),
    (436, 2, 461, 'FINISHED', 1834, NULL, NULL, NULL, NULL, NULL, NULL, NULL),
    (437, 0, 468, 'VISITED', 7106, NULL, NULL, NULL, NULL, NULL, 468, NULL),
    (437, 1, 470, 'ONGOING', 7135, 995, NULL, NULL, NULL, NULL, NULL, 'Qo=3196&Qo=3192&Qo=3189&Qo=3199&Qo=3198&Qo=3190&Qo=3193&Qo=3191&Qo=3197&Qo=3195&Qo=3194&Qo=3188'),
    (437, 2, 468, 'FINISHED', 1834, NULL, NULL, NULL, NULL, NULL, NULL, NULL),
    (438, 0, 459, 'VISITED', 7106, NULL, NULL, NULL, NULL, NULL, 459, NULL),
    (438, 1, 470, 'ONGOING', 7135, 995, NULL, NULL, NULL, NULL, NULL, 'Qo=3196&Qo=3192&Qo=3189&Qo=3199&Qo=3198&Qo=3190&Qo=3193&Qo=3191&Qo=3197&Qo=3195&Qo=3194&Qo=3188'),
    (438, 2, 459, 'FINISHED', 1834, NULL, NULL, NULL, NULL, NULL, NULL, NULL),
    (439, 0, 458, 'VISITED', 7106, NULL, NULL, NULL, NULL, NULL, 458, NULL),
    (439, 1, 470, 'ONGOING', 7135, 995, NULL, NULL, NULL, NULL, NULL, 'Qo=3196&Qo=3192&Qo=3189&Qo=3199&Qo=3198&Qo=3190&Qo=3193&Qo=3191&Qo=3197&Qo=3195&Qo=3194&Qo=3188'),
    (439, 2, 458, 'FINISHED', 1834, NULL, NULL, NULL, NULL, NULL, NULL, NULL),
    (440, 0, 464, 'VISITED', 7106, NULL, NULL, NULL, NULL, NULL, 464, NULL),
    (440, 1, 470, 'ONGOING', 7135, 995, NULL, NULL, NULL, NULL, NULL, 'Qo=3196&Qo=3192&Qo=3189&Qo=3199&Qo=3198&Qo=3190&Qo=3193&Qo=3191&Qo=3197&Qo=3195&Qo=3194&Qo=3188'),
    (440, 2, 464, 'FINISHED', 1834, NULL, NULL, NULL, NULL, NULL, NULL, NULL),
    (441, 0, 467, 'VISITED', 7106, NULL, NULL, NULL, NULL, NULL, 467, NULL),
    (441, 1, 470, 'ONGOING', 7135, 995, NULL, NULL, NULL, NULL, NULL, 'Qo=3196&Qo=3192&Qo=3189&Qo=3199&Qo=3198&Qo=3190&Qo=3193&Qo=3191&Qo=3197&Qo=3195&Qo=3194&Qo=3188'),
    (441, 2, 467, 'FINISHED', 1834, NULL, NULL, NULL, NULL, NULL, NULL, NULL),
    (442, 0, 465, 'VISITED', 7106, NULL, NULL, NULL, NULL, NULL, 465, NULL),
    (442, 1, 470, 'ONGOING', 7135, 995, NULL, NULL, NULL, NULL, NULL, 'Qo=3196&Qo=3192&Qo=3189&Qo=3199&Qo=3198&Qo=3190&Qo=3193&Qo=3191&Qo=3197&Qo=3195&Qo=3194&Qo=3188'),
    (442, 2, 465, 'FINISHED', 1834, NULL, NULL, NULL, NULL, NULL, NULL, NULL),
    (443, 0, 463, 'VISITED', 7106, NULL, NULL, NULL, NULL, NULL, 463, NULL),
    (443, 1, 470, 'ONGOING', 7135, 995, NULL, NULL, NULL, NULL, NULL, 'Qo=3196&Qo=3192&Qo=3189&Qo=3199&Qo=3198&Qo=3190&Qo=3193&Qo=3191&Qo=3197&Qo=3195&Qo=3194&Qo=3188'),
    (443, 2, 463, 'FINISHED', 1834, NULL, NULL, NULL, NULL, NULL, NULL, NULL),
    (672, 0, 466, 'VISITED', 7106, NULL, NULL, NULL, NULL, NULL, 466, NULL),
    (672, 1, 470, 'ONGOING', 7135, 995, NULL, NULL, NULL, NULL, NULL, 'Qo=3196&Qo=3192&Qo=3189&Qo=3199&Qo=3198&Qo=3190&Qo=3193&Qo=3191&Qo=3197&Qo=3195&Qo=3194&Qo=3188'),
    (672, 2, 466, 'FINISHED', 1834, NULL, NULL, NULL, NULL, NULL, NULL, NULL);
UPDATE quest_objectives SET type = 6, monster_id = 168, quantity = 1 WHERE id = 3147;
UPDATE quest_objectives SET type = 9, npc_template_id = 439 WHERE id = 3148;
UPDATE quest_objectives SET type = 6, monster_id = 165, quantity = 1 WHERE id = 3160;
UPDATE quest_objectives SET type = 9, npc_template_id = 438 WHERE id = 3161;
UPDATE quest_objectives SET type = 6, monster_id = 167, quantity = 1 WHERE id = 3162;
UPDATE quest_objectives SET type = 9, npc_template_id = 434 WHERE id = 3163;
UPDATE quest_objectives SET type = 6, monster_id = 161, quantity = 1 WHERE id = 3164;
UPDATE quest_objectives SET type = 9, npc_template_id = 436 WHERE id = 3165;
UPDATE quest_objectives SET type = 6, monster_id = 166, quantity = 1 WHERE id = 3166;
UPDATE quest_objectives SET type = 9, npc_template_id = 435 WHERE id = 3167;
UPDATE quest_objectives SET type = 6, monster_id = 455, quantity = 1 WHERE id = 3168;
UPDATE quest_objectives SET type = 9, npc_template_id = 443 WHERE id = 3169;
UPDATE quest_objectives SET type = 6, monster_id = 162, quantity = 1 WHERE id = 3170;
UPDATE quest_objectives SET type = 9, npc_template_id = 440 WHERE id = 3171;
UPDATE quest_objectives SET type = 6, monster_id = 169, quantity = 1 WHERE id = 3172;
UPDATE quest_objectives SET type = 9, npc_template_id = 442 WHERE id = 3173;
UPDATE quest_objectives SET type = 6, monster_id = 2691, quantity = 1 WHERE id = 3174;
UPDATE quest_objectives SET type = 9, npc_template_id = 672 WHERE id = 3175;
UPDATE quest_objectives SET type = 6, monster_id = 163, quantity = 1 WHERE id = 3176;
UPDATE quest_objectives SET type = 9, npc_template_id = 441 WHERE id = 3177;
UPDATE quest_objectives SET type = 6, monster_id = 164, quantity = 1 WHERE id = 3178;
UPDATE quest_objectives SET type = 9, npc_template_id = 437 WHERE id = 3179;
UPDATE quest_objectives SET type = 6, monster_id = 160, quantity = 1 WHERE id = 3180;
UPDATE quest_objectives SET type = 9, npc_template_id = 433 WHERE id = 3181;
UPDATE quest_objectives SET type = 6, monster_id = 2691, quantity = 1 WHERE id = 3188;
UPDATE quest_objectives SET type = 6, monster_id = 162, quantity = 1 WHERE id = 3189;
UPDATE quest_objectives SET type = 6, monster_id = 165, quantity = 1 WHERE id = 3190;
UPDATE quest_objectives SET type = 6, monster_id = 167, quantity = 1 WHERE id = 3191;
UPDATE quest_objectives SET type = 6, monster_id = 161, quantity = 1 WHERE id = 3192;
UPDATE quest_objectives SET type = 6, monster_id = 166, quantity = 1 WHERE id = 3193;
UPDATE quest_objectives SET type = 6, monster_id = 455, quantity = 1 WHERE id = 3194;
UPDATE quest_objectives SET type = 6, monster_id = 169, quantity = 1 WHERE id = 3195;
UPDATE quest_objectives SET type = 6, monster_id = 160, quantity = 1 WHERE id = 3196;
UPDATE quest_objectives SET type = 6, monster_id = 168, quantity = 1 WHERE id = 3197;
UPDATE quest_objectives SET type = 6, monster_id = 164, quantity = 1 WHERE id = 3198;
UPDATE quest_objectives SET type = 6, monster_id = 163, quantity = 1 WHERE id = 3199;
INSERT INTO quest_repeats (quest_id, hours) VALUES
    (458, 23),
    (459, 23),
    (460, 23),
    (461, 23),
    (462, 23),
    (463, 23),
    (464, 23),
    (465, 23),
    (466, 23),
    (467, 23),
    (468, 23),
    (469, 23),
    (470, 0);
INSERT INTO quest_step_level_rewards (step_id, min_level, experience, kamas) VALUES
    (979, 1, 1300, 100),
    (979, 20, 8000, 200),
    (979, 40, 18000, 300),
    (979, 60, 30000, 400),
    (979, 80, 45000, 500),
    (979, 100, 60000, 600),
    (979, 120, 85000, 700),
    (979, 140, 130000, 800),
    (979, 160, 170000, 900),
    (979, 180, 185000, 1000),
    (982, 1, 1300, 100),
    (982, 20, 8000, 200),
    (982, 40, 18000, 300),
    (982, 60, 30000, 400),
    (982, 80, 45000, 500),
    (982, 100, 60000, 600),
    (982, 120, 85000, 700),
    (982, 140, 130000, 800),
    (982, 160, 170000, 900),
    (982, 180, 185000, 1000),
    (983, 1, 1300, 100),
    (983, 20, 8000, 200),
    (983, 40, 18000, 300),
    (983, 60, 30000, 400),
    (983, 80, 45000, 500),
    (983, 100, 60000, 600),
    (983, 120, 85000, 700),
    (983, 140, 130000, 800),
    (983, 160, 170000, 900),
    (983, 180, 185000, 1000),
    (984, 1, 1300, 100),
    (984, 20, 8000, 200),
    (984, 40, 18000, 300),
    (984, 60, 30000, 400),
    (984, 80, 45000, 500),
    (984, 100, 60000, 600),
    (984, 120, 85000, 700),
    (984, 140, 130000, 800),
    (984, 160, 170000, 900),
    (984, 180, 185000, 1000),
    (985, 1, 1300, 100),
    (985, 20, 8000, 200),
    (985, 40, 18000, 300),
    (985, 60, 30000, 400),
    (985, 80, 45000, 500),
    (985, 100, 60000, 600),
    (985, 120, 85000, 700),
    (985, 140, 130000, 800),
    (985, 160, 170000, 900),
    (985, 180, 185000, 1000),
    (986, 1, 1300, 100),
    (986, 20, 8000, 200),
    (986, 40, 18000, 300),
    (986, 60, 30000, 400),
    (986, 80, 45000, 500),
    (986, 100, 60000, 600),
    (986, 120, 85000, 700),
    (986, 140, 130000, 800),
    (986, 160, 170000, 900),
    (986, 180, 185000, 1000),
    (987, 1, 1300, 100),
    (987, 20, 8000, 200),
    (987, 40, 18000, 300),
    (987, 60, 30000, 400),
    (987, 80, 45000, 500),
    (987, 100, 60000, 600),
    (987, 120, 85000, 700),
    (987, 140, 130000, 800),
    (987, 160, 170000, 900),
    (987, 180, 185000, 1000),
    (988, 1, 1300, 100),
    (988, 20, 8000, 200),
    (988, 40, 18000, 300),
    (988, 60, 30000, 400),
    (988, 80, 45000, 500),
    (988, 100, 60000, 600),
    (988, 120, 85000, 700),
    (988, 140, 130000, 800),
    (988, 160, 170000, 900),
    (988, 180, 185000, 1000),
    (989, 1, 1300, 100),
    (989, 20, 8000, 200),
    (989, 40, 18000, 300),
    (989, 60, 30000, 400),
    (989, 80, 45000, 500),
    (989, 100, 60000, 600),
    (989, 120, 85000, 700),
    (989, 140, 130000, 800),
    (989, 160, 170000, 900),
    (989, 180, 185000, 1000),
    (990, 1, 1300, 100),
    (990, 20, 8000, 200),
    (990, 40, 18000, 300),
    (990, 60, 30000, 400),
    (990, 80, 45000, 500),
    (990, 100, 60000, 600),
    (990, 120, 85000, 700),
    (990, 140, 130000, 800),
    (990, 160, 170000, 900),
    (990, 180, 185000, 1000),
    (991, 1, 1300, 100),
    (991, 20, 8000, 200),
    (991, 40, 18000, 300),
    (991, 60, 30000, 400),
    (991, 80, 45000, 500),
    (991, 100, 60000, 600),
    (991, 120, 85000, 700),
    (991, 140, 130000, 800),
    (991, 160, 170000, 900),
    (991, 180, 185000, 1000),
    (992, 1, 1300, 100),
    (992, 20, 8000, 200),
    (992, 40, 18000, 300),
    (992, 60, 30000, 400),
    (992, 80, 45000, 500),
    (992, 100, 60000, 600),
    (992, 120, 85000, 700),
    (992, 140, 130000, 800),
    (992, 160, 170000, 900),
    (992, 180, 185000, 1000),
    (995, 1, 3000, 0),
    (995, 20, 25000, 0),
    (995, 40, 50000, 0),
    (995, 60, 75000, 0),
    (995, 80, 125000, 0),
    (995, 100, 300000, 0),
    (995, 120, 300000, 0),
    (995, 140, 500000, 0),
    (995, 160, 750000, 0),
    (995, 180, 1000000, 0);
INSERT INTO quest_step_reward_items (step_id, position, item_template_id, quantity) VALUES
    (979, 0, 10302, 1),
    (982, 0, 10303, 1),
    (983, 0, 10307, 1),
    (984, 0, 10308, 1),
    (985, 0, 10304, 1),
    (986, 0, 10310, 1),
    (987, 0, 10305, 1),
    (988, 0, 10311, 1),
    (989, 0, 10309, 1),
    (990, 0, 10312, 1),
    (991, 0, 10313, 1),
    (992, 0, 10306, 1);
UPDATE monster_grades SET level = 20, life = 320, action_points = 6, movement_points = 3, initiative = 320, experience = 1000, strength = 80, wisdom = 80, intelligence = 80, chance = 80, agility = 80, resist_neutral = 2, resist_earth = 2, resist_fire = 2, resist_water = 2, resist_air = 2, dodge_action_points = 14, dodge_movement_points = 14, damage = 0, damage_percent = 0, heals = 0 WHERE monster_id = 160 AND grade = 1;
UPDATE monster_grades SET level = 40, life = 640, action_points = 6, movement_points = 3, initiative = 640, experience = 3500, strength = 160, wisdom = 160, intelligence = 160, chance = 160, agility = 160, resist_neutral = 4, resist_earth = 4, resist_fire = 4, resist_water = 4, resist_air = 4, dodge_action_points = 29, dodge_movement_points = 29, damage = 0, damage_percent = 0, heals = 0 WHERE monster_id = 160 AND grade = 2;
UPDATE monster_grades SET level = 60, life = 960, action_points = 7, movement_points = 4, initiative = 960, experience = 10000, strength = 240, wisdom = 240, intelligence = 240, chance = 240, agility = 240, resist_neutral = 6, resist_earth = 6, resist_fire = 6, resist_water = 6, resist_air = 6, dodge_action_points = 43, dodge_movement_points = 43, damage = 0, damage_percent = 0, heals = 0 WHERE monster_id = 160 AND grade = 3;
UPDATE monster_grades SET level = 80, life = 1280, action_points = 7, movement_points = 4, initiative = 1280, experience = 20000, strength = 320, wisdom = 320, intelligence = 320, chance = 320, agility = 320, resist_neutral = 8, resist_earth = 8, resist_fire = 8, resist_water = 8, resist_air = 8, dodge_action_points = 58, dodge_movement_points = 58, damage = 0, damage_percent = 0, heals = 0 WHERE monster_id = 160 AND grade = 4;
UPDATE monster_grades SET level = 100, life = 1600, action_points = 9, movement_points = 4, initiative = 1600, experience = 27500, strength = 400, wisdom = 400, intelligence = 400, chance = 400, agility = 400, resist_neutral = 10, resist_earth = 10, resist_fire = 10, resist_water = 10, resist_air = 10, dodge_action_points = 72, dodge_movement_points = 72, damage = 0, damage_percent = 0, heals = 0 WHERE monster_id = 160 AND grade = 5;
UPDATE monster_grades SET level = 120, life = 1920, action_points = 9, movement_points = 5, initiative = 1920, experience = 32500, strength = 480, wisdom = 480, intelligence = 480, chance = 480, agility = 480, resist_neutral = 12, resist_earth = 12, resist_fire = 12, resist_water = 12, resist_air = 12, dodge_action_points = 87, dodge_movement_points = 87, damage = 0, damage_percent = 0, heals = 0 WHERE monster_id = 160 AND grade = 6;
INSERT INTO monster_grades (monster_id, grade, level, life, action_points, movement_points, initiative, experience, strength, wisdom, intelligence, chance, agility, resist_neutral, resist_earth, resist_fire, resist_water, resist_air, dodge_action_points, dodge_movement_points, damage, damage_percent, heals) VALUES
    (160, 7, 140, 2240, 10, 5, 2240, 42500, 560, 560, 560, 560, 560, 14, 14, 14, 14, 14, 101, 101, 0, 0, 0);
INSERT INTO monster_grade_spells (monster_id, grade, position, spell_id, spell_level)
SELECT monster_id, 7, position, spell_id, spell_level FROM monster_grade_spells WHERE monster_id = 160 AND grade = 6;
INSERT INTO monster_grades (monster_id, grade, level, life, action_points, movement_points, initiative, experience, strength, wisdom, intelligence, chance, agility, resist_neutral, resist_earth, resist_fire, resist_water, resist_air, dodge_action_points, dodge_movement_points, damage, damage_percent, heals) VALUES
    (160, 8, 160, 2560, 10, 5, 2560, 50000, 640, 640, 640, 640, 640, 16, 16, 16, 16, 16, 116, 116, 0, 0, 0);
INSERT INTO monster_grade_spells (monster_id, grade, position, spell_id, spell_level)
SELECT monster_id, 8, position, spell_id, spell_level FROM monster_grade_spells WHERE monster_id = 160 AND grade = 6;
INSERT INTO monster_grades (monster_id, grade, level, life, action_points, movement_points, initiative, experience, strength, wisdom, intelligence, chance, agility, resist_neutral, resist_earth, resist_fire, resist_water, resist_air, dodge_action_points, dodge_movement_points, damage, damage_percent, heals) VALUES
    (160, 9, 180, 2880, 10, 5, 2880, 55000, 720, 720, 720, 720, 720, 18, 18, 18, 18, 18, 130, 130, 0, 0, 0);
INSERT INTO monster_grade_spells (monster_id, grade, position, spell_id, spell_level)
SELECT monster_id, 9, position, spell_id, spell_level FROM monster_grade_spells WHERE monster_id = 160 AND grade = 6;
INSERT INTO monster_grades (monster_id, grade, level, life, action_points, movement_points, initiative, experience, strength, wisdom, intelligence, chance, agility, resist_neutral, resist_earth, resist_fire, resist_water, resist_air, dodge_action_points, dodge_movement_points, damage, damage_percent, heals) VALUES
    (160, 10, 200, 3200, 12, 5, 3200, 67500, 800, 800, 800, 800, 800, 20, 20, 20, 20, 20, 145, 145, 0, 0, 0);
INSERT INTO monster_grade_spells (monster_id, grade, position, spell_id, spell_level)
SELECT monster_id, 10, position, spell_id, spell_level FROM monster_grade_spells WHERE monster_id = 160 AND grade = 6;
UPDATE monster_grades SET level = 20, life = 320, action_points = 6, movement_points = 3, initiative = 320, experience = 1000, strength = 80, wisdom = 80, intelligence = 80, chance = 80, agility = 80, resist_neutral = 2, resist_earth = 2, resist_fire = 2, resist_water = 2, resist_air = 2, dodge_action_points = 14, dodge_movement_points = 14, damage = 0, damage_percent = 0, heals = 0 WHERE monster_id = 161 AND grade = 1;
UPDATE monster_grades SET level = 40, life = 640, action_points = 6, movement_points = 3, initiative = 640, experience = 3500, strength = 160, wisdom = 160, intelligence = 160, chance = 160, agility = 160, resist_neutral = 4, resist_earth = 4, resist_fire = 4, resist_water = 4, resist_air = 4, dodge_action_points = 29, dodge_movement_points = 29, damage = 0, damage_percent = 0, heals = 0 WHERE monster_id = 161 AND grade = 2;
UPDATE monster_grades SET level = 60, life = 960, action_points = 7, movement_points = 4, initiative = 960, experience = 10000, strength = 240, wisdom = 240, intelligence = 240, chance = 240, agility = 240, resist_neutral = 6, resist_earth = 6, resist_fire = 6, resist_water = 6, resist_air = 6, dodge_action_points = 43, dodge_movement_points = 43, damage = 0, damage_percent = 0, heals = 0 WHERE monster_id = 161 AND grade = 3;
UPDATE monster_grades SET level = 80, life = 1280, action_points = 7, movement_points = 4, initiative = 1280, experience = 20000, strength = 320, wisdom = 320, intelligence = 320, chance = 320, agility = 320, resist_neutral = 8, resist_earth = 8, resist_fire = 8, resist_water = 8, resist_air = 8, dodge_action_points = 58, dodge_movement_points = 58, damage = 0, damage_percent = 0, heals = 0 WHERE monster_id = 161 AND grade = 4;
UPDATE monster_grades SET level = 100, life = 1600, action_points = 9, movement_points = 4, initiative = 1600, experience = 27500, strength = 400, wisdom = 400, intelligence = 400, chance = 400, agility = 400, resist_neutral = 10, resist_earth = 10, resist_fire = 10, resist_water = 10, resist_air = 10, dodge_action_points = 72, dodge_movement_points = 72, damage = 0, damage_percent = 0, heals = 0 WHERE monster_id = 161 AND grade = 5;
UPDATE monster_grades SET level = 120, life = 1920, action_points = 9, movement_points = 5, initiative = 1920, experience = 32500, strength = 480, wisdom = 480, intelligence = 480, chance = 480, agility = 480, resist_neutral = 12, resist_earth = 12, resist_fire = 12, resist_water = 12, resist_air = 12, dodge_action_points = 87, dodge_movement_points = 87, damage = 0, damage_percent = 0, heals = 0 WHERE monster_id = 161 AND grade = 6;
INSERT INTO monster_grades (monster_id, grade, level, life, action_points, movement_points, initiative, experience, strength, wisdom, intelligence, chance, agility, resist_neutral, resist_earth, resist_fire, resist_water, resist_air, dodge_action_points, dodge_movement_points, damage, damage_percent, heals) VALUES
    (161, 7, 140, 2240, 10, 5, 2240, 42500, 560, 560, 560, 560, 560, 14, 14, 14, 14, 14, 101, 101, 0, 0, 0);
INSERT INTO monster_grade_spells (monster_id, grade, position, spell_id, spell_level)
SELECT monster_id, 7, position, spell_id, spell_level FROM monster_grade_spells WHERE monster_id = 161 AND grade = 6;
INSERT INTO monster_grades (monster_id, grade, level, life, action_points, movement_points, initiative, experience, strength, wisdom, intelligence, chance, agility, resist_neutral, resist_earth, resist_fire, resist_water, resist_air, dodge_action_points, dodge_movement_points, damage, damage_percent, heals) VALUES
    (161, 8, 160, 2560, 10, 5, 2560, 50000, 640, 640, 640, 640, 640, 16, 16, 16, 16, 16, 116, 116, 0, 0, 0);
INSERT INTO monster_grade_spells (monster_id, grade, position, spell_id, spell_level)
SELECT monster_id, 8, position, spell_id, spell_level FROM monster_grade_spells WHERE monster_id = 161 AND grade = 6;
INSERT INTO monster_grades (monster_id, grade, level, life, action_points, movement_points, initiative, experience, strength, wisdom, intelligence, chance, agility, resist_neutral, resist_earth, resist_fire, resist_water, resist_air, dodge_action_points, dodge_movement_points, damage, damage_percent, heals) VALUES
    (161, 9, 180, 2880, 10, 5, 2880, 55000, 720, 720, 720, 720, 720, 18, 18, 18, 18, 18, 130, 130, 0, 0, 0);
INSERT INTO monster_grade_spells (monster_id, grade, position, spell_id, spell_level)
SELECT monster_id, 9, position, spell_id, spell_level FROM monster_grade_spells WHERE monster_id = 161 AND grade = 6;
INSERT INTO monster_grades (monster_id, grade, level, life, action_points, movement_points, initiative, experience, strength, wisdom, intelligence, chance, agility, resist_neutral, resist_earth, resist_fire, resist_water, resist_air, dodge_action_points, dodge_movement_points, damage, damage_percent, heals) VALUES
    (161, 10, 200, 3200, 12, 5, 3200, 67500, 800, 800, 800, 800, 800, 20, 20, 20, 20, 20, 145, 145, 0, 0, 0);
INSERT INTO monster_grade_spells (monster_id, grade, position, spell_id, spell_level)
SELECT monster_id, 10, position, spell_id, spell_level FROM monster_grade_spells WHERE monster_id = 161 AND grade = 6;
UPDATE monster_grades SET level = 20, life = 320, action_points = 6, movement_points = 3, initiative = 320, experience = 1000, strength = 80, wisdom = 80, intelligence = 80, chance = 80, agility = 80, resist_neutral = 2, resist_earth = 2, resist_fire = 2, resist_water = 2, resist_air = 2, dodge_action_points = 14, dodge_movement_points = 14, damage = 0, damage_percent = 0, heals = 0 WHERE monster_id = 162 AND grade = 1;
UPDATE monster_grades SET level = 40, life = 640, action_points = 6, movement_points = 3, initiative = 640, experience = 3500, strength = 160, wisdom = 160, intelligence = 160, chance = 160, agility = 160, resist_neutral = 4, resist_earth = 4, resist_fire = 4, resist_water = 4, resist_air = 4, dodge_action_points = 29, dodge_movement_points = 29, damage = 0, damage_percent = 0, heals = 0 WHERE monster_id = 162 AND grade = 2;
UPDATE monster_grades SET level = 60, life = 960, action_points = 7, movement_points = 4, initiative = 960, experience = 10000, strength = 240, wisdom = 240, intelligence = 240, chance = 240, agility = 240, resist_neutral = 6, resist_earth = 6, resist_fire = 6, resist_water = 6, resist_air = 6, dodge_action_points = 43, dodge_movement_points = 43, damage = 0, damage_percent = 0, heals = 0 WHERE monster_id = 162 AND grade = 3;
UPDATE monster_grades SET level = 80, life = 1280, action_points = 7, movement_points = 4, initiative = 1280, experience = 20000, strength = 320, wisdom = 320, intelligence = 320, chance = 320, agility = 320, resist_neutral = 8, resist_earth = 8, resist_fire = 8, resist_water = 8, resist_air = 8, dodge_action_points = 58, dodge_movement_points = 58, damage = 0, damage_percent = 0, heals = 0 WHERE monster_id = 162 AND grade = 4;
UPDATE monster_grades SET level = 100, life = 1600, action_points = 9, movement_points = 4, initiative = 1600, experience = 27500, strength = 400, wisdom = 400, intelligence = 400, chance = 400, agility = 400, resist_neutral = 10, resist_earth = 10, resist_fire = 10, resist_water = 10, resist_air = 10, dodge_action_points = 72, dodge_movement_points = 72, damage = 0, damage_percent = 0, heals = 0 WHERE monster_id = 162 AND grade = 5;
UPDATE monster_grades SET level = 120, life = 1920, action_points = 9, movement_points = 5, initiative = 1920, experience = 32500, strength = 480, wisdom = 480, intelligence = 480, chance = 480, agility = 480, resist_neutral = 12, resist_earth = 12, resist_fire = 12, resist_water = 12, resist_air = 12, dodge_action_points = 87, dodge_movement_points = 87, damage = 0, damage_percent = 0, heals = 0 WHERE monster_id = 162 AND grade = 6;
INSERT INTO monster_grades (monster_id, grade, level, life, action_points, movement_points, initiative, experience, strength, wisdom, intelligence, chance, agility, resist_neutral, resist_earth, resist_fire, resist_water, resist_air, dodge_action_points, dodge_movement_points, damage, damage_percent, heals) VALUES
    (162, 7, 140, 2240, 10, 5, 2240, 42500, 560, 560, 560, 560, 560, 14, 14, 14, 14, 14, 101, 101, 0, 0, 0);
INSERT INTO monster_grade_spells (monster_id, grade, position, spell_id, spell_level)
SELECT monster_id, 7, position, spell_id, spell_level FROM monster_grade_spells WHERE monster_id = 162 AND grade = 6;
INSERT INTO monster_grades (monster_id, grade, level, life, action_points, movement_points, initiative, experience, strength, wisdom, intelligence, chance, agility, resist_neutral, resist_earth, resist_fire, resist_water, resist_air, dodge_action_points, dodge_movement_points, damage, damage_percent, heals) VALUES
    (162, 8, 160, 2560, 10, 5, 2560, 50000, 640, 640, 640, 640, 640, 16, 16, 16, 16, 16, 116, 116, 0, 0, 0);
INSERT INTO monster_grade_spells (monster_id, grade, position, spell_id, spell_level)
SELECT monster_id, 8, position, spell_id, spell_level FROM monster_grade_spells WHERE monster_id = 162 AND grade = 6;
INSERT INTO monster_grades (monster_id, grade, level, life, action_points, movement_points, initiative, experience, strength, wisdom, intelligence, chance, agility, resist_neutral, resist_earth, resist_fire, resist_water, resist_air, dodge_action_points, dodge_movement_points, damage, damage_percent, heals) VALUES
    (162, 9, 180, 2880, 10, 5, 2880, 55000, 720, 720, 720, 720, 720, 18, 18, 18, 18, 18, 130, 130, 0, 0, 0);
INSERT INTO monster_grade_spells (monster_id, grade, position, spell_id, spell_level)
SELECT monster_id, 9, position, spell_id, spell_level FROM monster_grade_spells WHERE monster_id = 162 AND grade = 6;
INSERT INTO monster_grades (monster_id, grade, level, life, action_points, movement_points, initiative, experience, strength, wisdom, intelligence, chance, agility, resist_neutral, resist_earth, resist_fire, resist_water, resist_air, dodge_action_points, dodge_movement_points, damage, damage_percent, heals) VALUES
    (162, 10, 200, 3200, 12, 5, 3200, 67500, 800, 800, 800, 800, 800, 20, 20, 20, 20, 20, 145, 145, 0, 0, 0);
INSERT INTO monster_grade_spells (monster_id, grade, position, spell_id, spell_level)
SELECT monster_id, 10, position, spell_id, spell_level FROM monster_grade_spells WHERE monster_id = 162 AND grade = 6;
UPDATE monster_grades SET level = 20, life = 320, action_points = 6, movement_points = 3, initiative = 320, experience = 1000, strength = 80, wisdom = 80, intelligence = 80, chance = 80, agility = 80, resist_neutral = 2, resist_earth = 2, resist_fire = 2, resist_water = 2, resist_air = 2, dodge_action_points = 14, dodge_movement_points = 14, damage = 0, damage_percent = 0, heals = 0 WHERE monster_id = 163 AND grade = 1;
UPDATE monster_grades SET level = 40, life = 640, action_points = 6, movement_points = 3, initiative = 640, experience = 3500, strength = 160, wisdom = 160, intelligence = 160, chance = 160, agility = 160, resist_neutral = 4, resist_earth = 4, resist_fire = 4, resist_water = 4, resist_air = 4, dodge_action_points = 29, dodge_movement_points = 29, damage = 0, damage_percent = 0, heals = 0 WHERE monster_id = 163 AND grade = 2;
UPDATE monster_grades SET level = 60, life = 960, action_points = 7, movement_points = 4, initiative = 960, experience = 10000, strength = 240, wisdom = 240, intelligence = 240, chance = 240, agility = 240, resist_neutral = 6, resist_earth = 6, resist_fire = 6, resist_water = 6, resist_air = 6, dodge_action_points = 43, dodge_movement_points = 43, damage = 0, damage_percent = 0, heals = 0 WHERE monster_id = 163 AND grade = 3;
UPDATE monster_grades SET level = 80, life = 1280, action_points = 7, movement_points = 4, initiative = 1280, experience = 20000, strength = 320, wisdom = 320, intelligence = 320, chance = 320, agility = 320, resist_neutral = 8, resist_earth = 8, resist_fire = 8, resist_water = 8, resist_air = 8, dodge_action_points = 58, dodge_movement_points = 58, damage = 0, damage_percent = 0, heals = 0 WHERE monster_id = 163 AND grade = 4;
UPDATE monster_grades SET level = 100, life = 1600, action_points = 9, movement_points = 4, initiative = 1600, experience = 27500, strength = 400, wisdom = 400, intelligence = 400, chance = 400, agility = 400, resist_neutral = 10, resist_earth = 10, resist_fire = 10, resist_water = 10, resist_air = 10, dodge_action_points = 72, dodge_movement_points = 72, damage = 0, damage_percent = 0, heals = 0 WHERE monster_id = 163 AND grade = 5;
UPDATE monster_grades SET level = 120, life = 1920, action_points = 9, movement_points = 5, initiative = 1920, experience = 32500, strength = 480, wisdom = 480, intelligence = 480, chance = 480, agility = 480, resist_neutral = 12, resist_earth = 12, resist_fire = 12, resist_water = 12, resist_air = 12, dodge_action_points = 87, dodge_movement_points = 87, damage = 0, damage_percent = 0, heals = 0 WHERE monster_id = 163 AND grade = 6;
INSERT INTO monster_grades (monster_id, grade, level, life, action_points, movement_points, initiative, experience, strength, wisdom, intelligence, chance, agility, resist_neutral, resist_earth, resist_fire, resist_water, resist_air, dodge_action_points, dodge_movement_points, damage, damage_percent, heals) VALUES
    (163, 7, 140, 2240, 10, 5, 2240, 42500, 560, 560, 560, 560, 560, 14, 14, 14, 14, 14, 101, 101, 0, 0, 0);
INSERT INTO monster_grade_spells (monster_id, grade, position, spell_id, spell_level)
SELECT monster_id, 7, position, spell_id, spell_level FROM monster_grade_spells WHERE monster_id = 163 AND grade = 6;
INSERT INTO monster_grades (monster_id, grade, level, life, action_points, movement_points, initiative, experience, strength, wisdom, intelligence, chance, agility, resist_neutral, resist_earth, resist_fire, resist_water, resist_air, dodge_action_points, dodge_movement_points, damage, damage_percent, heals) VALUES
    (163, 8, 160, 2560, 10, 5, 2560, 50000, 640, 640, 640, 640, 640, 16, 16, 16, 16, 16, 116, 116, 0, 0, 0);
INSERT INTO monster_grade_spells (monster_id, grade, position, spell_id, spell_level)
SELECT monster_id, 8, position, spell_id, spell_level FROM monster_grade_spells WHERE monster_id = 163 AND grade = 6;
INSERT INTO monster_grades (monster_id, grade, level, life, action_points, movement_points, initiative, experience, strength, wisdom, intelligence, chance, agility, resist_neutral, resist_earth, resist_fire, resist_water, resist_air, dodge_action_points, dodge_movement_points, damage, damage_percent, heals) VALUES
    (163, 9, 180, 2880, 10, 5, 2880, 55000, 720, 720, 720, 720, 720, 18, 18, 18, 18, 18, 130, 130, 0, 0, 0);
INSERT INTO monster_grade_spells (monster_id, grade, position, spell_id, spell_level)
SELECT monster_id, 9, position, spell_id, spell_level FROM monster_grade_spells WHERE monster_id = 163 AND grade = 6;
INSERT INTO monster_grades (monster_id, grade, level, life, action_points, movement_points, initiative, experience, strength, wisdom, intelligence, chance, agility, resist_neutral, resist_earth, resist_fire, resist_water, resist_air, dodge_action_points, dodge_movement_points, damage, damage_percent, heals) VALUES
    (163, 10, 200, 3200, 12, 5, 3200, 67500, 800, 800, 800, 800, 800, 20, 20, 20, 20, 20, 145, 145, 0, 0, 0);
INSERT INTO monster_grade_spells (monster_id, grade, position, spell_id, spell_level)
SELECT monster_id, 10, position, spell_id, spell_level FROM monster_grade_spells WHERE monster_id = 163 AND grade = 6;
UPDATE monster_grades SET level = 20, life = 320, action_points = 6, movement_points = 3, initiative = 320, experience = 1000, strength = 80, wisdom = 80, intelligence = 80, chance = 80, agility = 80, resist_neutral = 2, resist_earth = 2, resist_fire = 2, resist_water = 2, resist_air = 2, dodge_action_points = 14, dodge_movement_points = 14, damage = 0, damage_percent = 0, heals = 0 WHERE monster_id = 164 AND grade = 1;
UPDATE monster_grades SET level = 40, life = 640, action_points = 6, movement_points = 3, initiative = 640, experience = 3500, strength = 160, wisdom = 160, intelligence = 160, chance = 160, agility = 160, resist_neutral = 4, resist_earth = 4, resist_fire = 4, resist_water = 4, resist_air = 4, dodge_action_points = 29, dodge_movement_points = 29, damage = 0, damage_percent = 0, heals = 0 WHERE monster_id = 164 AND grade = 2;
UPDATE monster_grades SET level = 60, life = 960, action_points = 7, movement_points = 4, initiative = 960, experience = 10000, strength = 240, wisdom = 240, intelligence = 240, chance = 240, agility = 240, resist_neutral = 6, resist_earth = 6, resist_fire = 6, resist_water = 6, resist_air = 6, dodge_action_points = 43, dodge_movement_points = 43, damage = 0, damage_percent = 0, heals = 0 WHERE monster_id = 164 AND grade = 3;
UPDATE monster_grades SET level = 80, life = 1280, action_points = 7, movement_points = 4, initiative = 1280, experience = 20000, strength = 320, wisdom = 320, intelligence = 320, chance = 320, agility = 320, resist_neutral = 8, resist_earth = 8, resist_fire = 8, resist_water = 8, resist_air = 8, dodge_action_points = 58, dodge_movement_points = 58, damage = 0, damage_percent = 0, heals = 0 WHERE monster_id = 164 AND grade = 4;
UPDATE monster_grades SET level = 100, life = 1600, action_points = 9, movement_points = 4, initiative = 1600, experience = 27500, strength = 400, wisdom = 400, intelligence = 400, chance = 400, agility = 400, resist_neutral = 10, resist_earth = 10, resist_fire = 10, resist_water = 10, resist_air = 10, dodge_action_points = 72, dodge_movement_points = 72, damage = 0, damage_percent = 0, heals = 0 WHERE monster_id = 164 AND grade = 5;
UPDATE monster_grades SET level = 120, life = 1920, action_points = 9, movement_points = 5, initiative = 1920, experience = 32500, strength = 480, wisdom = 480, intelligence = 480, chance = 480, agility = 480, resist_neutral = 12, resist_earth = 12, resist_fire = 12, resist_water = 12, resist_air = 12, dodge_action_points = 87, dodge_movement_points = 87, damage = 0, damage_percent = 0, heals = 0 WHERE monster_id = 164 AND grade = 6;
INSERT INTO monster_grades (monster_id, grade, level, life, action_points, movement_points, initiative, experience, strength, wisdom, intelligence, chance, agility, resist_neutral, resist_earth, resist_fire, resist_water, resist_air, dodge_action_points, dodge_movement_points, damage, damage_percent, heals) VALUES
    (164, 7, 140, 2240, 10, 5, 2240, 42500, 560, 560, 560, 560, 560, 14, 14, 14, 14, 14, 101, 101, 0, 0, 0);
INSERT INTO monster_grade_spells (monster_id, grade, position, spell_id, spell_level)
SELECT monster_id, 7, position, spell_id, spell_level FROM monster_grade_spells WHERE monster_id = 164 AND grade = 6;
INSERT INTO monster_grades (monster_id, grade, level, life, action_points, movement_points, initiative, experience, strength, wisdom, intelligence, chance, agility, resist_neutral, resist_earth, resist_fire, resist_water, resist_air, dodge_action_points, dodge_movement_points, damage, damage_percent, heals) VALUES
    (164, 8, 160, 2560, 10, 5, 2560, 50000, 640, 640, 640, 640, 640, 16, 16, 16, 16, 16, 116, 116, 0, 0, 0);
INSERT INTO monster_grade_spells (monster_id, grade, position, spell_id, spell_level)
SELECT monster_id, 8, position, spell_id, spell_level FROM monster_grade_spells WHERE monster_id = 164 AND grade = 6;
INSERT INTO monster_grades (monster_id, grade, level, life, action_points, movement_points, initiative, experience, strength, wisdom, intelligence, chance, agility, resist_neutral, resist_earth, resist_fire, resist_water, resist_air, dodge_action_points, dodge_movement_points, damage, damage_percent, heals) VALUES
    (164, 9, 180, 2880, 10, 5, 2880, 55000, 720, 720, 720, 720, 720, 18, 18, 18, 18, 18, 130, 130, 0, 0, 0);
INSERT INTO monster_grade_spells (monster_id, grade, position, spell_id, spell_level)
SELECT monster_id, 9, position, spell_id, spell_level FROM monster_grade_spells WHERE monster_id = 164 AND grade = 6;
INSERT INTO monster_grades (monster_id, grade, level, life, action_points, movement_points, initiative, experience, strength, wisdom, intelligence, chance, agility, resist_neutral, resist_earth, resist_fire, resist_water, resist_air, dodge_action_points, dodge_movement_points, damage, damage_percent, heals) VALUES
    (164, 10, 200, 3200, 12, 5, 3200, 67500, 800, 800, 800, 800, 800, 20, 20, 20, 20, 20, 145, 145, 0, 0, 0);
INSERT INTO monster_grade_spells (monster_id, grade, position, spell_id, spell_level)
SELECT monster_id, 10, position, spell_id, spell_level FROM monster_grade_spells WHERE monster_id = 164 AND grade = 6;
UPDATE monster_grades SET level = 20, life = 320, action_points = 6, movement_points = 3, initiative = 320, experience = 1000, strength = 80, wisdom = 80, intelligence = 80, chance = 80, agility = 80, resist_neutral = 2, resist_earth = 2, resist_fire = 2, resist_water = 2, resist_air = 2, dodge_action_points = 14, dodge_movement_points = 14, damage = 0, damage_percent = 0, heals = 0 WHERE monster_id = 165 AND grade = 1;
UPDATE monster_grades SET level = 40, life = 640, action_points = 6, movement_points = 3, initiative = 640, experience = 3500, strength = 160, wisdom = 160, intelligence = 160, chance = 160, agility = 160, resist_neutral = 4, resist_earth = 4, resist_fire = 4, resist_water = 4, resist_air = 4, dodge_action_points = 29, dodge_movement_points = 29, damage = 0, damage_percent = 0, heals = 0 WHERE monster_id = 165 AND grade = 2;
UPDATE monster_grades SET level = 60, life = 960, action_points = 7, movement_points = 4, initiative = 960, experience = 10000, strength = 240, wisdom = 240, intelligence = 240, chance = 240, agility = 240, resist_neutral = 6, resist_earth = 6, resist_fire = 6, resist_water = 6, resist_air = 6, dodge_action_points = 43, dodge_movement_points = 43, damage = 0, damage_percent = 0, heals = 0 WHERE monster_id = 165 AND grade = 3;
UPDATE monster_grades SET level = 80, life = 1280, action_points = 7, movement_points = 4, initiative = 1280, experience = 20000, strength = 320, wisdom = 320, intelligence = 320, chance = 320, agility = 320, resist_neutral = 8, resist_earth = 8, resist_fire = 8, resist_water = 8, resist_air = 8, dodge_action_points = 58, dodge_movement_points = 58, damage = 0, damage_percent = 0, heals = 0 WHERE monster_id = 165 AND grade = 4;
UPDATE monster_grades SET level = 100, life = 1600, action_points = 9, movement_points = 4, initiative = 1600, experience = 27500, strength = 400, wisdom = 400, intelligence = 400, chance = 400, agility = 400, resist_neutral = 10, resist_earth = 10, resist_fire = 10, resist_water = 10, resist_air = 10, dodge_action_points = 72, dodge_movement_points = 72, damage = 0, damage_percent = 0, heals = 0 WHERE monster_id = 165 AND grade = 5;
UPDATE monster_grades SET level = 120, life = 1920, action_points = 9, movement_points = 5, initiative = 1920, experience = 32500, strength = 480, wisdom = 480, intelligence = 480, chance = 480, agility = 480, resist_neutral = 12, resist_earth = 12, resist_fire = 12, resist_water = 12, resist_air = 12, dodge_action_points = 87, dodge_movement_points = 87, damage = 0, damage_percent = 0, heals = 0 WHERE monster_id = 165 AND grade = 6;
INSERT INTO monster_grades (monster_id, grade, level, life, action_points, movement_points, initiative, experience, strength, wisdom, intelligence, chance, agility, resist_neutral, resist_earth, resist_fire, resist_water, resist_air, dodge_action_points, dodge_movement_points, damage, damage_percent, heals) VALUES
    (165, 7, 140, 2240, 10, 5, 2240, 42500, 560, 560, 560, 560, 560, 14, 14, 14, 14, 14, 101, 101, 0, 0, 0);
INSERT INTO monster_grade_spells (monster_id, grade, position, spell_id, spell_level)
SELECT monster_id, 7, position, spell_id, spell_level FROM monster_grade_spells WHERE monster_id = 165 AND grade = 6;
INSERT INTO monster_grades (monster_id, grade, level, life, action_points, movement_points, initiative, experience, strength, wisdom, intelligence, chance, agility, resist_neutral, resist_earth, resist_fire, resist_water, resist_air, dodge_action_points, dodge_movement_points, damage, damage_percent, heals) VALUES
    (165, 8, 160, 2560, 10, 5, 2560, 50000, 640, 640, 640, 640, 640, 16, 16, 16, 16, 16, 116, 116, 0, 0, 0);
INSERT INTO monster_grade_spells (monster_id, grade, position, spell_id, spell_level)
SELECT monster_id, 8, position, spell_id, spell_level FROM monster_grade_spells WHERE monster_id = 165 AND grade = 6;
INSERT INTO monster_grades (monster_id, grade, level, life, action_points, movement_points, initiative, experience, strength, wisdom, intelligence, chance, agility, resist_neutral, resist_earth, resist_fire, resist_water, resist_air, dodge_action_points, dodge_movement_points, damage, damage_percent, heals) VALUES
    (165, 9, 180, 2880, 10, 5, 2880, 55000, 720, 720, 720, 720, 720, 18, 18, 18, 18, 18, 130, 130, 0, 0, 0);
INSERT INTO monster_grade_spells (monster_id, grade, position, spell_id, spell_level)
SELECT monster_id, 9, position, spell_id, spell_level FROM monster_grade_spells WHERE monster_id = 165 AND grade = 6;
INSERT INTO monster_grades (monster_id, grade, level, life, action_points, movement_points, initiative, experience, strength, wisdom, intelligence, chance, agility, resist_neutral, resist_earth, resist_fire, resist_water, resist_air, dodge_action_points, dodge_movement_points, damage, damage_percent, heals) VALUES
    (165, 10, 200, 3200, 12, 5, 3200, 67500, 800, 800, 800, 800, 800, 20, 20, 20, 20, 20, 145, 145, 0, 0, 0);
INSERT INTO monster_grade_spells (monster_id, grade, position, spell_id, spell_level)
SELECT monster_id, 10, position, spell_id, spell_level FROM monster_grade_spells WHERE monster_id = 165 AND grade = 6;
UPDATE monster_grades SET level = 20, life = 320, action_points = 6, movement_points = 3, initiative = 320, experience = 1000, strength = 80, wisdom = 80, intelligence = 80, chance = 80, agility = 80, resist_neutral = 2, resist_earth = 2, resist_fire = 2, resist_water = 2, resist_air = 2, dodge_action_points = 14, dodge_movement_points = 14, damage = 0, damage_percent = 0, heals = 0 WHERE monster_id = 166 AND grade = 1;
UPDATE monster_grades SET level = 40, life = 640, action_points = 6, movement_points = 3, initiative = 640, experience = 3500, strength = 160, wisdom = 160, intelligence = 160, chance = 160, agility = 160, resist_neutral = 4, resist_earth = 4, resist_fire = 4, resist_water = 4, resist_air = 4, dodge_action_points = 29, dodge_movement_points = 29, damage = 0, damage_percent = 0, heals = 0 WHERE monster_id = 166 AND grade = 2;
UPDATE monster_grades SET level = 60, life = 960, action_points = 7, movement_points = 4, initiative = 960, experience = 10000, strength = 240, wisdom = 240, intelligence = 240, chance = 240, agility = 240, resist_neutral = 6, resist_earth = 6, resist_fire = 6, resist_water = 6, resist_air = 6, dodge_action_points = 43, dodge_movement_points = 43, damage = 0, damage_percent = 0, heals = 0 WHERE monster_id = 166 AND grade = 3;
UPDATE monster_grades SET level = 80, life = 1280, action_points = 7, movement_points = 4, initiative = 1280, experience = 20000, strength = 320, wisdom = 320, intelligence = 320, chance = 320, agility = 320, resist_neutral = 8, resist_earth = 8, resist_fire = 8, resist_water = 8, resist_air = 8, dodge_action_points = 58, dodge_movement_points = 58, damage = 0, damage_percent = 0, heals = 0 WHERE monster_id = 166 AND grade = 4;
UPDATE monster_grades SET level = 100, life = 1600, action_points = 9, movement_points = 4, initiative = 1600, experience = 27500, strength = 400, wisdom = 400, intelligence = 400, chance = 400, agility = 400, resist_neutral = 10, resist_earth = 10, resist_fire = 10, resist_water = 10, resist_air = 10, dodge_action_points = 72, dodge_movement_points = 72, damage = 0, damage_percent = 0, heals = 0 WHERE monster_id = 166 AND grade = 5;
UPDATE monster_grades SET level = 120, life = 1920, action_points = 9, movement_points = 5, initiative = 1920, experience = 32500, strength = 480, wisdom = 480, intelligence = 480, chance = 480, agility = 480, resist_neutral = 12, resist_earth = 12, resist_fire = 12, resist_water = 12, resist_air = 12, dodge_action_points = 87, dodge_movement_points = 87, damage = 0, damage_percent = 0, heals = 0 WHERE monster_id = 166 AND grade = 6;
INSERT INTO monster_grades (monster_id, grade, level, life, action_points, movement_points, initiative, experience, strength, wisdom, intelligence, chance, agility, resist_neutral, resist_earth, resist_fire, resist_water, resist_air, dodge_action_points, dodge_movement_points, damage, damage_percent, heals) VALUES
    (166, 7, 140, 2240, 10, 5, 2240, 42500, 560, 560, 560, 560, 560, 14, 14, 14, 14, 14, 101, 101, 0, 0, 0);
INSERT INTO monster_grade_spells (monster_id, grade, position, spell_id, spell_level)
SELECT monster_id, 7, position, spell_id, spell_level FROM monster_grade_spells WHERE monster_id = 166 AND grade = 6;
INSERT INTO monster_grades (monster_id, grade, level, life, action_points, movement_points, initiative, experience, strength, wisdom, intelligence, chance, agility, resist_neutral, resist_earth, resist_fire, resist_water, resist_air, dodge_action_points, dodge_movement_points, damage, damage_percent, heals) VALUES
    (166, 8, 160, 2560, 10, 5, 2560, 50000, 640, 640, 640, 640, 640, 16, 16, 16, 16, 16, 116, 116, 0, 0, 0);
INSERT INTO monster_grade_spells (monster_id, grade, position, spell_id, spell_level)
SELECT monster_id, 8, position, spell_id, spell_level FROM monster_grade_spells WHERE monster_id = 166 AND grade = 6;
INSERT INTO monster_grades (monster_id, grade, level, life, action_points, movement_points, initiative, experience, strength, wisdom, intelligence, chance, agility, resist_neutral, resist_earth, resist_fire, resist_water, resist_air, dodge_action_points, dodge_movement_points, damage, damage_percent, heals) VALUES
    (166, 9, 180, 2880, 10, 5, 2880, 55000, 720, 720, 720, 720, 720, 18, 18, 18, 18, 18, 130, 130, 0, 0, 0);
INSERT INTO monster_grade_spells (monster_id, grade, position, spell_id, spell_level)
SELECT monster_id, 9, position, spell_id, spell_level FROM monster_grade_spells WHERE monster_id = 166 AND grade = 6;
INSERT INTO monster_grades (monster_id, grade, level, life, action_points, movement_points, initiative, experience, strength, wisdom, intelligence, chance, agility, resist_neutral, resist_earth, resist_fire, resist_water, resist_air, dodge_action_points, dodge_movement_points, damage, damage_percent, heals) VALUES
    (166, 10, 200, 3200, 12, 5, 3200, 67500, 800, 800, 800, 800, 800, 20, 20, 20, 20, 20, 145, 145, 0, 0, 0);
INSERT INTO monster_grade_spells (monster_id, grade, position, spell_id, spell_level)
SELECT monster_id, 10, position, spell_id, spell_level FROM monster_grade_spells WHERE monster_id = 166 AND grade = 6;
UPDATE monster_grades SET level = 20, life = 320, action_points = 6, movement_points = 3, initiative = 320, experience = 1000, strength = 80, wisdom = 80, intelligence = 80, chance = 80, agility = 80, resist_neutral = 2, resist_earth = 2, resist_fire = 2, resist_water = 2, resist_air = 2, dodge_action_points = 14, dodge_movement_points = 14, damage = 0, damage_percent = 0, heals = 0 WHERE monster_id = 167 AND grade = 1;
UPDATE monster_grades SET level = 40, life = 640, action_points = 6, movement_points = 3, initiative = 640, experience = 3500, strength = 160, wisdom = 160, intelligence = 160, chance = 160, agility = 160, resist_neutral = 4, resist_earth = 4, resist_fire = 4, resist_water = 4, resist_air = 4, dodge_action_points = 29, dodge_movement_points = 29, damage = 0, damage_percent = 0, heals = 0 WHERE monster_id = 167 AND grade = 2;
UPDATE monster_grades SET level = 60, life = 960, action_points = 7, movement_points = 4, initiative = 960, experience = 10000, strength = 240, wisdom = 240, intelligence = 240, chance = 240, agility = 240, resist_neutral = 6, resist_earth = 6, resist_fire = 6, resist_water = 6, resist_air = 6, dodge_action_points = 43, dodge_movement_points = 43, damage = 0, damage_percent = 0, heals = 0 WHERE monster_id = 167 AND grade = 3;
UPDATE monster_grades SET level = 80, life = 1280, action_points = 7, movement_points = 4, initiative = 1280, experience = 20000, strength = 320, wisdom = 320, intelligence = 320, chance = 320, agility = 320, resist_neutral = 8, resist_earth = 8, resist_fire = 8, resist_water = 8, resist_air = 8, dodge_action_points = 58, dodge_movement_points = 58, damage = 0, damage_percent = 0, heals = 0 WHERE monster_id = 167 AND grade = 4;
UPDATE monster_grades SET level = 100, life = 1600, action_points = 9, movement_points = 4, initiative = 1600, experience = 27500, strength = 400, wisdom = 400, intelligence = 400, chance = 400, agility = 400, resist_neutral = 10, resist_earth = 10, resist_fire = 10, resist_water = 10, resist_air = 10, dodge_action_points = 72, dodge_movement_points = 72, damage = 0, damage_percent = 0, heals = 0 WHERE monster_id = 167 AND grade = 5;
UPDATE monster_grades SET level = 120, life = 1920, action_points = 9, movement_points = 5, initiative = 1920, experience = 32500, strength = 480, wisdom = 480, intelligence = 480, chance = 480, agility = 480, resist_neutral = 12, resist_earth = 12, resist_fire = 12, resist_water = 12, resist_air = 12, dodge_action_points = 87, dodge_movement_points = 87, damage = 0, damage_percent = 0, heals = 0 WHERE monster_id = 167 AND grade = 6;
INSERT INTO monster_grades (monster_id, grade, level, life, action_points, movement_points, initiative, experience, strength, wisdom, intelligence, chance, agility, resist_neutral, resist_earth, resist_fire, resist_water, resist_air, dodge_action_points, dodge_movement_points, damage, damage_percent, heals) VALUES
    (167, 7, 140, 2240, 10, 5, 2240, 42500, 560, 560, 560, 560, 560, 14, 14, 14, 14, 14, 101, 101, 0, 0, 0);
INSERT INTO monster_grade_spells (monster_id, grade, position, spell_id, spell_level)
SELECT monster_id, 7, position, spell_id, spell_level FROM monster_grade_spells WHERE monster_id = 167 AND grade = 6;
INSERT INTO monster_grades (monster_id, grade, level, life, action_points, movement_points, initiative, experience, strength, wisdom, intelligence, chance, agility, resist_neutral, resist_earth, resist_fire, resist_water, resist_air, dodge_action_points, dodge_movement_points, damage, damage_percent, heals) VALUES
    (167, 8, 160, 2560, 10, 5, 2560, 50000, 640, 640, 640, 640, 640, 16, 16, 16, 16, 16, 116, 116, 0, 0, 0);
INSERT INTO monster_grade_spells (monster_id, grade, position, spell_id, spell_level)
SELECT monster_id, 8, position, spell_id, spell_level FROM monster_grade_spells WHERE monster_id = 167 AND grade = 6;
INSERT INTO monster_grades (monster_id, grade, level, life, action_points, movement_points, initiative, experience, strength, wisdom, intelligence, chance, agility, resist_neutral, resist_earth, resist_fire, resist_water, resist_air, dodge_action_points, dodge_movement_points, damage, damage_percent, heals) VALUES
    (167, 9, 180, 2880, 10, 5, 2880, 55000, 720, 720, 720, 720, 720, 18, 18, 18, 18, 18, 130, 130, 0, 0, 0);
INSERT INTO monster_grade_spells (monster_id, grade, position, spell_id, spell_level)
SELECT monster_id, 9, position, spell_id, spell_level FROM monster_grade_spells WHERE monster_id = 167 AND grade = 6;
INSERT INTO monster_grades (monster_id, grade, level, life, action_points, movement_points, initiative, experience, strength, wisdom, intelligence, chance, agility, resist_neutral, resist_earth, resist_fire, resist_water, resist_air, dodge_action_points, dodge_movement_points, damage, damage_percent, heals) VALUES
    (167, 10, 200, 3200, 12, 5, 3200, 67500, 800, 800, 800, 800, 800, 20, 20, 20, 20, 20, 145, 145, 0, 0, 0);
INSERT INTO monster_grade_spells (monster_id, grade, position, spell_id, spell_level)
SELECT monster_id, 10, position, spell_id, spell_level FROM monster_grade_spells WHERE monster_id = 167 AND grade = 6;
UPDATE monster_grades SET level = 20, life = 320, action_points = 6, movement_points = 3, initiative = 320, experience = 1000, strength = 80, wisdom = 80, intelligence = 80, chance = 80, agility = 80, resist_neutral = 2, resist_earth = 2, resist_fire = 2, resist_water = 2, resist_air = 2, dodge_action_points = 14, dodge_movement_points = 14, damage = 0, damage_percent = 0, heals = 0 WHERE monster_id = 168 AND grade = 1;
UPDATE monster_grades SET level = 40, life = 640, action_points = 6, movement_points = 3, initiative = 640, experience = 3500, strength = 160, wisdom = 160, intelligence = 160, chance = 160, agility = 160, resist_neutral = 4, resist_earth = 4, resist_fire = 4, resist_water = 4, resist_air = 4, dodge_action_points = 29, dodge_movement_points = 29, damage = 0, damage_percent = 0, heals = 0 WHERE monster_id = 168 AND grade = 2;
UPDATE monster_grades SET level = 60, life = 960, action_points = 7, movement_points = 4, initiative = 960, experience = 10000, strength = 240, wisdom = 240, intelligence = 240, chance = 240, agility = 240, resist_neutral = 6, resist_earth = 6, resist_fire = 6, resist_water = 6, resist_air = 6, dodge_action_points = 43, dodge_movement_points = 43, damage = 0, damage_percent = 0, heals = 0 WHERE monster_id = 168 AND grade = 3;
UPDATE monster_grades SET level = 80, life = 1280, action_points = 7, movement_points = 4, initiative = 1280, experience = 20000, strength = 320, wisdom = 320, intelligence = 320, chance = 320, agility = 320, resist_neutral = 8, resist_earth = 8, resist_fire = 8, resist_water = 8, resist_air = 8, dodge_action_points = 58, dodge_movement_points = 58, damage = 0, damage_percent = 0, heals = 0 WHERE monster_id = 168 AND grade = 4;
UPDATE monster_grades SET level = 100, life = 1600, action_points = 9, movement_points = 4, initiative = 1600, experience = 27500, strength = 400, wisdom = 400, intelligence = 400, chance = 400, agility = 400, resist_neutral = 10, resist_earth = 10, resist_fire = 10, resist_water = 10, resist_air = 10, dodge_action_points = 72, dodge_movement_points = 72, damage = 0, damage_percent = 0, heals = 0 WHERE monster_id = 168 AND grade = 5;
UPDATE monster_grades SET level = 120, life = 1920, action_points = 9, movement_points = 5, initiative = 1920, experience = 32500, strength = 480, wisdom = 480, intelligence = 480, chance = 480, agility = 480, resist_neutral = 12, resist_earth = 12, resist_fire = 12, resist_water = 12, resist_air = 12, dodge_action_points = 87, dodge_movement_points = 87, damage = 0, damage_percent = 0, heals = 0 WHERE monster_id = 168 AND grade = 6;
INSERT INTO monster_grades (monster_id, grade, level, life, action_points, movement_points, initiative, experience, strength, wisdom, intelligence, chance, agility, resist_neutral, resist_earth, resist_fire, resist_water, resist_air, dodge_action_points, dodge_movement_points, damage, damage_percent, heals) VALUES
    (168, 7, 140, 2240, 10, 5, 2240, 42500, 560, 560, 560, 560, 560, 14, 14, 14, 14, 14, 101, 101, 0, 0, 0);
INSERT INTO monster_grade_spells (monster_id, grade, position, spell_id, spell_level)
SELECT monster_id, 7, position, spell_id, spell_level FROM monster_grade_spells WHERE monster_id = 168 AND grade = 6;
INSERT INTO monster_grades (monster_id, grade, level, life, action_points, movement_points, initiative, experience, strength, wisdom, intelligence, chance, agility, resist_neutral, resist_earth, resist_fire, resist_water, resist_air, dodge_action_points, dodge_movement_points, damage, damage_percent, heals) VALUES
    (168, 8, 160, 2560, 10, 5, 2560, 50000, 640, 640, 640, 640, 640, 16, 16, 16, 16, 16, 116, 116, 0, 0, 0);
INSERT INTO monster_grade_spells (monster_id, grade, position, spell_id, spell_level)
SELECT monster_id, 8, position, spell_id, spell_level FROM monster_grade_spells WHERE monster_id = 168 AND grade = 6;
INSERT INTO monster_grades (monster_id, grade, level, life, action_points, movement_points, initiative, experience, strength, wisdom, intelligence, chance, agility, resist_neutral, resist_earth, resist_fire, resist_water, resist_air, dodge_action_points, dodge_movement_points, damage, damage_percent, heals) VALUES
    (168, 9, 180, 2880, 10, 5, 2880, 55000, 720, 720, 720, 720, 720, 18, 18, 18, 18, 18, 130, 130, 0, 0, 0);
INSERT INTO monster_grade_spells (monster_id, grade, position, spell_id, spell_level)
SELECT monster_id, 9, position, spell_id, spell_level FROM monster_grade_spells WHERE monster_id = 168 AND grade = 6;
INSERT INTO monster_grades (monster_id, grade, level, life, action_points, movement_points, initiative, experience, strength, wisdom, intelligence, chance, agility, resist_neutral, resist_earth, resist_fire, resist_water, resist_air, dodge_action_points, dodge_movement_points, damage, damage_percent, heals) VALUES
    (168, 10, 200, 3200, 12, 5, 3200, 67500, 800, 800, 800, 800, 800, 20, 20, 20, 20, 20, 145, 145, 0, 0, 0);
INSERT INTO monster_grade_spells (monster_id, grade, position, spell_id, spell_level)
SELECT monster_id, 10, position, spell_id, spell_level FROM monster_grade_spells WHERE monster_id = 168 AND grade = 6;
UPDATE monster_grades SET level = 20, life = 320, action_points = 6, movement_points = 3, initiative = 320, experience = 1000, strength = 80, wisdom = 80, intelligence = 80, chance = 80, agility = 80, resist_neutral = 2, resist_earth = 2, resist_fire = 2, resist_water = 2, resist_air = 2, dodge_action_points = 14, dodge_movement_points = 14, damage = 0, damage_percent = 0, heals = 0 WHERE monster_id = 169 AND grade = 1;
UPDATE monster_grades SET level = 40, life = 640, action_points = 6, movement_points = 3, initiative = 640, experience = 3500, strength = 160, wisdom = 160, intelligence = 160, chance = 160, agility = 160, resist_neutral = 4, resist_earth = 4, resist_fire = 4, resist_water = 4, resist_air = 4, dodge_action_points = 29, dodge_movement_points = 29, damage = 0, damage_percent = 0, heals = 0 WHERE monster_id = 169 AND grade = 2;
UPDATE monster_grades SET level = 60, life = 960, action_points = 7, movement_points = 4, initiative = 960, experience = 10000, strength = 240, wisdom = 240, intelligence = 240, chance = 240, agility = 240, resist_neutral = 6, resist_earth = 6, resist_fire = 6, resist_water = 6, resist_air = 6, dodge_action_points = 43, dodge_movement_points = 43, damage = 0, damage_percent = 0, heals = 0 WHERE monster_id = 169 AND grade = 3;
UPDATE monster_grades SET level = 80, life = 1280, action_points = 7, movement_points = 4, initiative = 1280, experience = 20000, strength = 320, wisdom = 320, intelligence = 320, chance = 320, agility = 320, resist_neutral = 8, resist_earth = 8, resist_fire = 8, resist_water = 8, resist_air = 8, dodge_action_points = 58, dodge_movement_points = 58, damage = 0, damage_percent = 0, heals = 0 WHERE monster_id = 169 AND grade = 4;
UPDATE monster_grades SET level = 100, life = 1600, action_points = 9, movement_points = 4, initiative = 1600, experience = 27500, strength = 400, wisdom = 400, intelligence = 400, chance = 400, agility = 400, resist_neutral = 10, resist_earth = 10, resist_fire = 10, resist_water = 10, resist_air = 10, dodge_action_points = 72, dodge_movement_points = 72, damage = 0, damage_percent = 0, heals = 0 WHERE monster_id = 169 AND grade = 5;
UPDATE monster_grades SET level = 120, life = 1920, action_points = 9, movement_points = 5, initiative = 1920, experience = 32500, strength = 480, wisdom = 480, intelligence = 480, chance = 480, agility = 480, resist_neutral = 12, resist_earth = 12, resist_fire = 12, resist_water = 12, resist_air = 12, dodge_action_points = 87, dodge_movement_points = 87, damage = 0, damage_percent = 0, heals = 0 WHERE monster_id = 169 AND grade = 6;
INSERT INTO monster_grades (monster_id, grade, level, life, action_points, movement_points, initiative, experience, strength, wisdom, intelligence, chance, agility, resist_neutral, resist_earth, resist_fire, resist_water, resist_air, dodge_action_points, dodge_movement_points, damage, damage_percent, heals) VALUES
    (169, 7, 140, 2240, 10, 5, 2240, 42500, 560, 560, 560, 560, 560, 14, 14, 14, 14, 14, 101, 101, 0, 0, 0);
INSERT INTO monster_grade_spells (monster_id, grade, position, spell_id, spell_level)
SELECT monster_id, 7, position, spell_id, spell_level FROM monster_grade_spells WHERE monster_id = 169 AND grade = 6;
INSERT INTO monster_grades (monster_id, grade, level, life, action_points, movement_points, initiative, experience, strength, wisdom, intelligence, chance, agility, resist_neutral, resist_earth, resist_fire, resist_water, resist_air, dodge_action_points, dodge_movement_points, damage, damage_percent, heals) VALUES
    (169, 8, 160, 2560, 10, 5, 2560, 50000, 640, 640, 640, 640, 640, 16, 16, 16, 16, 16, 116, 116, 0, 0, 0);
INSERT INTO monster_grade_spells (monster_id, grade, position, spell_id, spell_level)
SELECT monster_id, 8, position, spell_id, spell_level FROM monster_grade_spells WHERE monster_id = 169 AND grade = 6;
INSERT INTO monster_grades (monster_id, grade, level, life, action_points, movement_points, initiative, experience, strength, wisdom, intelligence, chance, agility, resist_neutral, resist_earth, resist_fire, resist_water, resist_air, dodge_action_points, dodge_movement_points, damage, damage_percent, heals) VALUES
    (169, 9, 180, 2880, 10, 5, 2880, 55000, 720, 720, 720, 720, 720, 18, 18, 18, 18, 18, 130, 130, 0, 0, 0);
INSERT INTO monster_grade_spells (monster_id, grade, position, spell_id, spell_level)
SELECT monster_id, 9, position, spell_id, spell_level FROM monster_grade_spells WHERE monster_id = 169 AND grade = 6;
INSERT INTO monster_grades (monster_id, grade, level, life, action_points, movement_points, initiative, experience, strength, wisdom, intelligence, chance, agility, resist_neutral, resist_earth, resist_fire, resist_water, resist_air, dodge_action_points, dodge_movement_points, damage, damage_percent, heals) VALUES
    (169, 10, 200, 3200, 12, 5, 3200, 67500, 800, 800, 800, 800, 800, 20, 20, 20, 20, 20, 145, 145, 0, 0, 0);
INSERT INTO monster_grade_spells (monster_id, grade, position, spell_id, spell_level)
SELECT monster_id, 10, position, spell_id, spell_level FROM monster_grade_spells WHERE monster_id = 169 AND grade = 6;
UPDATE monster_grades SET level = 20, life = 320, action_points = 6, movement_points = 3, initiative = 320, experience = 1000, strength = 80, wisdom = 80, intelligence = 80, chance = 80, agility = 80, resist_neutral = 2, resist_earth = 2, resist_fire = 2, resist_water = 2, resist_air = 2, dodge_action_points = 14, dodge_movement_points = 14, damage = 0, damage_percent = 0, heals = 0 WHERE monster_id = 455 AND grade = 1;
UPDATE monster_grades SET level = 40, life = 640, action_points = 6, movement_points = 3, initiative = 640, experience = 3500, strength = 160, wisdom = 160, intelligence = 160, chance = 160, agility = 160, resist_neutral = 4, resist_earth = 4, resist_fire = 4, resist_water = 4, resist_air = 4, dodge_action_points = 29, dodge_movement_points = 29, damage = 0, damage_percent = 0, heals = 0 WHERE monster_id = 455 AND grade = 2;
UPDATE monster_grades SET level = 60, life = 960, action_points = 7, movement_points = 4, initiative = 960, experience = 10000, strength = 240, wisdom = 240, intelligence = 240, chance = 240, agility = 240, resist_neutral = 6, resist_earth = 6, resist_fire = 6, resist_water = 6, resist_air = 6, dodge_action_points = 43, dodge_movement_points = 43, damage = 0, damage_percent = 0, heals = 0 WHERE monster_id = 455 AND grade = 3;
UPDATE monster_grades SET level = 80, life = 1280, action_points = 7, movement_points = 4, initiative = 1280, experience = 20000, strength = 320, wisdom = 320, intelligence = 320, chance = 320, agility = 320, resist_neutral = 8, resist_earth = 8, resist_fire = 8, resist_water = 8, resist_air = 8, dodge_action_points = 58, dodge_movement_points = 58, damage = 0, damage_percent = 0, heals = 0 WHERE monster_id = 455 AND grade = 4;
UPDATE monster_grades SET level = 100, life = 1600, action_points = 9, movement_points = 4, initiative = 1600, experience = 27500, strength = 400, wisdom = 400, intelligence = 400, chance = 400, agility = 400, resist_neutral = 10, resist_earth = 10, resist_fire = 10, resist_water = 10, resist_air = 10, dodge_action_points = 72, dodge_movement_points = 72, damage = 0, damage_percent = 0, heals = 0 WHERE monster_id = 455 AND grade = 5;
UPDATE monster_grades SET level = 120, life = 1920, action_points = 9, movement_points = 5, initiative = 1920, experience = 32500, strength = 480, wisdom = 480, intelligence = 480, chance = 480, agility = 480, resist_neutral = 12, resist_earth = 12, resist_fire = 12, resist_water = 12, resist_air = 12, dodge_action_points = 87, dodge_movement_points = 87, damage = 0, damage_percent = 0, heals = 0 WHERE monster_id = 455 AND grade = 6;
INSERT INTO monster_grades (monster_id, grade, level, life, action_points, movement_points, initiative, experience, strength, wisdom, intelligence, chance, agility, resist_neutral, resist_earth, resist_fire, resist_water, resist_air, dodge_action_points, dodge_movement_points, damage, damage_percent, heals) VALUES
    (455, 7, 140, 2240, 10, 5, 2240, 42500, 560, 560, 560, 560, 560, 14, 14, 14, 14, 14, 101, 101, 0, 0, 0);
INSERT INTO monster_grade_spells (monster_id, grade, position, spell_id, spell_level)
SELECT monster_id, 7, position, spell_id, spell_level FROM monster_grade_spells WHERE monster_id = 455 AND grade = 6;
INSERT INTO monster_grades (monster_id, grade, level, life, action_points, movement_points, initiative, experience, strength, wisdom, intelligence, chance, agility, resist_neutral, resist_earth, resist_fire, resist_water, resist_air, dodge_action_points, dodge_movement_points, damage, damage_percent, heals) VALUES
    (455, 8, 160, 2560, 10, 5, 2560, 50000, 640, 640, 640, 640, 640, 16, 16, 16, 16, 16, 116, 116, 0, 0, 0);
INSERT INTO monster_grade_spells (monster_id, grade, position, spell_id, spell_level)
SELECT monster_id, 8, position, spell_id, spell_level FROM monster_grade_spells WHERE monster_id = 455 AND grade = 6;
INSERT INTO monster_grades (monster_id, grade, level, life, action_points, movement_points, initiative, experience, strength, wisdom, intelligence, chance, agility, resist_neutral, resist_earth, resist_fire, resist_water, resist_air, dodge_action_points, dodge_movement_points, damage, damage_percent, heals) VALUES
    (455, 9, 180, 2880, 10, 5, 2880, 55000, 720, 720, 720, 720, 720, 18, 18, 18, 18, 18, 130, 130, 0, 0, 0);
INSERT INTO monster_grade_spells (monster_id, grade, position, spell_id, spell_level)
SELECT monster_id, 9, position, spell_id, spell_level FROM monster_grade_spells WHERE monster_id = 455 AND grade = 6;
INSERT INTO monster_grades (monster_id, grade, level, life, action_points, movement_points, initiative, experience, strength, wisdom, intelligence, chance, agility, resist_neutral, resist_earth, resist_fire, resist_water, resist_air, dodge_action_points, dodge_movement_points, damage, damage_percent, heals) VALUES
    (455, 10, 200, 3200, 12, 5, 3200, 67500, 800, 800, 800, 800, 800, 20, 20, 20, 20, 20, 145, 145, 0, 0, 0);
INSERT INTO monster_grade_spells (monster_id, grade, position, spell_id, spell_level)
SELECT monster_id, 10, position, spell_id, spell_level FROM monster_grade_spells WHERE monster_id = 455 AND grade = 6;
UPDATE monster_grades SET level = 20, life = 320, action_points = 6, movement_points = 3, initiative = 320, experience = 1000, strength = 80, wisdom = 80, intelligence = 80, chance = 80, agility = 80, resist_neutral = 2, resist_earth = 2, resist_fire = 2, resist_water = 2, resist_air = 2, dodge_action_points = 14, dodge_movement_points = 14, damage = 0, damage_percent = 0, heals = 0 WHERE monster_id = 2691 AND grade = 1;
UPDATE monster_grades SET level = 40, life = 640, action_points = 6, movement_points = 3, initiative = 640, experience = 3500, strength = 160, wisdom = 160, intelligence = 160, chance = 160, agility = 160, resist_neutral = 4, resist_earth = 4, resist_fire = 4, resist_water = 4, resist_air = 4, dodge_action_points = 29, dodge_movement_points = 29, damage = 0, damage_percent = 0, heals = 0 WHERE monster_id = 2691 AND grade = 2;
UPDATE monster_grades SET level = 60, life = 960, action_points = 7, movement_points = 4, initiative = 960, experience = 10000, strength = 240, wisdom = 240, intelligence = 240, chance = 240, agility = 240, resist_neutral = 6, resist_earth = 6, resist_fire = 6, resist_water = 6, resist_air = 6, dodge_action_points = 43, dodge_movement_points = 43, damage = 0, damage_percent = 0, heals = 0 WHERE monster_id = 2691 AND grade = 3;
UPDATE monster_grades SET level = 80, life = 1280, action_points = 7, movement_points = 4, initiative = 1280, experience = 20000, strength = 320, wisdom = 320, intelligence = 320, chance = 320, agility = 320, resist_neutral = 8, resist_earth = 8, resist_fire = 8, resist_water = 8, resist_air = 8, dodge_action_points = 58, dodge_movement_points = 58, damage = 0, damage_percent = 0, heals = 0 WHERE monster_id = 2691 AND grade = 4;
UPDATE monster_grades SET level = 100, life = 1600, action_points = 9, movement_points = 4, initiative = 1600, experience = 27500, strength = 400, wisdom = 400, intelligence = 400, chance = 400, agility = 400, resist_neutral = 10, resist_earth = 10, resist_fire = 10, resist_water = 10, resist_air = 10, dodge_action_points = 72, dodge_movement_points = 72, damage = 0, damage_percent = 0, heals = 0 WHERE monster_id = 2691 AND grade = 5;
UPDATE monster_grades SET level = 120, life = 1920, action_points = 9, movement_points = 5, initiative = 1920, experience = 32500, strength = 480, wisdom = 480, intelligence = 480, chance = 480, agility = 480, resist_neutral = 12, resist_earth = 12, resist_fire = 12, resist_water = 12, resist_air = 12, dodge_action_points = 87, dodge_movement_points = 87, damage = 0, damage_percent = 0, heals = 0 WHERE monster_id = 2691 AND grade = 6;
INSERT INTO monster_grades (monster_id, grade, level, life, action_points, movement_points, initiative, experience, strength, wisdom, intelligence, chance, agility, resist_neutral, resist_earth, resist_fire, resist_water, resist_air, dodge_action_points, dodge_movement_points, damage, damage_percent, heals) VALUES
    (2691, 7, 140, 2240, 10, 5, 2240, 42500, 560, 560, 560, 560, 560, 14, 14, 14, 14, 14, 101, 101, 0, 0, 0);
INSERT INTO monster_grade_spells (monster_id, grade, position, spell_id, spell_level)
SELECT monster_id, 7, position, spell_id, spell_level FROM monster_grade_spells WHERE monster_id = 2691 AND grade = 6;
INSERT INTO monster_grades (monster_id, grade, level, life, action_points, movement_points, initiative, experience, strength, wisdom, intelligence, chance, agility, resist_neutral, resist_earth, resist_fire, resist_water, resist_air, dodge_action_points, dodge_movement_points, damage, damage_percent, heals) VALUES
    (2691, 8, 160, 2560, 10, 5, 2560, 50000, 640, 640, 640, 640, 640, 16, 16, 16, 16, 16, 116, 116, 0, 0, 0);
INSERT INTO monster_grade_spells (monster_id, grade, position, spell_id, spell_level)
SELECT monster_id, 8, position, spell_id, spell_level FROM monster_grade_spells WHERE monster_id = 2691 AND grade = 6;
INSERT INTO monster_grades (monster_id, grade, level, life, action_points, movement_points, initiative, experience, strength, wisdom, intelligence, chance, agility, resist_neutral, resist_earth, resist_fire, resist_water, resist_air, dodge_action_points, dodge_movement_points, damage, damage_percent, heals) VALUES
    (2691, 9, 180, 2880, 10, 5, 2880, 55000, 720, 720, 720, 720, 720, 18, 18, 18, 18, 18, 130, 130, 0, 0, 0);
INSERT INTO monster_grade_spells (monster_id, grade, position, spell_id, spell_level)
SELECT monster_id, 9, position, spell_id, spell_level FROM monster_grade_spells WHERE monster_id = 2691 AND grade = 6;
INSERT INTO monster_grades (monster_id, grade, level, life, action_points, movement_points, initiative, experience, strength, wisdom, intelligence, chance, agility, resist_neutral, resist_earth, resist_fire, resist_water, resist_air, dodge_action_points, dodge_movement_points, damage, damage_percent, heals) VALUES
    (2691, 10, 200, 3200, 12, 5, 3200, 67500, 800, 800, 800, 800, 800, 20, 20, 20, 20, 20, 145, 145, 0, 0, 0);
INSERT INTO monster_grade_spells (monster_id, grade, position, spell_id, spell_level)
SELECT monster_id, 10, position, spell_id, spell_level FROM monster_grade_spells WHERE monster_id = 2691 AND grade = 6;
