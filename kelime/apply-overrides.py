"""Reapply reviewed corrections after downloading translation artifacts."""
import json,re
from pathlib import Path
for lang,patch in json.loads(Path('translation-overrides.json').read_text()).items():
    p=Path('translations')/(lang+'.json')
    bundle=json.loads(p.read_text())
    for i,meaning in patch.get('meanings',{}).items():
        if i in bundle['cards']:bundle['cards'][i]['meaning']=meaning
    for i,values in patch.get('examples',{}).items():
        c=bundle['cards'].get(i)
        if not c:continue
        originals=[b.split(' = ',1)[0].strip() for b in re.split(r'\n\s*\n',c.get('originalExample','')) if b.strip()]
        if len(originals)==len(values):c['example']='\n\n'.join(de+' = '+x for de,x in zip(originals,values))
    bundle.setdefault('ui',{}).update(json.loads(Path('ui-core.json').read_text()).get(lang,{}))
    p.write_text(json.dumps(bundle,ensure_ascii=False,separators=(',',':'))+'\n')
