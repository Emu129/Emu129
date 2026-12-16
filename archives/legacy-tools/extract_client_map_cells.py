#!/usr/bin/env python3
"""Extrait les cellules chiffrées des cartes du client 1.29.1 (data/maps/<id>_<version>X.swf).

Comme SwfClientMapLibrary : la version la plus récente d'une carte l'emporte, le SWF est décompressé
s'il est signé CWS, et les cellules chiffrées sont la plus longue chaîne hexadécimale minuscule.

Usage : extract_client_map_cells.py DOSSIER_MAPS FICHIER_IDS SORTIE.tsv
Sortie : id, version, cellules chiffrées (hexadécimal).
"""
import os, re, sys, zlib

folder, ids_path, out_path = sys.argv[1:4]
wanted = {int(l) for l in open(ids_path) if l.strip()}
latest = {}
for name in os.listdir(folder):
    m = re.fullmatch(r"(\d+)_(\d+)X\.swf", name)
    if m and int(m.group(1)) in wanted:
        i, v = int(m.group(1)), m.group(2)
        if i not in latest or latest[i] < v:
            latest[i] = v
HEX = re.compile(rb"[0-9a-f]{200,}")
with open(out_path, "w") as out:
    out.write("id\tversion\tchiffre\n")
    for i in sorted(latest):
        data = open(os.path.join(folder, f"{i}_{latest[i]}X.swf"), "rb").read()
        if data[:3] == b"CWS":
            data = zlib.decompressobj().decompress(data[8:])
        best = max((m.group(0) for m in HEX.finditer(data)), key=len, default=b"")
        best = best[:len(best) - len(best) % 2]
        out.write(f"{i}\t{latest[i]}\t{best.decode()}\n")
print(len(latest), "cartes")
