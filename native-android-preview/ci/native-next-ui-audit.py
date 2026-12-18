"""Static regression gate: no live data, credentials or network access."""
from pathlib import Path
import hashlib,json,re
root=Path(__file__).resolve().parents[1]
src=root/'app/src/main/java/com/bilgepanter/deutschnivo/preview'
main=(src/'MainActivity.java').read_text()
locale=(src/'NativeLocale.java').read_text()
build=(root/'app/build.gradle').read_text()
translations=json.loads((root/'app/src/main/assets/native-next-ui.json').read_text())
languages=set('ar bg es fa fr hi ko pl pt ro ru uk zh'.split())
assert set(translations)==languages
keys=set(translations['ar'])
assert len(keys)>=98
for lang, dictionary in translations.items():
    assert set(dictionary)==keys, lang
    assert all(isinstance(s,str) and s.strip() for s in dictionary.values()),lang
calls={m[2] for m in re.findall(r'ui\("([^"]*)","([^"]*)","([^"]*)"\)',main)}
assert keys == calls, (sorted(keys-calls), sorted(calls-keys))
assert 'locale.extra(turkish,german,english)' in main
assert 'native-next-ui.json' in locale
assert "applicationIdSuffix '.dev'" in build
assert 'versionCode 4' in build
assert 'owner_id=is.null' in (src/'CatalogRepository.java').read_text()
assert 'configureGermanVoice' in main
assert 'exactSharedWord' in main
assert 'sessionIds' in main
assert 'undoRating' in main
assert 'persistPersonal' in main
print(f'UI dictionaries: {len(languages)} languages × {len(keys)} primary controls')
print(f'Explicitly covered: {len(keys)}/{len(calls)} unique new UI labels')
print('Static guard passed; this is not device or language-quality acceptance.')

facts=json.loads((root/'app/src/main/assets/word-facts.json').read_text())
bundled={str(c['id']):c for f in (root/'catalog').glob('vocabulary-*.json') for c in json.loads(f.read_text())}
assert set(bundled)==set(facts)
assert len(bundled)==859
for identifier,row in facts.items():
    assert row['topic'] and row['pos'] and row['word']
    if identifier in bundled:
        assert row['word']==bundled[identifier]['word']
        if 'meaning' in row:
            assert row['meaning']==bundled[identifier]['meaning']
        else:
            assert hashlib.sha256(bundled[identifier]['meaning'].encode('utf-8')).hexdigest()==row['meaning_sha']
    assert row.get('hint_symbol','') in ('','clock','book','sprout','link','mountain','balance','fork','shield','home','check')
    if 'cefr_level' in row:
        assert row['cefr_level'] in ('A1','A2','B1','B2','C1','C2')
print('Metadata rows',len(facts),'exam-list matches',sum('cefr_level' in row for row in facts.values()))

# Source-bound supplemental translations: 39 cards × 14 meanings.
supplement=json.loads((root/'app/src/main/assets/native-card-supplement.json').read_text())
assert supplement['review_status']=='model-produced; native-speaker review pending'
assert set(supplement['cards'])==set(map(str,range(822,862)))
for card_id,row in supplement['cards'].items():
    source=bundled[card_id]
    assert row['word']==source['word'] and row['source']==source['meaning']
    assert row['originalExample']==source['example']
    assert set(row['meaning'])==languages|{'en'}
    assert all(isinstance(s,str) and s.strip() for s in row['meaning'].values())
    assert all(row[field].strip() for field in ('germanExample','turkishExample','englishExample'))
    assert row['originalExample'] in (row['germanExample']+' ('+row['turkishExample']+')',row['germanExample']+' - '+row['turkishExample'],row['germanExample']+' = '+row['turkishExample'])
    if card_id=='822':
        assert row['correction'] is True and set(row['examples'])==languages|{'en'}
        assert all(isinstance(s,str) and s.strip() for s in row['examples'].values())
print('Supplemental translations: 39 × 14 = 546 new source-bound glosses; 14 legacy gloss and example corrections; 39 new English examples')

# C2-target editorial candidates remain out of the shipped catalog.
draft=json.loads((root.parent/'ops/staging/c2-candidate-cards.json').read_text())
assert draft['status']=='staging_review_only'
drafts=draft['cards']
assert len(drafts)==15
assert len({r['candidate_id'] for r in drafts})==15
assert len({r['word'].casefold().strip() for r in drafts})==15
known_words={r['word'].casefold().strip() for r in facts.values()}
for r in drafts:
    assert r['target_level']=='C2' and r['publish'] is False
    assert r['review_status']=='linguistic_review_required'
    assert r['word'].casefold().strip() not in known_words
    assert all(r[k].strip() for k in ('meaning_tr','explanation_de','synonyms_de','collocation_de','example_de','example_tr','pos','grammar','topic'))
print('15 original C2-target candidates validated structurally (staging, not published)')

assert len(supplement['englishCorrections'])==23
for card_id,row in supplement['englishCorrections'].items():
    source=bundled[card_id]
    assert row['word']==source['word'] and row['source']==source['meaning'] and row['originalExample']==source['example']
    assert row['meaning'].strip() and row['example'].strip()
    assert [line.split(' = ')[0] for line in row['example'].splitlines() if line.strip()]==[line.split(' = ')[0] for line in row['originalExample'].splitlines() if line.strip()]
print('23 legacy English meaning and example corrections, source bound')
