-- EMU129-214 : valeurs DÉDUITES, faute de source. Elles se corrigent sans risque si l'original réapparaît.

-- Vendeurs muets : la phrase de tous les autres vendeurs des hôtels de vente (« Bonjour, et bienvenue dans mon hôtel de
-- vente… »).
UPDATE npc_templates SET greeting_question_id = 2330
WHERE greeting_question_id IS NULL AND id IN (552, 555, 562, 569, 573, 575, 576, 578, 579, 580, 581, 582, 583, 586, 588,
    589, 590, 678, 698, 699, 716, 717, 718, 719, 720, 721, 722, 723, 790);
-- Yenawa, banquier de Pandala : le dialogue des autres banquiers.
UPDATE npc_templates SET greeting_question_id = 318 WHERE greeting_question_id IS NULL AND id = 692;

INSERT INTO npc_sales (npc_template_id, position, item_template_id) VALUES
    -- Bout d'chair (« que diriez-vous d'acheter de la bonne viande ? ») : la viande cuite la plus simple.
    (271, 0, 1954), (271, 1, 1947), (271, 2, 1962), (271, 3, 1966), (271, 4, 1958),
    -- Rucar (« Tu veux un pain dans les dents ? ») : pains d'Amakna et des Villes.
    (274, 0, 468), (274, 1, 1738),
    -- Tavernes de Brâkmar : eau et bière du Chabrulé, comme à la taverne du même nom.
    (321, 0, 311), (321, 1, 2044),
    (323, 0, 311), (323, 1, 2044),
    (326, 0, 311), (326, 1, 2044),
    (328, 0, 311), (328, 1, 2044),
    -- Taverne du Ripate : eau et bière maison, que personne ne vendait.
    (711, 0, 311), (711, 1, 7517);

-- Bières et pain au nom de leur taverne, que personne ne vendait : Pinchaut (« du pain à la bière ou de la bière au
-- pain »), Bagrutte (« Achetez ma bière »).
INSERT INTO npc_sales (npc_template_id, position, item_template_id)
SELECT 295, MAX(position) + 1, 2089 FROM npc_sales WHERE npc_template_id = 295;
INSERT INTO npc_sales (npc_template_id, position, item_template_id)
SELECT 295, MAX(position) + 1, 2351 FROM npc_sales WHERE npc_template_id = 295;
INSERT INTO npc_sales (npc_template_id, position, item_template_id)
SELECT 292, MAX(position) + 1, 2087 FROM npc_sales WHERE npc_template_id = 292;
