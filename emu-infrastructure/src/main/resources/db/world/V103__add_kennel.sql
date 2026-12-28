-- Chanil : le certificat que reçoit le maître de chaque familier (type 77, retrouvé par son nom), et les potions Eupéoh,
-- réservées aux familiers que nomment leurs conditions.
ALTER TABLE pets ADD COLUMN certificate_template_id INTEGER REFERENCES item_templates (id);

-- Certificats du client absents de la base.
INSERT INTO item_templates (id, type_id, name, level, weight, price) VALUES
    (10806, 77, 'Certificat de mise en chanil : Dragoune Dorée', 1, 1, 100),
    (10875, 77, 'Certificat de mise en chanil : Raknaille', 1, 1, 100),
    (10876, 77, 'Certificat de mise en chanil : Meuch', 1, 1, 100),
    (10877, 77, 'Certificat de mise en chanil : Tofoudre', 1, 1, 100),
    (10878, 77, 'Certificat de mise en chanil : Pykur', 1, 1, 100);

-- Ces familiers ont un certificat, mais rien à manger.
INSERT INTO pets (template_id, power, min_meal_hours, max_meal_hours, ghost_template_id) VALUES
    (10544, 0, NULL, NULL, NULL),
    (10657, 0, NULL, NULL, NULL),
    (10863, 0, NULL, NULL, NULL),
    (10864, 0, NULL, NULL, NULL);

UPDATE pets SET certificate_template_id = 1735 WHERE template_id = 1728;
UPDATE pets SET certificate_template_id = 2102 WHERE template_id = 1748;
UPDATE pets SET certificate_template_id = 2099 WHERE template_id = 2074;
UPDATE pets SET certificate_template_id = 2100 WHERE template_id = 2075;
UPDATE pets SET certificate_template_id = 2101 WHERE template_id = 2076;
UPDATE pets SET certificate_template_id = 2098 WHERE template_id = 2077;
UPDATE pets SET certificate_template_id = 7420 WHERE template_id = 6716;
UPDATE pets SET certificate_template_id = 7417 WHERE template_id = 6978;
UPDATE pets SET certificate_template_id = 7418 WHERE template_id = 7414;
UPDATE pets SET certificate_template_id = 7419 WHERE template_id = 7415;
UPDATE pets SET certificate_template_id = 7532 WHERE template_id = 7518;
UPDATE pets SET certificate_template_id = 7534 WHERE template_id = 7519;
UPDATE pets SET certificate_template_id = 7533 WHERE template_id = 7520;
UPDATE pets SET certificate_template_id = 7535 WHERE template_id = 7522;
UPDATE pets SET certificate_template_id = 8887 WHERE template_id = 7524;
UPDATE pets SET certificate_template_id = 8421 WHERE template_id = 7703;
UPDATE pets SET certificate_template_id = 8888 WHERE template_id = 7704;
UPDATE pets SET certificate_template_id = 8889 WHERE template_id = 7705;
UPDATE pets SET certificate_template_id = 8685 WHERE template_id = 7706;
UPDATE pets SET certificate_template_id = 9674 WHERE template_id = 7707;
UPDATE pets SET certificate_template_id = 9676 WHERE template_id = 7708;
UPDATE pets SET certificate_template_id = 9677 WHERE template_id = 7709;
UPDATE pets SET certificate_template_id = 9678 WHERE template_id = 7710;
UPDATE pets SET certificate_template_id = 9679 WHERE template_id = 7711;
UPDATE pets SET certificate_template_id = 9680 WHERE template_id = 7712;
UPDATE pets SET certificate_template_id = 9681 WHERE template_id = 7713;
UPDATE pets SET certificate_template_id = 8708 WHERE template_id = 7714;
UPDATE pets SET certificate_template_id = 7895 WHERE template_id = 7891;
UPDATE pets SET certificate_template_id = 7896 WHERE template_id = 7892;
UPDATE pets SET certificate_template_id = 8526 WHERE template_id = 7911;
UPDATE pets SET certificate_template_id = 8180 WHERE template_id = 8000;
UPDATE pets SET certificate_template_id = 8176 WHERE template_id = 8151;
UPDATE pets SET certificate_template_id = 8175 WHERE template_id = 8153;
UPDATE pets SET certificate_template_id = 8178 WHERE template_id = 8154;
UPDATE pets SET certificate_template_id = 8179 WHERE template_id = 8155;
UPDATE pets SET certificate_template_id = 8544 WHERE template_id = 8211;
UPDATE pets SET certificate_template_id = 8564 WHERE template_id = 8561;
UPDATE pets SET certificate_template_id = 8684 WHERE template_id = 8677;
UPDATE pets SET certificate_template_id = 8707 WHERE template_id = 8693;
UPDATE pets SET certificate_template_id = 9598 WHERE template_id = 9594;
UPDATE pets SET certificate_template_id = 9675 WHERE template_id = 9617;
UPDATE pets SET certificate_template_id = 9682 WHERE template_id = 9619;
UPDATE pets SET certificate_template_id = 9683 WHERE template_id = 9620;
UPDATE pets SET certificate_template_id = 9684 WHERE template_id = 9623;
UPDATE pets SET certificate_template_id = 9685 WHERE template_id = 9624;
UPDATE pets SET certificate_template_id = 9810 WHERE template_id = 9785;
UPDATE pets SET certificate_template_id = 10134 WHERE template_id = 10106;
UPDATE pets SET certificate_template_id = 10135 WHERE template_id = 10107;
UPDATE pets SET certificate_template_id = 10599 WHERE template_id = 10544;
UPDATE pets SET certificate_template_id = 10661 WHERE template_id = 10657;
UPDATE pets SET certificate_template_id = 10806 WHERE template_id = 10802;
UPDATE pets SET certificate_template_id = 10875 WHERE template_id = 10863;
UPDATE pets SET certificate_template_id = 10876 WHERE template_id = 10864;
UPDATE pets SET certificate_template_id = 10877 WHERE template_id = 10865;
UPDATE pets SET certificate_template_id = 10878 WHERE template_id = 10866;

INSERT INTO item_use_actions (template_id, position, action, first_value, second_value) VALUES
    (8985, 1, 'ENHANCE_PET', 7519, 0),
    (8985, 2, 'ENHANCE_PET', 8155, 0),
    (8986, 1, 'ENHANCE_PET', 8151, 0),
    (8986, 2, 'ENHANCE_PET', 7518, 0),
    (8987, 1, 'ENHANCE_PET', 8154, 0),
    (8987, 2, 'ENHANCE_PET', 7520, 0),
    (8988, 1, 'ENHANCE_PET', 8153, 0),
    (8988, 2, 'ENHANCE_PET', 7522, 0);
