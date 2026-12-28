-- Le PNJ qui envoie d'Incarnam à Astrub, Avaulé Ganymede en (7,4), n'apparaissait pas (EMU129-273) : une sortie de carte
-- occupait sa cellule, et aucun PNJ ne se pose sur une sortie. C'est lui qui fait partir, la sortie disparaît.
DELETE FROM map_exits WHERE map_id = 10318 AND cell_id = 198;

-- Des réponses de PNJ fermaient le dialogue avant de téléporter : le serveur s'arrête à la fermeture, et le
-- joueur restait sur place. Se téléporter ferme déjà le dialogue. Sont réparés le départ d'Incarnam vers Astrub (Avaulé
-- Ganymede, réponse 3373), Altaïr (605), Magnus Magus (2795) et deux réponses d'Incarnam que personne ne propose encore.
DELETE FROM dialog_answer_effects
WHERE effect = 'CLOSE' AND EXISTS (
    SELECT 1 FROM dialog_answer_effects later
    WHERE later.answer_id = dialog_answer_effects.answer_id AND later.position > dialog_answer_effects.position
);
