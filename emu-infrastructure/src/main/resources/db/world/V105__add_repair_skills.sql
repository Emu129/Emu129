-- Réparer les armes éthérées : une compétence d'atelier par forgeron et par sculpteur.
INSERT INTO job_skills (skill_id, job_id, kind, min_level, min_quantity, max_quantity, quantity_grows, experience)
SELECT id, job_id, 'CRAFT', 1, 0, 0, FALSE, 0 FROM skills WHERE id BETWEEN 142 AND 149;
