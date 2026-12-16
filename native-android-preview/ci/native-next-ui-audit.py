"""Static regression gate: no live data, credentials or network access."""
from pathlib import Path
import json,re
root=Path(__file__).resolve().parents[1]
src=root/'app/src/main/java/com/bilgepanter/deutschnivo/preview'
main=(src/'MainActivity.java').read_text()
locale=(src/'NativeLocale.java').read_text()
build=(root/'app/build.gradle').read_text()
translations=json.loads((root/'app/src/main/assets/native-next-ui.json').read_text())
languages=set('ar bg es fa fr hi ko pl pt ro ru uk zh'.split())
assert set(translations)==languages
keys=set(translations['ar'])
assert len(keys)>=35
for lang, dictionary in translations.items():
    assert set(dictionary)==keys, lang
    assert all(isinstance(s,str) and s.strip() for s in dictionary.values()),lang
calls={m[2] for m in re.findall(r'ui\("([^"]*)","([^"]*)","([^"]*)"\)',main)}
assert keys <= calls, sorted(keys-calls)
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
print(f'Explicitly covered: {len(keys)}/{len(calls)} unique new UI labels; remaining labels use existing dictionaries or English fallback')
print('Static guard passed; this is not device or language-quality acceptance.')
