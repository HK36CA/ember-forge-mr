from pathlib import Path
import base64, json, re, sys
# Render the same guide content used by the headset. No network or third-party packages.
tools=Path(__file__).resolve().parent
root=tools.parent
build=(root/'app/build.gradle.kts').read_text(encoding='utf-8')
version=re.search(r'versionName\s*=\s*"([^"]+)"',build)[1]
dest=Path(sys.argv[1]) if len(sys.argv)>1 else root/'build'/'handbook'
src=root/'app/src/main/java/com/pondledger/mr/content'
panels=[]
for f in ['FieldGuide','ChallengeGuide','GrowthGuide','TreasureGuide','RoomGuide']:
    txt=(src/(f+'.kt')).read_text(encoding='utf8')
    section=re.compile(r'GuideSection\("([^"]+)",(\d+),')
    for group in section.finditer(txt):
        end=section.search(txt,group.end())
        body=txt[group.end():(end.start() if end else None)]
        notes=[]
        string=r'"(?:[^"\\]|\\.)*"'
        for row in re.finditer(r'note\(\s*('+string+r'(?:\s*,\s*'+string+r'){5})\s*\)',body):
            id,name,path,*steps=json.loads('['+row[1]+']')
            notes.append(dict(id=id,title=name,path=path,steps=steps))
        if len(notes)!=body.count('note("'):raise Exception('Incomplete notes in '+group[1])
        panels.append(dict(name=group[1],tile=int(group[2]),notes=notes))
assert len(panels)>=6 and all(group['notes'] for group in panels)
titles={item['id']:item for part in panels for item in part['notes']}
assert len(titles)==sum(len(p['notes']) for p in panels)
check=Path(sys.argv[2]) if len(sys.argv)>2 else None
if check:
    old=json.loads(check.read_text(encoding='utf-8-sig'))['catalog']
    assert titles.keys()==old.keys() and all(all(row[k]==old[id][k] for k in ['title','path','steps']) for id,row in titles.items())
dest.mkdir(parents=True,exist_ok=True)
template=(tools/'handbook.html').read_text(encoding='utf8').replace('@v@',version)
template=template.replace('@topics@',json.dumps(panels,ensure_ascii=False).replace('</','<\\/'))
for atlas in ['lesson','advanced','places','dojo']:
    png=(root/('app/src/main/res/drawable-nodpi/kiln_'+atlas+'.png')).read_bytes()
    template=template.replace('@'+atlas+'@','data:image/png;base64,'+base64.b64encode(png).decode('ascii'))
out=dest/('小焰学堂-'+version+'-随身手册.html')
out.write_text(template,encoding='utf8')
print('GUIDE',len(titles),'topics,',len(panels),'sections,',out.stat().st_size,'bytes')
