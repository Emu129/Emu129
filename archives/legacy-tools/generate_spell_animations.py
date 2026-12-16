import re, sys
src, out = sys.argv[1], sys.argv[2]
rows = []
for line in open(src, encoding='utf-8'):
    p = line.rstrip('\n').split('\t')
    if len(p) != 3: continue
    sid, sprite, infos = p
    if not re.fullmatch(r'\d+', sid) or not re.fullmatch(r'-?\d+', sprite) or not re.fullmatch(r'-?\d+(,-?\d+)*', infos): continue
    rows.append((int(sid), int(sprite), infos))
with open(out, 'w', encoding='utf-8') as f:
    f.write("-- Animation de chaque sort en combat : le dessin que le client joue au lancer (-1 : aucun) et ses\n")
    f.write("-- paramètres. Les sorts absents gardent les valeurs par défaut.\n\n")
    f.write("ALTER TABLE spells ADD COLUMN sprite_id INTEGER NOT NULL DEFAULT -1;\n")
    f.write("ALTER TABLE spells ADD COLUMN sprite_infos VARCHAR(20) NOT NULL DEFAULT '0,0,0';\n\n")
    for sid, sprite, infos in sorted(rows):
        f.write(f"UPDATE spells SET sprite_id = {sprite}, sprite_infos = '{infos}' WHERE id = {sid};\n")
print(len(rows), max(len(r[2]) for r in rows))
