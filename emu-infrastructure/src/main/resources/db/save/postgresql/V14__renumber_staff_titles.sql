-- EMU129-58 : les titres du client Dofus Retro occupent les numéros 55 à 57. Les titres du staff Emu129
-- (55 « Admin », 56 « Dev », 57 « Testeur ») passent à 900, 901 et 902 dans lang/text/titles_fr.txt.
UPDATE character_titles SET title_id = title_id + 845 WHERE title_id IN (55, 56, 57);
