-- La porte du donjon d'Incarnam (carte 10352) demandait un joueur sur chacune de ses trois dalles. Un seul suffit
-- maintenant, sur n'importe laquelle : les cellules d'une même position sont au choix (EMU129-405).
UPDATE gate_conditions SET position = 0 WHERE gate_id = 1;
