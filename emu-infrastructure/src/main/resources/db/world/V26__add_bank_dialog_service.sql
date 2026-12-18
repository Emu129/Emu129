-- Services rendus par un PNJ à la fin d'une réponse de dialogue, après ses dons et avant ses autres effets.
-- Pour l'instant, seulement l'ouverture du coffre en banque par les banquiers.
CREATE TABLE dialog_answer_services (
    answer_id INTEGER     NOT NULL PRIMARY KEY REFERENCES dialog_answers (id),
    service   VARCHAR(20) NOT NULL CHECK (service IN ('OPEN_BANK'))
);

-- « Consulter son coffre personnel », proposé par tous les banquiers (question 318) : le coffre s'ouvre au
-- lieu de fermer simplement le dialogue.
DELETE FROM dialog_answer_effects WHERE answer_id = 259;
INSERT INTO dialog_answer_services (answer_id, service) VALUES (259, 'OPEN_BANK');
