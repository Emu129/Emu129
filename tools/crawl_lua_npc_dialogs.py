#!/usr/bin/env python3
"""Rejoue les dialogues des PNJ décrits en Lua par la base publique StarLoco et note ce que fait chaque réponse.

Les scripts tournent dans un interpréteur Lua privé de fichiers et de système ; le joueur est un bouchon qui ne possède
rien. Résultat, en JSON : {pnj: {carte: {réponse: [effets]}}}, la réponse 0 étant l'accueil.

Usage : python3 crawl_lua_npc_dialogs.py <world.db> <StarLoco-Game> <crawl.json>   (dépendance : lupa)
"""
import glob
import json
import re
import sqlite3
import sys
from collections import defaultdict

from lupa import LuaRuntime

WORLD_DB, STARLOCO, OUT = sys.argv[1:4]
MAPS_PER_NPC = 12
SANDBOX = '''
os=nil io=nil require=nil package=nil debug=nil load=nil loadstring=nil dofile=nil loadfile=nil
LOG={} NPCS={} UNK={}
local dummy
local function mk(name) 
  return setmetatable({},{__index=function(t,k) local v=mk(name.."."..tostring(k)); rawset(t,k,v); return v end,
   __call=function(t,...) UNK[#UNK+1]=name; return false end,
   __eq=function() return false end, __lt=function() return false end, __le=function() return false end,
   __add=function() return 0 end,__sub=function() return 0 end,__mul=function() return 0 end,__div=function() return 0 end,__mod=function() return 0 end,
   __concat=function() return "" end,__len=function() return 0 end, __tostring=function() return name end})
end
NILS={}
setmetatable(_G,{__index=function(t,k) local v=mk(k); return v end})
function Npc(id,gfx) return {id=id,gfxID=gfx} end
function RegisterNPCDef(n) NPCS[n.id]=n end
function run(id,map,answer)
  LOG={} UNK={}
  local n=NPCS[id]
  if not n or not rawget(n,"onTalk") then return nil end
  local p=setmetatable({},{__index=function(t,k)
     return function(self,...) 
       local a={...}
       if k=="ask" then local s="" ; if type(a[2])=="table" then for _,x in ipairs(a[2]) do s=s..tostring(x).."," end end LOG[#LOG+1]="ask|"..tostring(a[1]).."|"..s.."|"..(a[3]~=nil and tostring(a[3]) or "")
       elseif k=="mapID" then return map
       elseif k=="breed" or k=="gender" or k=="faction" or k=="level" or k=="kamas" or k=="getAlignment" then UNK[#UNK+1]=k return 0
       elseif k=="map" then return setmetatable({},{__index=function(_,m) return function() return map end end})
       else local s="" for _,x in ipairs(a) do s=s..tostring(type(x)=="table" and "T" or x).."," end
         UNK[#UNK+1]=k.."("..s..")"; if k=="teleport" or k=="endDialog" or k=="addItem" or k=="addKamas" or k=="tryLearnJob" or k=="consumeItem" or k=="compassTo" then LOG[#LOG+1]=k.."|"..s end
         return false end
     end end})
  local ok,e=pcall(n.onTalk,n,p,answer)
  return table.concat(LOG,"\\n"),table.concat(UNK,";"),ok and "" or tostring(e)
end
'''


def crawl(runtime, npc, map_id):
    seen, todo = {}, [0]
    while todo:
        answer = todo.pop()
        if answer in seen:
            continue
        result = runtime.globals().run(npc, map_id, answer)
        if result is None:
            return None
        seen[answer] = [line for line in result[0].split('\n') if line]
        for line in seen[answer]:
            if line.startswith('ask|'):
                todo += [int(float(value)) for value in line.split('|')[2].split(',') if value]
    return seen


places = defaultdict(set)
for map_id, npc in sqlite3.connect(WORLD_DB).execute('SELECT map_id, template_id FROM npc_placements'):
    places[npc].add(map_id)
found = {}
for path in sorted(glob.glob(f'{STARLOCO}/scripts/data/npcs/**/*.lua', recursive=True)):
    script = open(path, encoding='utf-8', errors='replace').read()
    if not re.search(r'Npc\(\d+,\s*\d+\)', script):
        continue
    runtime = LuaRuntime(register_eval=False, register_builtins=False)
    runtime.execute(SANDBOX)
    try:
        runtime.execute(script)
    except Exception as error:  # script public malformé : on le signale et on continue
        print(path, str(error)[:100])
        continue
    for npc in map(int, runtime.eval('NPCS')):
        found[npc] = {map_id: crawl(runtime, npc, map_id) for map_id in sorted(places.get(npc) or [0])[:MAPS_PER_NPC]}
json.dump(found, open(OUT, 'w'))
print(len(found), 'PNJ')
