#!/usr/bin/env python3
"""Sync creator v2 template allowlists to the embedded visual packages.
Legacy schema v1 presets are unchanged; reject arbitrary IDs and special tools.
"""
# SPDX-License-Identifier: AGPL-3.0-or-later
import argparse, pathlib, re, tomllib, json
R=pathlib.Path(__file__).resolve().parents[1]
P=R/'src/crates/concat-effects/packages'
K=R/'src/crates/capcraft-android/android/app/src/main/java/io/github/artcraftandroid/capcraft/templates/SlotTemplate.kt'
S=R/'community-templates/server.py'
J=R/'community-templates/worker/src/recipe.js'
parser=argparse.ArgumentParser();parser.add_argument('--check',action='store_true');args=parser.parse_args()
effects=set();transitions=set()
for p in sorted(P.glob('*/effect.toml')):
    t=tomllib.loads(p.read_text());e=t['effect'];kind=e['kind'];cat=e.get('category','');eid=e['id']
    # Special cutout/text/adjust tools have separate UI/state and are not ordinary clip looks.
    if len(t.get('param',[]))>16:continue
    if kind=='transition':transitions.add(eid)
    elif (kind=='effect' and cat not in {'Cutout','Color','Basic','Text'}) or (kind=='filter' and cat!='Adjust'):effects.add(eid)
for eid in effects|transitions:
    assert re.fullmatch(r'[a-z][a-z0-9.-]{1,80}',eid),eid

def quoted(values):return ','.join(json.dumps(x) for x in sorted(values))
def lines(values,indent='        '):
    seq=sorted(values);return '\n'.join(indent+','.join(json.dumps(x) for x in seq[i:i+6])+',' for i in range(0,len(seq),6))
def replace(path,pattern,replacement):
    old=path.read_text(); new,count=re.subn(pattern,lambda _:replacement,old,flags=re.S|re.M);assert count==1,(path,count)
    if args.check: assert old==new,f'{path} is out of date'
    elif new!=old:path.write_text(new)
# Marked generated blocks are deterministic. Match old one-line list for first upgrade.
replace(K,r'^    private val slotEffects=TemplateCodec\.effects\.keys \+ setOf\(.*?\)\n(?:    private val slotTransitions=TemplateCodec\.transitions\.keys \+ setOf\(.*?\)\n)?',
        '    private val slotEffects=TemplateCodec.effects.keys + setOf(\n'+lines(effects)+'\n    )\n    private val slotTransitions=TemplateCodec.transitions.keys + setOf(\n'+lines(transitions)+'\n    )\n')
replace(S,r'^SLOT_EFFECTS=EFFECTS\|\{.*?\}\n(?:SLOT_TRANSITIONS=TRANSITIONS\|\{.*?\}\n)?',
        'SLOT_EFFECTS=EFFECTS|{\n'+lines(effects,'    ')+'\n}\nSLOT_TRANSITIONS=TRANSITIONS|{\n'+lines(transitions,'    ')+'\n}\n')
replace(J,r'^const slotEffects=new Set\(\[\.\.\.EFFECTS,.*?\]\);\n(?:const slotTransitions=new Set\(\[\.\.\.TRANSITIONS,.*?\]\);\n)?',
        'const slotEffects=new Set([...EFFECTS,\n'+lines(effects,'    ')+'\n]);\nconst slotTransitions=new Set([...TRANSITIONS,\n'+lines(transitions,'    ')+'\n]);\n')
for path,old,new in [(K,'e.getString("id") in TemplateCodec.transitions','e.getString("id") in slotTransitions'),(S,'e["id"] not in TRANSITIONS-{"none"}','e["id"] not in SLOT_TRANSITIONS-{"none"}'),(J,'!TRANSITIONS.has(e.id)','!slotTransitions.has(e.id)')]:
    s=path.read_text()
    if args.check:assert old not in s and new in s, path
    elif old in s:path.write_text(s.replace(old,new))
    else:assert new in s,path
print(f'Creator template catalog: {len(effects)} regular visual effect/filter IDs, {len(transitions)} transition IDs')
