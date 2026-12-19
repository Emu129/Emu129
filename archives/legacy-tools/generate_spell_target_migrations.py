"""Génère la migration des cibles d'effets de sort (V34) à partir de la colonne effectTarget d'iCore.

Usage : python3 generate_spell_target_migrations.py archives/icore-0.2.7/database/database.sql \
    db/world/V15__insert_spell_levels.sql db/world/V34_1__add_spell_effect_targets.sql db/world/V13__insert_breed_progression.sql
"""
import re,sys,collections
icore, ours, out = sys.argv[1:4]
name_files = sys.argv[4:]
flags={}; ic_eff={}; names={}
for nf in name_files:
    for line in open(nf,encoding='utf-8'):
        m=re.match(r"\s+\((\d+), '((?:[^']|'')*)'\)[,;]",line)
        if m: names[int(m.group(1))]=m.group(2).replace("''","'").strip()
for line in open(icore,encoding='utf-8',errors='replace'):
    if not line.startswith("INSERT INTO `sorts`"): continue
    m=re.match(r"INSERT INTO `sorts` VALUES \('(\d+)', '((?:[^'\\]|''|\\.)*)', '[^']*', '[^']*', (.*), '([^']*)'\);",line.strip())
    if not m or not m.group(4): continue
    sid=int(m.group(1))
    lv=re.findall(r"'((?:[^'\\]|\\.)*)'",m.group(3))
    e=lv[0].split(',')[0]
    ic_eff[sid]=[int(x.split(';')[0]) for x in e.split('|')] if e and e!='-1' else []
    normal_flags=m.group(4).split(':')[0].split(';')
    flags[sid]=[int(x) if x.strip().isdigit() else 0 for x in normal_flags]
rows=collections.defaultdict(list)  # sid -> [(grade, crit, pos, eid)]
for line in open(ours,encoding='utf-8'):
    m=re.match(r"\s+\((\d+), '((?:[^']|'')*)'\)[,;]",line)
    if m: names.setdefault(int(m.group(1)),m.group(2).replace("''","'").strip())
    m=re.match(r"\s+\((\d+), (\d), (TRUE|FALSE), (\d+), (\d+),",line)
    if m: rows[int(m.group(1))].append((int(m.group(2)),m.group(3)=='TRUE',int(m.group(4)),int(m.group(5))))
# Momification : la liste d'iCore (un seul effet) ne correspond pas au client ; on garde le sens de ses drapeaux,
# le gain de PA (120) et l'effet visuel (666) pour le lanceur seul.
manual={99:{666:32,120:32}}
stmts=[]; report=[]
for sid in sorted(flags):
    if sid not in rows: continue
    I=ic_eff[sid]; F=flags[sid]+[None]*max(0,len(I)-len(flags[sid]))
    by_id=collections.defaultdict(set)
    for e,f in zip(I,F):
        if f is not None: by_id[e].add(f)
    lists=collections.defaultdict(list)
    for g,c,p,e in rows[sid]: lists[(g,c)].append((p,e))
    assigned={}
    for (g,c),lst in lists.items():
        ids=[e for p,e in sorted(lst)]
        for idx,(p,e) in enumerate(sorted(lst)):
            if sid in manual: f=manual[sid].get(e,0)
            elif ids==I and F[idx] is not None: f=F[idx]
            elif e in by_id and len(by_id[e])==1: f=next(iter(by_id[e]))
            elif e not in by_id: f=0  # effet absent de la liste d'iCore : tout le monde
            else:
                report.append((sid,g,c,p,e)); f=0
            assigned[(g,c,p)]=(e,f)
    if not any(f for e,f in assigned.values()): continue
    # par identifiant d'effet si chaque identifiant a un seul drapeau, sinon par position
    per_id=collections.defaultdict(set)
    for (g,c,p),(e,f) in assigned.items(): per_id[e].add(f)
    name=names.get(sid) or ''
    stmts.append(f"-- {sid} {name}".rstrip())
    if all(len(v)==1 for v in per_id.values()):
        groups=collections.defaultdict(list)
        for e,v in sorted(per_id.items()):
            f=next(iter(v))
            if f: groups[f].append(e)
        allids=set(per_id)
        for f,es in sorted(groups.items()):
            cond="" if set(es)==allids else (f" AND effect_id = {es[0]}" if len(es)==1 else f" AND effect_id IN ({', '.join(map(str,es))})")
            stmts.append(f"UPDATE spell_effects SET targets = {f} WHERE spell_id = {sid}{cond};")
    else:
        per_pos=collections.defaultdict(set)
        for (g,c,p),(e,f) in assigned.items(): per_pos[(c,p)].add(f)
        if all(len(v)==1 for v in per_pos.values()):
            groups=collections.defaultdict(lambda: collections.defaultdict(list))
            for (c,p),v in sorted(per_pos.items()):
                f=next(iter(v))
                if f: groups[f][c].append(p)
            for f,by_crit in sorted(groups.items()):
                if len(by_crit)==2 and by_crit[False]==by_crit[True]:
                    by_crit={None:by_crit[False]}
                for c,ps in sorted(by_crit.items(),key=lambda x:str(x[0])):
                    crit="" if c is None else f" AND critical = {'TRUE' if c else 'FALSE'}"
                    pos=f"position = {ps[0]}" if len(ps)==1 else f"position IN ({', '.join(map(str,ps))})"
                    stmts.append(f"UPDATE spell_effects SET targets = {f} WHERE spell_id = {sid}{crit} AND {pos};")
        else:
            for (g,c,p),(e,f) in sorted(assigned.items()):
                if f: stmts.append(f"UPDATE spell_effects SET targets = {f} WHERE spell_id = {sid} AND grade = {g} AND critical = {'TRUE' if c else 'FALSE'} AND position = {p};")
header="""-- Cibles des effets de sort. Le client 1.29 ne dit pas qui un effet touche : sans rien, un effet touche tous les
-- combattants de sa zone, alliés et lanceur compris. Guide de Bravoure donnait ainsi ses dommages aux ennemis.
-- Drapeaux (somme) repris de la colonne effectTarget d'iCore 0.2.7 (archives/icore-0.2.7), par effet :
--   1 pas les alliés, 2 pas le lanceur, 4 pas les ennemis, 8 seulement les invocations,
--   16 pas les invocations, 32 seulement le lanceur (même hors zone).
-- Généré par archives/legacy-tools/generate_spell_target_migrations.py.

ALTER TABLE spell_effects ADD COLUMN targets INTEGER NOT NULL DEFAULT 0 CHECK (targets >= 0);

"""
open(out,'w',encoding='utf-8').write(header+"\n".join(stmts)+"\n")
print(len(stmts),"lines; ambiguous:",report[:40],len(report))
