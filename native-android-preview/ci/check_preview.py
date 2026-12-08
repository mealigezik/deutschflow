from pathlib import Path
import hashlib, json, os, re
import xml.etree.ElementTree as ET

root = Path(__file__).resolve().parents[2]
preview = root / 'native-android-preview'
catalog_dir = preview / 'catalog'
meta = json.loads((catalog_dir / 'catalog-meta.json').read_text())
catalog = []
for i in range(1,7):
    file = catalog_dir / f'vocabulary-{i}.json'
    assert hashlib.sha256(file.read_bytes()).hexdigest() == meta['files'][file.name]
    catalog.extend(json.loads(file.read_text(encoding='utf-8')))
assert len(catalog) == meta['count'] == 820
assert len({x['id'] for x in catalog}) == len(catalog)
assert all(isinstance(x['word'], str) and x['word'].strip() and isinstance(x['meaning'], str) and x['meaning'].strip() and x['example'].strip() for x in catalog)
assert all(set(x) == {'id','word','meaning','explanation','syn','coll','example','category','priority'} for x in catalog)
assert (Path(os.environ.get('PREVIEW_ICON_SOURCE', str(root / 'kelime' / 'icon-512.png')))).read_bytes().startswith(b'\x89PNG\r\n\x1a\n')
manifest = ET.parse(preview / 'app/src/main/AndroidManifest.xml').getroot()
ns = '{http://schemas.android.com/apk/res/android}'
assert {x.get(ns+'name') for x in manifest.findall('uses-permission')} == {'android.permission.INTERNET'}
assert manifest.find('application').get(ns+'usesCleartextTraffic') == 'false'
assert manifest.find('application').get(ns+'allowBackup') == 'false'
src_dir = preview / 'app/src/main/java/com/bilgepanter/deutschnivo/preview'
source = '\n'.join(x.read_text() for x in src_dir.glob('*.java'))
assert all(x not in source for x in ('android.webkit','CustomTabs','ACTION_VIEW','androidbrowserhelper','http://'))
assert 'extends Activity' in source
assert 'owner_id=is.null' in source and 'Non-public row rejected' in source
assert 'setInstanceFollowRedirects(false)' in source
assert 'setRequestMethod("GET")' in source
assert all(x not in source for x in ('/auth/v1/','/rpc/','service_role','sb_secret_','setRequestMethod("POST")'))
cfg=(preview / 'app/src/main/assets/public-endpoint.properties').read_text()
assert re.fullmatch(r'origin=https://cciwxluamfmywgqlsqbw\.supabase\.co\nkey=sb_publishable_[A-Za-z0-9_-]+\n',cfg)
assert 'nativepreview' in (preview / 'app/build.gradle').read_text()
print(f'Validated {len(catalog)} unique public cards, checksums, approved icon, HTTPS read-only catalog, no web renderer, isolated package.')
