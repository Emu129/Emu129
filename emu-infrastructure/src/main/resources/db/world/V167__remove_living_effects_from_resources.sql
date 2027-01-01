-- Quatre ressources portaient les effets d'un Obvijevan (971 à 974) : Fragment d'Os, Moustache de Kolérat, Casque cassé
-- de Bwork et Epaulette de Bwork. Le client les prenait pour des objets vivants, sans icône (EMU129-464).
-- Les exemplaires déjà possédés sont corrigés par la V10 des tables de serveur.
DELETE FROM item_template_effects
WHERE template_id IN (2300, 2301, 3000, 3001) AND effect_id IN (971, 972, 973, 974);
