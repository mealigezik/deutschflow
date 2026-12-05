"""Generate machine translations of *public shared* vocabulary only.
MIT-licensed facebook/m2m100_418M. No user/account/private data.
Run from kelime/ with a target language argument. Cached rows are reused.
"""
import glob,json,os,re,sys,urllib.request
from pathlib import Path
language=sys.argv[1]
assert language in ['zh','ru','uk','ko','fa','ar','bg','pl','en','es','fr','pt','ro','hi']
config=Path('config.js').read_text()
url=re.search(r"URL\s*=\s*['\"]([^'\"]+)['\"]",config).group(1)
key=re.search(r"KEY\s*=\s*['\"]([^'\"]+)['\"]",config).group(1)
assert url=='https://cciwxluamfmywgqlsqbw.supabase.co'
# Public anon/publishable key only, never use a privileged key.
if key.startswith('eyJ'):
    import base64
    payload=key.split('.')[1]; claims=json.loads(base64.urlsafe_b64decode(payload+'='*(-len(payload)%4)))
    assert claims.get('role')=='anon'
else: assert key.startswith('sb_publishable_')
cards={x['id']:x for name in glob.glob('vocabulary-*.json') for x in json.loads(Path(name).read_text())}
after=519
while True:
    request=urllib.request.Request(url+'/rest/v1/deutschakademie_cards?select=id,word,meaning,example&owner_id=is.null&id=gt.'+str(after)+'&order=id.asc&limit=500',headers={'apikey':key,**({'Authorization':'Bearer '+key} if key.startswith('eyJ') else {})})
    with urllib.request.urlopen(request,timeout=60) as response: rows=json.load(response)
    if not isinstance(rows,list): raise ValueError('Public catalog failed')
    cards.update({x['id']:x for x in rows})
    if len(rows)<500: break
    after=rows[-1]['id']
target=Path('translations')/(language+'.json');target.parent.mkdir(exist_ok=True)
existing=json.loads(target.read_text()).get('cards',{}) if target.exists() else {}
out={};pending=[]
for i,c in cards.items():
    v=existing.get(str(i),{})
    if all(v.get(k)==c.get(src) for k,src in [('word','word'),('source','meaning'),('originalExample','example')]) and v.get('meaning'):
        out[str(i)]=v
    else: pending.append(c)
if pending:
    import torch
    from transformers import M2M100ForConditionalGeneration,M2M100Tokenizer
    torch.set_num_threads(min(4,os.cpu_count() or 2))
    tokenizer=M2M100Tokenizer.from_pretrained('facebook/m2m100_418M')
    model=M2M100ForConditionalGeneration.from_pretrained('facebook/m2m100_418M').eval()
    def translate(values,src):
        tokenizer.src_lang=src
        result=[]
        for start in range(0,len(values),24):
            batch=values[start:start+24]
            encoded=tokenizer(batch,return_tensors='pt',padding=True,truncation=True,max_length=256)
            with torch.inference_mode():
                generated=model.generate(**encoded,forced_bos_token_id=tokenizer.get_lang_id(language),max_new_tokens=192,num_beams=1)
            result.extend(tokenizer.batch_decode(generated,skip_special_tokens=True))
        return result
    meanings=translate([c.get('meaning') or c['word'] for c in pending],'tr')
    sources=[];all_examples=[]
    for c in pending:
        pairs=[]
        for block in re.split(r'\n\s*\n|\s+/\s+',c.get('example') or ''):
            line=re.split(r'\s+=\s+|\s+-\s+|\n',block)[0].strip()
            if line: pairs.append(line)
        sources.append(pairs);all_examples.extend(pairs)
    results=translate(all_examples,'de') if all_examples else []
    offset=0
    for c,meaning,pairs in zip(pending,meanings,sources):
        translations=results[offset:offset+len(pairs)];offset+=len(pairs)
        out[str(c['id'])]={'word':c['word'],'source':c.get('meaning'),'originalExample':c.get('example'),'meaning':meaning,'example':'\n\n'.join(de+' = '+v for de,v in zip(pairs,translations))}
target.write_text(json.dumps({'language':language,'machineTranslated':True,'model':'facebook/m2m100_418M','cards':out},ensure_ascii=False,separators=(',',':'))+'\n')
print(f'{language}: {len(out)} public words, {len(pending)} newly translated')
