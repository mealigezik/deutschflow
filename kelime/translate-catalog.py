"""Public catalog and interface localization only; never reads private cards or users.
M2M100 418M (MIT); generated text remains machine translation, not a human review.
"""
import base64, collections, glob, json, os, re, sys, urllib.request
from pathlib import Path
language=sys.argv[1]
assert language in ['zh','ru','uk','ko','fa','ar','bg','pl','en','es','fr','pt','ro','hi']
version=13
config=Path('config.js').read_text()
url=re.search(r"URL\s*=\s*['\"]([^'\"]+)['\"]",config).group(1)
key=re.search(r"KEY\s*=\s*['\"]([^'\"]+)['\"]",config).group(1)
assert url=='https://cciwxluamfmywgqlsqbw.supabase.co'
if key.startswith('eyJ'):
    payload=key.split('.')[1]; claims=json.loads(base64.urlsafe_b64decode(payload+'='*(-len(payload)%4)))
    assert claims.get('role')=='anon'
else: assert key.startswith('sb_publishable_')
cards={x['id']:x for name in glob.glob('vocabulary-*.json') for x in json.loads(Path(name).read_text())}
after=519
while True:
    request=urllib.request.Request(url+'/rest/v1/deutschakademie_cards?select=id,word,meaning,example,explanation&owner_id=is.null&id=gt.'+str(after)+'&order=id.asc&limit=500',headers={'apikey':key,**({'Authorization':'Bearer '+key} if key.startswith('eyJ') else {})})
    with urllib.request.urlopen(request,timeout=60) as response: rows=json.load(response)
    if not isinstance(rows,list): raise ValueError('Public catalog failed')
    cards.update({x['id']:x for x in rows})
    if len(rows)<500: break
    after=rows[-1]['id']
target=Path('translations')/(language+'.json');target.parent.mkdir(exist_ok=True)
existing=json.loads(target.read_text()) if target.exists() else {}
manual=json.loads(Path('translation-overrides.json').read_text()).get(language,{})
ui_sources=json.loads(Path('ui-source.json').read_text())
ui_core=json.loads(Path('ui-core.json').read_text()).get(language,{})
def pairs(value):
    rows=[]
    for block in re.split(r'\n\s*\n|\s+/\s+',value or ''):
        parts=re.split(r'\s+=\s+|\s+-\s+|\n',block)
        if parts[0].strip():rows.append((parts[0].strip(),' '.join(parts[1:]).strip()))
    return rows
# Constrain scripts for languages with a distinctive native script; Latin languages may share cognates.
patterns={'zh':r'[\u3400-\u9fff]','ru':r'[\u0400-\u052f]','uk':r'[\u0400-\u052f]','bg':r'[\u0400-\u052f]','ko':r'[\uac00-\ud7af]','ar':r'[\u0600-\u06ff]','fa':r'[\u0600-\u06ff]','hi':r'[\u0900-\u097f]'}
def valid(s,source='',limit=400):
    if not s or len(s)>limit:return False
    if language in patterns and not re.search(patterns[language],s):return False
    chunks=[x.strip().casefold() for x in re.split(r'[,;，；،؛。–]+',s) if x.strip()]
    if chunks and max(collections.Counter(chunks).values())>2:return False
    if re.search(r'(.{5,40})\1{2,}',s):return False
    if language!='ro' and re.search(r'[ğıİşĞŞ]',s):return False
    if source and source.casefold().strip()==s.casefold().strip() and len(source.split())>3:return False
    return True
# Guard against the machine confusing German with English in study examples.
english_terms={'ru':'английск','uk':'англійськ','bg':'английск','zh':'英语|英文','ko':'영어','fa':'انگلیسی','ar':'الإنجليزي','en':'English','es':'inglés|inglesa','fr':'anglais','pt':'inglês|inglesa','ro':'englez','hi':'अंग्रेज़ी|अंग्रेजी','pl':'angielsk'}
def example_valid(de,txt,source=''):
    wrong_language=(re.search(r'\bDeutsch(?:e[nrsm]?)?\b',de,re.I) and not re.search('Englisch',de,re.I) and re.search(english_terms[language],txt,re.I))
    return not wrong_language and valid(txt,source,500)
