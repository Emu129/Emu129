-- EMU129-199 : « Disciple » puis « Pratiquant Pandawushuka » demandent de vaincre un joueur en défi, comme l'écrit le
-- journal du client. L'élève du Dojo que propose le maître compte aussi, pour qui ne trouve pas d'adversaire.
UPDATE quest_objectives SET type = 11 WHERE id IN (372, 376, 445);