model=tokenizer=None
def translate(values,src):
    global model,tokenizer
    if not values:return []
    if src==language:return values
    if model is None:
        import torch
        from transformers import M2M100ForConditionalGeneration,M2M100Tokenizer
        torch.set_num_threads(min(4,os.cpu_count() or 2))
        tokenizer=M2M100Tokenizer.from_pretrained('facebook/m2m100_418M')
        model=M2M100ForConditionalGeneration.from_pretrained('facebook/m2m100_418M').eval()
    import torch
    tokenizer.src_lang=src
    result=[]
    for start in range(0,len(values),16):
        batch=values[start:start+16]
        encoded=tokenizer(batch,return_tensors='pt',padding=True,truncation=True,max_length=512)
        with torch.inference_mode():
            generated=model.generate(**encoded,forced_bos_token_id=tokenizer.get_lang_id(language),max_new_tokens=192,num_beams=3,no_repeat_ngram_size=3,repetition_penalty=1.15,early_stopping=True)
        result.extend(tokenizer.batch_decode(generated,skip_special_tokens=True))
    return result
# UI strings: translate English reference, not Turkish-specific instructions.
ui=dict(existing.get('ui',{}))
missing=[(k,v) for k,v in ui_sources.items() if k not in ui_core and (existing.get('uiVersion')!=version or not ui.get(k))]
for (k,v),out in zip(missing,translate([v.strip() for k,v in missing],'en')):
    if valid(out,limit=800):ui[k]=out
ui.update(ui_core)
print(f'{language}: UI {len(ui)}/{len(ui_sources)}',flush=True)
# Translate curated word-family glosses as a separate dictionary, without exposing personal data.
family=dict(existing.get('family',{}))
family_source={}
for item in json.loads(Path('enrichment.json').read_text()).values():
    for de,tr in item.get('family',[]):family_source.setdefault(de,tr)
todo=[(de,tr) for de,tr in family_source.items() if not family.get(de)]
for (de,tr),out in zip(todo,translate([tr for de,tr in todo],'tr')):
    if valid(out,tr,200):family[de]=out
# Reuse valid previously translated cards; repair obvious invalid output and translate new cards.
out={};pending=[]
for i,c in cards.items():
    v=existing.get('cards',{}).get(str(i),{})
    if all(v.get(k)==c.get(src) for k,src in [('word','word'),('source','meaning'),('originalExample','example')]):
        v=dict(v)
    else:v={}
    if str(i) in manual.get('meanings',{}):v['meaning']=manual['meanings'][str(i)]
    original_pairs=pairs(c.get('example'))
    existing_pairs=pairs(v.get('example'))
    if str(i) in manual.get('examples',{}):
        v['example']='\n\n'.join(de+' = '+t for (de,tr),t in zip(original_pairs,manual['examples'][str(i)]))
        existing_pairs=pairs(v['example'])
    ok_meaning=valid(v.get('meaning',''),c.get('meaning',''),220)
    ok_examples=len(original_pairs)==len(existing_pairs) and all(de==de2 and example_valid(de,t,tr) for (de,tr),(de2,t) in zip(original_pairs,existing_pairs))
    if ok_meaning and ok_examples:
        out[str(i)]={**v,'word':c['word'],'source':c.get('meaning'),'originalExample':c.get('example')}
    else:pending.append((c,v,ok_meaning,ok_examples,original_pairs))
# Meanings translated in short semicolon-separated segments to reduce repetition.
for c,v,meaning_ok,examples_ok,original_pairs in pending:
    if not meaning_ok:
        segments=[x.strip() for x in re.split(r';',c.get('meaning') or '') if x.strip()]
        if not segments:segments=[c.get('explanation') or c['word']];src='de'
        else:src='tr'
        vals=translate(segments,src)
        vals=list(dict.fromkeys(t.strip() for t in vals if valid(t,limit=220)))
        meaning='; '.join(vals)
        if not valid(meaning,limit=250):meaning=translate([c.get('explanation') or c['word']],'de')[0]
        if valid(meaning,limit=300):v['meaning']=meaning
        else:v.pop('meaning',None)
    if not examples_ok:
        translated=[]
        for de,tr in original_pairs:
            txt=translate([tr or de],'tr' if tr else 'de')[0]
            if not example_valid(de,txt,tr or de):txt=translate([de],'de')[0]
            if example_valid(de,txt,de):translated.append(de+' = '+txt)
            else:translated.append(de)
        v['example']='\n\n'.join(translated)
    if v.get('meaning'):
        out[str(c['id'])]={**v,'word':c['word'],'source':c.get('meaning'),'originalExample':c.get('example')}
# Publish every valid card even if individual rows fail quality checks; never display fake translations.
target.write_text(json.dumps({'language':language,'machineTranslated':True,'model':'facebook/m2m100_418M','uiVersion':version,'cards':out,'ui':ui,'family':family},ensure_ascii=False,separators=(',',':'))+'\n')
print(f'{language}: {len(out)}/{len(cards)} public cards; {len(pending)} repaired/new; {len(family)} word-family glosses',flush=True)
